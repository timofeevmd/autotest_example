# Test-Data Factory Module + CI Data Generator — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Extract the data-fabrica into a standalone Maven library module reused by both the autotests and a new parameterised CI data-generator that pumps test data into any environment.

**Architecture:** Convert the single `example:ui-auto` module into a Maven reactor — parent POM + three children: `data-fabrica` (pure RestAssured provisioning library), `test-data-generator` (picocli CLI, shaded jar, run by a GitLab job), `autotests` (the Selenide/TestNG suite). One factory implementation, two consumers. A `PIPELINE_MODE` variable gates the GitLab pipeline between the existing autotest jobs and a new `generate:test-data` job.

**Tech Stack:** Java 17, Maven (reactor), RestAssured 5.5.0, Jackson 2.17.2, Lombok 1.18.34, DataFaker 2.4.2, Allure 2.29.0, Selenide 7.5.1, TestNG 7.10.2, picocli 4.7.6, maven-shade-plugin 3.6.0.

## Global Constraints

- **Design source of truth:** `docs/test-data-factory-module-design.md` (this plan implements it).
- **Branch:** `feat/test-data-factory-module`. **Local commits only — never push to `origin` without an explicit instruction.**
- **English only** in all code, comments, commit messages, manifest output (CLAUDE.md artifact rule).
- **Locked baseline is frozen** (`feedback_ui_auto_baseline_locked`): no change to any factory internal, page object, locator, base class, listener, or test behaviour. The split is **moves + new code**, not a rewrite. Use `git mv` so history is preserved.
- **Dependency direction is one-way:** `autotests → data-fabrica` and `test-data-generator → data-fabrica`. A Selenide/TestNG/page-object import inside `data-fabrica` is a design violation.
- **`data-fabrica` has NO Selenide and NO page-object dependency.**
- **Generator NEVER calls `cleanup()`** — generated data persists by design.
- **Distribution semantics (confirmed):** `EVEN` = balanced round-robin (`split(10,3)=[4,3,3]`); `REMAINDER` = `floor(total/buckets)` each, full leftover to the **last** bucket (`split(10,3)=[3,3,4]`).
- **Per-brand semantics (confirmed):** brands count is top-level; users / country-trunks / global-trunks / lead-queues / customers / leads are **per brand**; statuses are **global** (created once).
- **Agent↔customer FK (confirmed):** customers/leads carry the agent's `external_id` (= `sourceUserId` from the brand-users import), NOT `users.id`. Each per-brand agent gets a known password (`POST /users/{userId}/change-password`, body `{"newPassword": …}`) recorded in the manifest so manual testers can log in.
- **Versions/coordinates:** group `example`, reactor version `1.0-SNAPSHOT`. Java release 17. Keep all existing dependency versions verbatim from the current `pom.xml`.

---

## File Structure

**Target reactor layout** (paths relative to repo root `repo/automation_test/`):

```
pom.xml                                   ← MODIFY: becomes parent (packaging=pom, <modules>, dependencyManagement, pluginManagement)
data-fabrica/
  pom.xml                                 ← CREATE: library jar
  src/main/java/io/example/qa/api/…     ← MOVE: api/client, api/dto/**
  src/main/java/io/example/qa/factory/… ← MOVE: factory/**, factory/model/**  (+ NEW Customer/Lead)
  src/main/java/io/example/qa/config/Config.java   ← MOVE
  src/main/java/io/example/qa/data/Role.java       ← MOVE
  src/main/java/io/example/qa/util/Fake.java       ← MOVE
  src/main/resources/config.properties    ← MOVE (if present)
test-data-generator/
  pom.xml                                 ← CREATE: shaded CLI jar
  src/main/java/io/example/qa/gen/DistributionStrategy.java    ← CREATE
  src/main/java/io/example/qa/gen/GenerationPlan.java          ← CREATE
  src/main/java/io/example/qa/gen/GenerationManifest.java      ← CREATE
  src/main/java/io/example/qa/gen/GenerationOrchestrator.java  ← CREATE
  src/main/java/io/example/qa/gen/Main.java                    ← CREATE
  src/test/java/io/example/qa/gen/DistributionStrategyTest.java ← CREATE
  src/test/java/io/example/qa/gen/GenerationPlanTest.java       ← CREATE
  src/test/java/io/example/qa/gen/GenerationManifestTest.java   ← CREATE
autotests/
  pom.xml                                 ← CREATE: test jar (surefire/aspectj/allure-maven + profiles)
  testng.xml, testng-*.xml                ← MOVE (all suite files)
  src/main/java/io/example/qa/core/…    ← MOVE: core/, pages/, modalwindow/
  src/main/java/io/example/qa/data/UiText.java   ← MOVE
  src/test/java/io/example/qa/…         ← MOVE: ui/**, assertions/**, listeners/**, base classes, src/test/resources
.gitlab-ci.yml                            ← MODIFY: PIPELINE_MODE + generate:test-data job
```

**New API surface added to `data-fabrica`:**
- `api/client/CustomersApiClient`, `api/client/ImportApiClient`
- `api/dto/request/CustomerCreateRequest`, `api/dto/request/ImportLeadRequest`, `api/dto/request/ChangePasswordRequest`
- `api/dto/response/CustomerResponse`, `api/dto/response/ImportLeadsResponse`
- `factory/CustomerFactory`, `factory/LeadFactory`
- `factory/model/TestCustomer`, `factory/model/TestLead`
- `UsersApiClient.changePassword(...)` (modify existing client)

---

## Phase 0 — Reactor skeleton (module split)

### Task 1: Parent POM + `data-fabrica` library module

**Files:**
- Modify: `pom.xml` (root → parent)
- Create: `data-fabrica/pom.xml`
- Move (git mv): `src/main/java/io/example/qa/{api,factory,config}` → `data-fabrica/src/main/java/io/example/qa/{api,factory,config}`; `src/main/java/io/example/qa/data/Role.java` and `src/main/java/io/example/qa/util/Fake.java` likewise; `config.properties` resource.

**Interfaces:**
- Produces: a buildable `example:data-fabrica:1.0-SNAPSHOT` jar exporting all current factory/api/config/Role/Fake classes at their **unchanged** FQNs (`io.example.qa.factory.*`, etc.).

- [ ] **Step 1: Locate the config resource and any stray Selenide use in the moving set**

```bash
cd repo/automation_test
find src -name config.properties
# expect: a single config.properties (note its path for the move)
grep -rlE "com\.codeborne\.selenide|io\.example\.qa\.(pages|core|modalwindow)" \
  src/main/java/io/example/qa/{api,factory,config,data/Role.java,util/Fake.java} || echo "CLEAN — safe to move to library"
```
Expected: `CLEAN — safe to move to library` (verified during design; re-confirm).

- [ ] **Step 2: Create the module directory and move the library code with history**

```bash
cd repo/automation_test
mkdir -p data-fabrica/src/main/java/io/example/qa
git mv src/main/java/io/example/qa/api      data-fabrica/src/main/java/io/example/qa/api
git mv src/main/java/io/example/qa/factory   data-fabrica/src/main/java/io/example/qa/factory
git mv src/main/java/io/example/qa/config     data-fabrica/src/main/java/io/example/qa/config
mkdir -p data-fabrica/src/main/java/io/example/qa/data data-fabrica/src/main/java/io/example/qa/util
git mv src/main/java/io/example/qa/data/Role.java data-fabrica/src/main/java/io/example/qa/data/Role.java
git mv src/main/java/io/example/qa/util/Fake.java data-fabrica/src/main/java/io/example/qa/util/Fake.java
# move config.properties to the library resources (adjust source path from Step 1):
mkdir -p data-fabrica/src/main/resources
git mv src/test/resources/config.properties data-fabrica/src/main/resources/config.properties 2>/dev/null \
  || git mv src/main/resources/config.properties data-fabrica/src/main/resources/config.properties 2>/dev/null || true
```

- [ ] **Step 3: Rewrite the root `pom.xml` as the parent**

Replace the root `pom.xml` content with a parent POM (packaging `pom`) that keeps the version properties + `dependencyManagement` (allure-bom) and adds `<modules>` + shared `pluginManagement` for the compiler/lombok:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>example</groupId>
    <artifactId>automation-test</artifactId>
    <version>1.0-SNAPSHOT</version>
    <packaging>pom</packaging>
    <name>CRM Dialer Automation (reactor)</name>

    <!-- Modules are registered incrementally as each is created (so the reactor never
         references a directory without a pom): data-fabrica now (Task 1), autotests
         (Task 2 Step 4), test-data-generator (Task 3 Step 2). -->
    <modules>
        <module>data-fabrica</module>
    </modules>

    <properties>
        <maven.compiler.source>17</maven.compiler.source>
        <maven.compiler.target>17</maven.compiler.target>
        <maven.compiler.release>17</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>

        <selenide.version>7.5.1</selenide.version>
        <restassured.version>5.5.0</restassured.version>
        <testng.version>7.10.2</testng.version>
        <lombok.version>1.18.34</lombok.version>
        <allure.version>2.29.0</allure.version>
        <datafaker.version>2.4.2</datafaker.version>
        <assertj.version>3.26.3</assertj.version>
        <jackson.version>2.17.2</jackson.version>
        <aspectj.version>1.9.22.1</aspectj.version>
        <picocli.version>4.7.6</picocli.version>

        <surefire.version>3.5.0</surefire.version>
        <compiler.version>3.13.0</compiler.version>
        <allure.maven.version>2.12.0</allure.maven.version>
        <shade.version>3.6.0</shade.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>io.qameta.allure</groupId>
                <artifactId>allure-bom</artifactId>
                <version>${allure.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <build>
        <pluginManagement>
            <plugins>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-compiler-plugin</artifactId>
                    <version>${compiler.version}</version>
                    <configuration>
                        <annotationProcessorPaths>
                            <path>
                                <groupId>org.projectlombok</groupId>
                                <artifactId>lombok</artifactId>
                                <version>${lombok.version}</version>
                            </path>
                        </annotationProcessorPaths>
                    </configuration>
                </plugin>
            </plugins>
        </pluginManagement>
    </build>
</project>
```

- [ ] **Step 4: Create `data-fabrica/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>example</groupId>
        <artifactId>automation-test</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>

    <artifactId>data-fabrica</artifactId>
    <name>CRM Dialer Test-Data Fabrica (library)</name>

    <dependencies>
        <dependency>
            <groupId>io.rest-assured</groupId>
            <artifactId>rest-assured</artifactId>
            <version>${restassured.version}</version>
        </dependency>
        <dependency>
            <groupId>com.fasterxml.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
            <version>${jackson.version}</version>
        </dependency>
        <dependency>
            <groupId>net.datafaker</groupId>
            <artifactId>datafaker</artifactId>
            <version>${datafaker.version}</version>
        </dependency>
        <!-- @Step + the AllureRestAssured filter the API clients already use -->
        <dependency>
            <groupId>io.qameta.allure</groupId>
            <artifactId>allure-rest-assured</artifactId>
        </dependency>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <version>${lombok.version}</version>
            <scope>provided</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 5: Compile the library in isolation**

Run: `cd repo/automation_test && mvn -o -pl data-fabrica -am clean compile`
Expected: `BUILD SUCCESS`. (If `-o`/offline misses an artifact, drop `-o` for the first run to populate `.m2`.)

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "refactor: extract data-fabrica library module (parent reactor)"
```

---

### Task 2: `autotests` module (page objects + tests) depending on `data-fabrica`

**Files:**
- Create: `autotests/pom.xml`
- Move (git mv): `src/main/java/io/example/qa/{core,pages,modalwindow}` → `autotests/src/main/java/...`; `src/main/java/io/example/qa/data/UiText.java` → `autotests/src/main/java/io/example/qa/data/UiText.java`; `src/test/**` → `autotests/src/test/**`; all `testng*.xml` → `autotests/`.

**Interfaces:**
- Consumes: every `io.example.qa.factory.*` / `config.*` / `data.Role` / `util.Fake` type from `data-fabrica` (unchanged FQNs → zero import edits).
- Produces: a runnable TestNG suite identical in behaviour to today's.

- [ ] **Step 1: Move the UI code, tests and suites**

```bash
cd repo/automation_test
mkdir -p autotests/src/main/java/io/example/qa/data
git mv src/main/java/io/example/qa/core        autotests/src/main/java/io/example/qa/core
git mv src/main/java/io/example/qa/pages        autotests/src/main/java/io/example/qa/pages
git mv src/main/java/io/example/qa/modalwindow  autotests/src/main/java/io/example/qa/modalwindow
git mv src/main/java/io/example/qa/data/UiText.java autotests/src/main/java/io/example/qa/data/UiText.java
mkdir -p autotests/src
git mv src/test autotests/src/test
git mv testng.xml autotests/testng.xml
for f in testng-*.xml; do git mv "$f" "autotests/$f"; done
# remove the now-empty old src/main tree
rmdir -p src/main/java/io/example/qa 2>/dev/null || true
```

- [ ] **Step 2: Create `autotests/pom.xml`** (carries the surefire+aspectj+allure-maven plugins and the `-D<feature>` profiles — copied verbatim from the original root pom, plus the `data-fabrica` dependency)

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>example</groupId>
        <artifactId>automation-test</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>

    <artifactId>autotests</artifactId>
    <name>CRM Dialer UI/API Autotests</name>

    <properties>
        <suiteXmlFile>testng.xml</suiteXmlFile>
    </properties>

    <dependencies>
        <dependency>
            <groupId>example</groupId>
            <artifactId>data-fabrica</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.codeborne</groupId>
            <artifactId>selenide</artifactId>
            <version>${selenide.version}</version>
        </dependency>
        <dependency>
            <groupId>org.testng</groupId>
            <artifactId>testng</artifactId>
            <version>${testng.version}</version>
        </dependency>
        <dependency>
            <groupId>org.assertj</groupId>
            <artifactId>assertj-core</artifactId>
            <version>${assertj.version}</version>
        </dependency>
        <dependency>
            <groupId>com.fasterxml.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
            <version>${jackson.version}</version>
        </dependency>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <version>${lombok.version}</version>
            <scope>provided</scope>
        </dependency>
        <dependency>
            <groupId>io.qameta.allure</groupId>
            <artifactId>allure-testng</artifactId>
        </dependency>
        <dependency>
            <groupId>io.qameta.allure</groupId>
            <artifactId>allure-selenide</artifactId>
        </dependency>
        <dependency>
            <groupId>io.qameta.allure</groupId>
            <artifactId>allure-rest-assured</artifactId>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <version>${surefire.version}</version>
                <configuration>
                    <suiteXmlFiles>
                        <suiteXmlFile>${suiteXmlFile}</suiteXmlFile>
                    </suiteXmlFiles>
                    <argLine>
                        -javaagent:"${settings.localRepository}/org/aspectj/aspectjweaver/${aspectj.version}/aspectjweaver-${aspectj.version}.jar"
                    </argLine>
                </configuration>
                <dependencies>
                    <dependency>
                        <groupId>org.aspectj</groupId>
                        <artifactId>aspectjweaver</artifactId>
                        <version>${aspectj.version}</version>
                    </dependency>
                </dependencies>
            </plugin>
            <plugin>
                <groupId>io.qameta.allure</groupId>
                <artifactId>allure-maven</artifactId>
                <version>${allure.maven.version}</version>
                <configuration>
                    <reportVersion>${allure.version}</reportVersion>
                    <resultsDirectory>${project.build.directory}/allure-results</resultsDirectory>
                </configuration>
            </plugin>
        </plugins>
    </build>

    <profiles>
        <!-- Copy the 9 existing <profile> blocks verbatim from the original root pom.xml
             (users, brands, statuses, webhooks, voip, brandusers, integrationsettings,
             leadqueue, ruleengine) — each sets <suiteXmlFile>testng-<name>.xml</suiteXmlFile>. -->
    </profiles>
</project>
```

- [ ] **Step 3: Paste the 9 profile blocks** verbatim from the original `pom.xml` (lines 169–293 of the pre-split file) into the `<profiles>` element above. They are unchanged.

- [ ] **Step 4: Register the autotests module + compile the reactor (proves the split holds)**

First add `<module>autotests</module>` to the parent `pom.xml` `<modules>` (after `data-fabrica`), so the reactor now contains exactly the two existing modules:
```xml
    <modules>
        <module>data-fabrica</module>
        <module>autotests</module>
    </modules>
```
Run: `cd repo/automation_test && mvn -o clean test-compile`
Expected: `BUILD SUCCESS` for `data-fabrica` and `autotests` (all tests compile against the dependency). If the first offline run fails on a missing artifact, re-run once without `-o` to populate `.m2`.

- [ ] **Step 5: Prove pass-through with one real, browser-free suite**

The Lead-Queue suite has an API-only CRUD class (no Chrome). Run a single class to prove factories resolve through the dependency against a live env:

Run:
```bash
cd repo/automation_test
mvn -o -pl autotests test -Dtest=LeadQueueApiCrudTest -DsuiteXmlFile=testng-leadqueue.xml \
  -DapiBaseUrl=https://api.example.com
```
Expected: the API CRUD test passes (factories provision + clean up via `data-fabrica`). If env creds differ, pass `-DadminEmail=… -DadminPassword=…`.

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "refactor: move page objects + tests into autotests module (depends on data-fabrica)"
```

---

### Task 3: `test-data-generator` module skeleton (shaded jar)

**Files:**
- Create: `test-data-generator/pom.xml`
- Create: `test-data-generator/src/main/java/io/example/qa/gen/Main.java` (temporary stub)

**Interfaces:**
- Produces: a runnable shaded jar at `test-data-generator/target/test-data-generator.jar` with `Main-Class: io.example.qa.gen.Main`.

- [ ] **Step 1: Create `test-data-generator/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>example</groupId>
        <artifactId>automation-test</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>

    <artifactId>test-data-generator</artifactId>
    <name>CRM Dialer Test-Data Generator (CLI)</name>

    <dependencies>
        <dependency>
            <groupId>example</groupId>
            <artifactId>data-fabrica</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>info.picocli</groupId>
            <artifactId>picocli</artifactId>
            <version>${picocli.version}</version>
        </dependency>
        <dependency>
            <groupId>com.fasterxml.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
            <version>${jackson.version}</version>
        </dependency>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <version>${lombok.version}</version>
            <scope>provided</scope>
        </dependency>
        <!-- unit tests for the pure core -->
        <dependency>
            <groupId>org.testng</groupId>
            <artifactId>testng</artifactId>
            <version>${testng.version}</version>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.assertj</groupId>
            <artifactId>assertj-core</artifactId>
            <version>${assertj.version}</version>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <finalName>test-data-generator</finalName>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-shade-plugin</artifactId>
                <version>${shade.version}</version>
                <executions>
                    <execution>
                        <phase>package</phase>
                        <goals><goal>shade</goal></goals>
                        <configuration>
                            <transformers>
                                <transformer implementation="org.apache.maven.plugins.shade.resource.ManifestResourceTransformer">
                                    <mainClass>io.example.qa.gen.Main</mainClass>
                                </transformer>
                                <transformer implementation="org.apache.maven.plugins.shade.resource.ServicesResourceTransformer"/>
                            </transformers>
                        </configuration>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: Register the test-data-generator module in the parent + add a Main stub**

Add `<module>test-data-generator</module>` to the parent `pom.xml` `<modules>` so it now lists all three:
```xml
    <modules>
        <module>data-fabrica</module>
        <module>autotests</module>
        <module>test-data-generator</module>
    </modules>
```
Then create the Main stub at `test-data-generator/src/main/java/io/example/qa/gen/Main.java`:
```java
package io.example.qa.gen;

public final class Main {
    private Main() {}
    public static void main(String[] args) {
        System.out.println("test-data-generator (stub) — wiring added in later tasks");
    }
}
```

- [ ] **Step 3: Build the shaded jar**

Run: `cd repo/automation_test && mvn -o -pl test-data-generator -am clean package -DskipTests`
Expected: `BUILD SUCCESS`; `test-data-generator/target/test-data-generator.jar` exists.

- [ ] **Step 4: Smoke-run the jar**

Run: `java -jar test-data-generator/target/test-data-generator.jar`
Expected: prints `test-data-generator (stub) …`.

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "build: add test-data-generator module skeleton (shaded jar)"
```

---

## Phase 1 — Customer & Lead provisioning in `data-fabrica`

### Task 4: `UsersApiClient.changePassword` + `ChangePasswordRequest`

**Files:**
- Create: `data-fabrica/src/main/java/io/example/qa/api/dto/request/ChangePasswordRequest.java`
- Modify: `data-fabrica/src/main/java/io/example/qa/api/client/UsersApiClient.java`

**Interfaces:**
- Produces: `void UsersApiClient.changePassword(String bearerToken, long userId, String newPassword)` → `POST /users/{userId}/change-password`.

- [ ] **Step 1: Create the request DTO**

```java
package io.example.qa.api.dto.request;

import lombok.Builder;
import lombok.Value;

/** POST /users/{userId}/change-password body. Field name is camelCase {@code newPassword}. */
@Value
@Builder
public class ChangePasswordRequest {
    String newPassword;
}
```

- [ ] **Step 2: Add `changePassword` to `UsersApiClient`** (mirror the existing client style — `given().baseUri(Config.apiBaseUrl()).filter(new AllureRestAssured())…`)

```java
@Step("API: change password for user {userId}")
public void changePassword(String bearerToken, long userId, String newPassword) {
    given()
            .baseUri(Config.apiBaseUrl())
            .filter(new AllureRestAssured())
            .header("Authorization", "Bearer " + bearerToken)
            .contentType(ContentType.JSON)
            .body(ChangePasswordRequest.builder().newPassword(newPassword).build())
            .when()
            .post("/users/" + userId + "/change-password")
            .then()
            .statusCode(anyOf(is(200), is(204)));
}
```
(Add the imports `ChangePasswordRequest`, `ContentType`, `org.hamcrest.Matchers.anyOf/is` if not already present.)

- [ ] **Step 3: Compile**

Run: `mvn -o -pl data-fabrica compile`
Expected: `BUILD SUCCESS`.

- [ ] **Step 4: Commit**

```bash
git add -A && git commit -m "feat(data-fabrica): UsersApiClient.changePassword"
```

---

### Task 5: Customer provisioning (`CustomersApiClient` + `CustomerFactory` + `TestCustomer`)

**Files:**
- Create: `data-fabrica/.../api/dto/request/CustomerCreateRequest.java`
- Create: `data-fabrica/.../api/dto/response/CustomerResponse.java`
- Create: `data-fabrica/.../api/client/CustomersApiClient.java`
- Create: `data-fabrica/.../factory/model/TestCustomer.java`
- Create: `data-fabrica/.../factory/CustomerFactory.java`

**Interfaces:**
- Consumes: `Config`, `AuthApiClient`, `Fake`.
- Produces: `TestCustomer CustomerFactory.createForAgent(long brandId, long agentExternalId, String country)`; `CustomerResponse CustomerFactory.fetchById(String id)`; `void cleanup()`; `List<TestCustomer> provisioned()`.

> **Verify-first (the FE/BE source is the oracle):** before writing the client, confirm the exact `POST /customers` request shape and success code from `repo/api/internal/application/dto/customer.go` + the `CreateCustomer` handler + Swagger. Known: fields include `firstName`, `lastName`, `agentId *int64` (= agent external_id), `brandId *uint`, `country`, and a `contacts.email` that is mandatory. Adjust the DTO below to the verified field names/nesting.

- [ ] **Step 1: `TestCustomer` model**

```java
package io.example.qa.factory.model;

import lombok.Value;

@Value
public class TestCustomer {
    String id;
    long brandId;
    long agentExternalId;
    String firstName;
    String lastName;
    String email;
    String country;
    boolean isLead;   // always false for customers created via POST /customers
}
```

- [ ] **Step 2: `CustomerCreateRequest` + `CustomerResponse` DTOs** (shape per the verify-first note)

```java
package io.example.qa.api.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CustomerCreateRequest {
    String firstName;
    String lastName;
    Long agentId;     // agent external_id
    Long brandId;
    String country;
    Contacts contacts;

    @Value
    @Builder
    public static class Contacts {
        String email;
    }
}
```
```java
package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomerResponse {
    private String id;
    private String firstName;
    private String lastName;
    private Long brandId;
}
```

- [ ] **Step 3: `CustomersApiClient`** (mirror `StatusesApiClient`; verify success code — `201` assumed, change to `200` if the handler returns that)

```java
package io.example.qa.api.client;

import io.example.qa.api.dto.request.CustomerCreateRequest;
import io.example.qa.api.dto.response.CustomerResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.http.ContentType;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;

public class CustomersApiClient {

    @Step("API: create customer {req.firstName} {req.lastName} (brand {req.brandId})")
    public CustomerResponse create(String bearerToken, CustomerCreateRequest req) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .contentType(ContentType.JSON)
                .body(req)
                .when()
                .post("/customers")
                .then()
                .statusCode(anyOf(is(200), is(201)))
                .extract()
                .as(CustomerResponse.class);
    }
}
```

- [ ] **Step 4: `CustomerFactory`** (same contract as `StatusFactory`)

```java
package io.example.qa.factory;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.CustomersApiClient;
import io.example.qa.api.dto.request.CustomerCreateRequest;
import io.example.qa.api.dto.response.CustomerResponse;
import io.example.qa.config.Config;
import io.example.qa.factory.model.TestCustomer;
import io.example.qa.util.Fake;
import io.qameta.allure.Step;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/** Provisions CRM customers (is_lead=false) via POST /customers, assigned to an agent by external_id. */
public class CustomerFactory {

    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());

    private final AuthApiClient authApi = new AuthApiClient();
    private final CustomersApiClient customersApi = new CustomersApiClient();
    private final List<TestCustomer> created = new ArrayList<>();
    private String adminToken;

    public String adminToken() {
        if (adminToken == null) {
            adminToken = authApi.login(Config.adminEmail(), Config.adminPassword()).getToken();
        }
        return adminToken;
    }

    private static String uniqueEmail() {
        return "qa-cust-" + System.currentTimeMillis() + "-"
                + Long.toString(SEQ.incrementAndGet(), 36) + "@example.test";
    }

    @Step("Provision a customer on brand {brandId} for agent ext-id {agentExternalId} via API")
    public TestCustomer createForAgent(long brandId, long agentExternalId, String country) {
        String first = Fake.get().name().firstName();
        String last = Fake.get().name().lastName();
        String email = uniqueEmail();
        CustomerResponse r = customersApi.create(adminToken(), CustomerCreateRequest.builder()
                .firstName(first).lastName(last)
                .agentId(agentExternalId)
                .brandId(brandId)
                .country(country)
                .contacts(CustomerCreateRequest.Contacts.builder().email(email).build())
                .build());
        TestCustomer c = new TestCustomer(r.getId(), brandId, agentExternalId, first, last, email, country, false);
        created.add(c);
        return c;
    }

    public List<TestCustomer> provisioned() {
        return Collections.unmodifiableList(created);
    }
}
```
(No `cleanup()` — there is no DELETE-customer endpoint; the generator never cleans up anyway. If autotests later need teardown it is a DB script, per `reference_pool_cleanup`.)

- [ ] **Step 5: Compile**

Run: `mvn -o -pl data-fabrica compile`
Expected: `BUILD SUCCESS`.

- [ ] **Step 6: Live smoke (manual, against pre-prod)** — prove a customer is created and assigned. Write a throwaway `main` or a `@Test` in `autotests` that seeds a brand + a mapped brand-agent, then `customerFactory.createForAgent(brand.getId(), agent.getSourceUserId(), "GB")`, and asserts the returned id is non-null and a `GET /customers?...` row carries that agent. Delete the throwaway after verifying. Record the verified request shape in a comment on `CustomerCreateRequest`.

- [ ] **Step 7: Commit**

```bash
git add -A && git commit -m "feat(data-fabrica): CustomerFactory + CustomersApiClient (POST /customers)"
```

---

### Task 6: Lead provisioning (`ImportApiClient` + `LeadFactory` + `TestLead`)

**Files:**
- Create: `data-fabrica/.../api/dto/request/ImportLeadRequest.java`
- Create: `data-fabrica/.../api/dto/response/ImportLeadsResponse.java`
- Create: `data-fabrica/.../api/client/ImportApiClient.java`
- Create: `data-fabrica/.../factory/model/TestLead.java`
- Create: `data-fabrica/.../factory/LeadFactory.java`

**Interfaces:**
- Consumes: `Config`, `Fake`. The brand `X-Api-Key` comes from `BrandUserFactory.enableIntegration(brandId)`.
- Produces: `TestLead LeadFactory.importForAgent(String apiKey, long agentExternalId, String country)` → `POST /integration/import-leads` (brand resolved from the API key; lead = customer with `is_lead=true`).

> **Verify-first:** confirm `ImportLeadRequest` against `repo/api/internal/application/dto/integration.go` (lines ~59–68): `client_id` (required), `first_name` (required), `last_name` (required), `phone_number` (required), `telegram_username`, `agent_id`, `country`, `total_deposit`, `sales_status`, `registration_date`. Auth header is the brand `X-Api-Key` (same header `BrandUsersApiClient.importUsers` uses — confirm its exact name).

- [ ] **Step 1: `ImportLeadRequest` DTO** (snake_case JSON — match the Go tags)

```java
package io.example.qa.api.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ImportLeadRequest {
    @JsonProperty("client_id")     long clientId;
    @JsonProperty("first_name")    String firstName;
    @JsonProperty("last_name")     String lastName;
    @JsonProperty("phone_number")  String phoneNumber;
    @JsonProperty("agent_id")      long agentId;     // agent external_id
    @JsonProperty("country")       String country;
}
```

- [ ] **Step 2: `ImportLeadsResponse` DTO** (mirror `ImportResponse`: imported/failed counts)

```java
package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ImportLeadsResponse {
    private int imported;
    private int failed;
}
```

- [ ] **Step 3: `ImportApiClient`** (the lead import is a brand-scoped, X-Api-Key-authenticated POST taking an array)

```java
package io.example.qa.api.client;

import io.example.qa.api.dto.request.ImportLeadRequest;
import io.example.qa.api.dto.response.ImportLeadsResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.http.ContentType;

import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;

public class ImportApiClient {

    @Step("API: import {leads.size} lead(s) via integration (X-Api-Key)")
    public ImportLeadsResponse importLeads(String apiKey, List<ImportLeadRequest> leads) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("X-Api-Key", apiKey)
                .contentType(ContentType.JSON)
                .body(leads)
                .when()
                .post("/integration/import-leads")
                .then()
                .statusCode(anyOf(is(200), is(201)))
                .extract()
                .as(ImportLeadsResponse.class);
    }
}
```

- [ ] **Step 4: `TestLead` model + `LeadFactory`**

```java
package io.example.qa.factory.model;

import lombok.Value;

@Value
public class TestLead {
    long clientId;
    long agentExternalId;
    String firstName;
    String lastName;
    String phoneNumber;
    String country;
}
```
```java
package io.example.qa.factory;

import io.example.qa.api.client.ImportApiClient;
import io.example.qa.api.dto.request.ImportLeadRequest;
import io.example.qa.api.dto.response.ImportLeadsResponse;
import io.example.qa.factory.model.TestLead;
import io.example.qa.util.Fake;
import io.qameta.allure.Step;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/** Provisions leads (customers with is_lead=true) via POST /integration/import-leads, by agent external_id. */
public class LeadFactory {

    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());
    private final ImportApiClient importApi = new ImportApiClient();
    private final List<TestLead> created = new ArrayList<>();

    private static long uniqueClientId() {
        return 700_000_000L + (Math.abs(SEQ.incrementAndGet()) % 290_000_000L);
    }

    @Step("Import a lead for agent ext-id {agentExternalId} via integration")
    public TestLead importForAgent(String apiKey, long agentExternalId, String country, String phone) {
        long clientId = uniqueClientId();
        String first = Fake.get().name().firstName();
        String last = Fake.get().name().lastName();
        ImportLeadsResponse r = importApi.importLeads(apiKey, List.of(ImportLeadRequest.builder()
                .clientId(clientId).firstName(first).lastName(last)
                .phoneNumber(phone).agentId(agentExternalId).country(country)
                .build()));
        if (r.getFailed() > 0) {
            throw new IllegalStateException("import-leads failed for clientId " + clientId);
        }
        TestLead lead = new TestLead(clientId, agentExternalId, first, last, phone, country);
        created.add(lead);
        return lead;
    }

    public List<TestLead> provisioned() {
        return Collections.unmodifiableList(created);
    }
}
```

- [ ] **Step 5: Compile + live smoke** (seed brand → enable integration → import one lead → assert `imported==1`). Run `mvn -o -pl data-fabrica compile`; expected `BUILD SUCCESS`. Do the live import smoke manually against pre-prod and confirm the lead lands with `is_lead=true`.

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat(data-fabrica): LeadFactory + ImportApiClient (integration import-leads)"
```

---

## Phase 2 — Generator core (`test-data-generator`)

### Task 7: `DistributionStrategy` (pure, TDD)

**Files:**
- Create: `test-data-generator/src/main/java/io/example/qa/gen/DistributionStrategy.java`
- Test: `test-data-generator/src/test/java/io/example/qa/gen/DistributionStrategyTest.java`

**Interfaces:**
- Produces: `enum DistributionStrategy { EVEN, REMAINDER }`; `int[] split(int total, int buckets)`; `static DistributionStrategy from(String s)`.

- [ ] **Step 1: Write the failing test**

```java
package io.example.qa.gen;

import org.testng.annotations.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class DistributionStrategyTest {

    @Test public void evenBalancesRemainderToFrontBuckets() {
        assertThat(DistributionStrategy.EVEN.split(10, 3)).containsExactly(4, 3, 3);
    }
    @Test public void evenExactDivision() {
        assertThat(DistributionStrategy.EVEN.split(9, 3)).containsExactly(3, 3, 3);
    }
    @Test public void remainderDumpsLeftoverOnLastBucket() {
        assertThat(DistributionStrategy.REMAINDER.split(10, 3)).containsExactly(3, 3, 4);
    }
    @Test public void fewerThanBuckets() {
        assertThat(DistributionStrategy.EVEN.split(2, 3)).containsExactly(1, 1, 0);
        assertThat(DistributionStrategy.REMAINDER.split(2, 3)).containsExactly(0, 0, 2);
    }
    @Test public void zeroTotal() {
        assertThat(DistributionStrategy.EVEN.split(0, 3)).containsExactly(0, 0, 0);
    }
    @Test public void zeroBucketsYieldsEmpty() {
        assertThat(DistributionStrategy.EVEN.split(5, 0)).isEmpty();
    }
    @Test public void fromIsCaseInsensitive() {
        assertThat(DistributionStrategy.from("Even")).isEqualTo(DistributionStrategy.EVEN);
        assertThat(DistributionStrategy.from("REMAINDER")).isEqualTo(DistributionStrategy.REMAINDER);
    }
    @Test public void fromRejectsUnknown() {
        assertThatThrownBy(() -> DistributionStrategy.from("nope"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
```

- [ ] **Step 2: Run it to verify it fails**

Run: `cd repo/automation_test && mvn -o -pl test-data-generator test -Dtest=DistributionStrategyTest`
Expected: FAIL — `DistributionStrategy` does not exist / does not compile.

- [ ] **Step 3: Implement**

```java
package io.example.qa.gen;

import java.util.Locale;

/** How a total count is spread across N buckets. Pure — no I/O. */
public enum DistributionStrategy {
    /** Balanced round-robin: the {@code total % buckets} remainder goes one-each to the FIRST buckets. */
    EVEN,
    /** Each bucket gets {@code floor(total/buckets)}; the whole leftover lands on the LAST bucket. */
    REMAINDER;

    public int[] split(int total, int buckets) {
        if (buckets <= 0) {
            return new int[0];
        }
        int[] out = new int[buckets];
        int base = total / buckets;
        int rem = total - base * buckets;
        for (int i = 0; i < buckets; i++) {
            out[i] = base;
        }
        if (this == EVEN) {
            for (int i = 0; i < rem; i++) {
                out[i]++;
            }
        } else { // REMAINDER
            out[buckets - 1] += rem;
        }
        return out;
    }

    public static DistributionStrategy from(String s) {
        if (s == null) {
            throw new IllegalArgumentException("distribution must not be null");
        }
        return DistributionStrategy.valueOf(s.trim().toUpperCase(Locale.ROOT));
    }
}
```

- [ ] **Step 4: Run to verify pass**

Run: `mvn -o -pl test-data-generator test -Dtest=DistributionStrategyTest`
Expected: PASS (8 tests).

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "feat(generator): DistributionStrategy (even/remainder) + tests"
```

---

### Task 8: `GenerationPlan` (immutable input + validation, TDD)

**Files:**
- Create: `test-data-generator/src/main/java/io/example/qa/gen/GenerationPlan.java`
- Test: `test-data-generator/src/test/java/io/example/qa/gen/GenerationPlanTest.java`

**Interfaces:**
- Produces: `@Value @Builder GenerationPlan` with fields `env, brands, usersPerBrand, countryTrunks (Map<String,Integer>), globalTrunks, statuses, leadQueues, customers, leads, lqTrunkDistribution, customerDistribution, leadDistribution, runLabel, dryRun`; `void validate()` (throws `IllegalArgumentException`); `static Map<String,Integer> parseCountryTrunks(String spec)` (`"GB:2,DE:1"`).

- [ ] **Step 1: Write the failing test**

```java
package io.example.qa.gen;

import org.testng.annotations.Test;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;

public class GenerationPlanTest {

    private GenerationPlan.GenerationPlanBuilder valid() {
        return GenerationPlan.builder()
                .env("pre-prod").brands(2).usersPerBrand(3)
                .countryTrunks(Map.of("GB", 2)).globalTrunks(1)
                .statuses(4).leadQueues(2).customers(10).leads(20)
                .lqTrunkDistribution(DistributionStrategy.EVEN)
                .customerDistribution(DistributionStrategy.EVEN)
                .leadDistribution(DistributionStrategy.REMAINDER)
                .dryRun(false);
    }

    @Test public void validPlanPasses() {
        valid().build().validate(); // no throw
    }
    @Test public void parsesCountryTrunkSpec() {
        assertThat(GenerationPlan.parseCountryTrunks("GB:2, DE:1"))
                .containsEntry("GB", 2).containsEntry("DE", 1);
    }
    @Test public void parsesEmptySpecToEmptyMap() {
        assertThat(GenerationPlan.parseCountryTrunks("")).isEmpty();
    }
    @Test public void negativeBrandsRejected() {
        assertThatThrownBy(() -> valid().brands(-1).build().validate())
                .isInstanceOf(IllegalArgumentException.class);
    }
    @Test public void customersButNoUsersRejected() {
        assertThatThrownBy(() -> valid().usersPerBrand(0).customers(5).build().validate())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("users");
    }
    @Test public void leadsRequireBrandIntegrationUsers() {
        assertThatThrownBy(() -> valid().usersPerBrand(0).leads(5).build().validate())
                .isInstanceOf(IllegalArgumentException.class);
    }
    @Test public void badCountryTrunkSpecRejected() {
        assertThatThrownBy(() -> GenerationPlan.parseCountryTrunks("GB:notanumber"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: `mvn -o -pl test-data-generator test -Dtest=GenerationPlanTest`
Expected: FAIL — `GenerationPlan` missing.

- [ ] **Step 3: Implement**

```java
package io.example.qa.gen;

import lombok.Builder;
import lombok.Value;

import java.util.LinkedHashMap;
import java.util.Map;

@Value
@Builder
public class GenerationPlan {
    String env;
    int brands;
    int usersPerBrand;
    Map<String, Integer> countryTrunks; // ISO alpha-2 → count, per brand
    int globalTrunks;
    int statuses;
    int leadQueues;
    int customers;
    int leads;
    DistributionStrategy lqTrunkDistribution;
    DistributionStrategy customerDistribution;
    DistributionStrategy leadDistribution;
    String runLabel;
    boolean dryRun;

    /** Parse "GB:2,DE:1" → {GB=2, DE=1}. Empty/blank → empty map. */
    public static Map<String, Integer> parseCountryTrunks(String spec) {
        Map<String, Integer> out = new LinkedHashMap<>();
        if (spec == null || spec.isBlank()) {
            return out;
        }
        for (String pair : spec.split(",")) {
            String p = pair.trim();
            if (p.isEmpty()) continue;
            String[] kv = p.split(":");
            if (kv.length != 2) {
                throw new IllegalArgumentException("Bad country-trunk spec '" + p + "' (expected CODE:count)");
            }
            String code = kv[0].trim().toUpperCase(java.util.Locale.ROOT);
            int count;
            try {
                count = Integer.parseInt(kv[1].trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Bad count in '" + p + "'", e);
            }
            if (code.length() != 2 || count < 0) {
                throw new IllegalArgumentException("Bad country-trunk entry '" + p + "'");
            }
            out.merge(code, count, Integer::sum);
        }
        return out;
    }

    public void validate() {
        nonNeg("brands", brands);
        nonNeg("usersPerBrand", usersPerBrand);
        nonNeg("globalTrunks", globalTrunks);
        nonNeg("statuses", statuses);
        nonNeg("leadQueues", leadQueues);
        nonNeg("customers", customers);
        nonNeg("leads", leads);
        if (env == null || env.isBlank()) {
            throw new IllegalArgumentException("env is required");
        }
        if ((customers > 0 || leads > 0) && usersPerBrand < 1) {
            throw new IllegalArgumentException(
                "customers/leads need at least 1 user per brand (assigned by agent external_id)");
        }
        if (countryTrunks != null) {
            countryTrunks.forEach((code, n) -> {
                if (code == null || code.length() != 2) {
                    throw new IllegalArgumentException("country code must be ISO alpha-2: " + code);
                }
                nonNeg("countryTrunks[" + code + "]", n);
            });
        }
    }

    private static void nonNeg(String field, int v) {
        if (v < 0) {
            throw new IllegalArgumentException(field + " must be >= 0 (was " + v + ")");
        }
    }
}
```

- [ ] **Step 4: Run to verify pass**

Run: `mvn -o -pl test-data-generator test -Dtest=GenerationPlanTest`
Expected: PASS (7 tests).

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "feat(generator): GenerationPlan + validation + country-trunk parsing"
```

---

### Task 9: `GenerationManifest` (output, TDD on serialization)

**Files:**
- Create: `test-data-generator/src/main/java/io/example/qa/gen/GenerationManifest.java`
- Test: `test-data-generator/src/test/java/io/example/qa/gen/GenerationManifestTest.java`

**Interfaces:**
- Produces: a mutable accumulator with nested `@Data` classes `BrandEntry { long id; String name; List<AgentEntry> agents; List<String> trunks; List<String> leadQueues; int customers; int leads; }`, `AgentEntry { long dialerUserId; long externalId; String email; String password; }`; methods `BrandEntry addBrand(long id, String name)`, `String toJson()`, `String toPrettyText()`, `void writeJson(java.nio.file.Path p)`.

- [ ] **Step 1: Write the failing test**

```java
package io.example.qa.gen;

import org.testng.annotations.Test;
import static org.assertj.core.api.Assertions.assertThat;

public class GenerationManifestTest {

    @Test public void serialisesBrandAndAgentToJson() {
        GenerationManifest m = new GenerationManifest("pre-prod", "demo24");
        GenerationManifest.BrandEntry b = m.addBrand(44, "0Qabc");
        b.getAgents().add(new GenerationManifest.AgentEntry(101, 100200300L, "a@example.test", "Test1234!"));
        b.setCustomers(10);
        String json = m.toJson();
        assertThat(json).contains("\"env\"").contains("pre-prod")
                .contains("100200300").contains("a@example.test").contains("\"customers\"");
    }

    @Test public void prettyTextListsCredentials() {
        GenerationManifest m = new GenerationManifest("stage", null);
        GenerationManifest.BrandEntry b = m.addBrand(7, "0Qx");
        b.getAgents().add(new GenerationManifest.AgentEntry(9, 555L, "x@example.test", "Test1234!"));
        assertThat(m.toPrettyText()).contains("brand 7").contains("x@example.test").contains("Test1234!");
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: `mvn -o -pl test-data-generator test -Dtest=GenerationManifestTest`
Expected: FAIL — `GenerationManifest` missing.

- [ ] **Step 3: Implement**

```java
package io.example.qa.gen;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Accumulates everything the generator created; serialises to JSON (artifact) + pretty text (log). */
@Getter
public class GenerationManifest {

    private static final ObjectMapper MAPPER =
            new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT)
                              .setSerializationInclusion(JsonInclude.Include.NON_NULL);

    private final String env;
    private final String runLabel;
    private final List<String> statuses = new ArrayList<>();
    private final List<BrandEntry> brands = new ArrayList<>();

    public GenerationManifest(String env, String runLabel) {
        this.env = env;
        this.runLabel = runLabel;
    }

    public BrandEntry addBrand(long id, String name) {
        BrandEntry b = new BrandEntry(id, name);
        brands.add(b);
        return b;
    }

    public String toJson() {
        try {
            return MAPPER.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("manifest serialise failed", e);
        }
    }

    public void writeJson(Path p) {
        try {
            Files.writeString(p, toJson());
        } catch (IOException e) {
            throw new IllegalStateException("manifest write failed: " + p, e);
        }
    }

    public String toPrettyText() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Test-data generation manifest ===\n");
        sb.append("env: ").append(env);
        if (runLabel != null) sb.append("  label: ").append(runLabel);
        sb.append('\n').append("global statuses: ").append(statuses.size()).append('\n');
        for (BrandEntry b : brands) {
            sb.append("\nbrand ").append(b.getId()).append(" \"").append(b.getName()).append("\"\n");
            sb.append("  trunks: ").append(b.getTrunks().size())
              .append("  lead-queues: ").append(b.getLeadQueues().size())
              .append("  customers: ").append(b.getCustomers())
              .append("  leads: ").append(b.getLeads()).append('\n');
            for (AgentEntry a : b.getAgents()) {
                sb.append("    agent ext-id=").append(a.getExternalId())
                  .append(" login=").append(a.getEmail())
                  .append(" pass=").append(a.getPassword()).append('\n');
            }
        }
        return sb.toString();
    }

    @Data
    public static class BrandEntry {
        private final long id;
        private final String name;
        private final List<AgentEntry> agents = new ArrayList<>();
        private final List<String> trunks = new ArrayList<>();
        private final List<String> leadQueues = new ArrayList<>();
        private int customers;
        private int leads;
    }

    @Data
    @AllArgsConstructor
    public static class AgentEntry {
        private long dialerUserId;
        private long externalId;
        private String email;
        private String password;
    }
}
```

- [ ] **Step 4: Run to verify pass**

Run: `mvn -o -pl test-data-generator test -Dtest=GenerationManifestTest`
Expected: PASS (2 tests).

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "feat(generator): GenerationManifest (json artifact + pretty log)"
```

---

### Task 10: `GenerationOrchestrator` (sequences the factories)

**Files:**
- Create: `test-data-generator/src/main/java/io/example/qa/gen/GenerationOrchestrator.java`

**Interfaces:**
- Consumes: `BrandFactory`, `BrandUserFactory`, `UsersApiClient`, `StatusFactory`, `SipTrunkFactory`, `LeadQueueFactory`, `CustomerFactory`, `LeadFactory`, `DistributionStrategy`, `GenerationPlan`, `GenerationManifest`.
- Produces: `GenerationManifest GenerationOrchestrator.run()`.

> No unit test — this is integration glue. It is exercised by the live dry-run/real-run in Task 11. Keep it thin: it only sequences factory calls + records the manifest; all logic lives in the factories and `DistributionStrategy`.

- [ ] **Step 1: Implement the orchestrator**

```java
package io.example.qa.gen;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.UsersApiClient;
import io.example.qa.config.Config;
import io.example.qa.factory.*;
import io.example.qa.factory.model.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Executes a GenerationPlan against a live env in FK-safe order. Never cleans up. */
public class GenerationOrchestrator {

    private static final String AGENT_PASSWORD = "Test1234!";
    // GB/DE have real test phone ranges in SipTrunkFactory; other countries get an E.164-shaped placeholder.
    private static final String FALLBACK_PHONE = "+10000000000";

    private final GenerationPlan plan;
    private final GenerationManifest manifest;

    private final AuthApiClient authApi = new AuthApiClient();
    private final UsersApiClient usersApi = new UsersApiClient();
    private final BrandFactory brandFactory = new BrandFactory();
    private final BrandUserFactory brandUserFactory = new BrandUserFactory();
    private final StatusFactory statusFactory = new StatusFactory();
    private final SipTrunkFactory sipFactory = new SipTrunkFactory();
    private final LeadQueueFactory lqFactory = new LeadQueueFactory();
    private final CustomerFactory customerFactory = new CustomerFactory();
    private final LeadFactory leadFactory = new LeadFactory();

    private String adminToken;

    public GenerationOrchestrator(GenerationPlan plan, GenerationManifest manifest) {
        this.plan = plan;
        this.manifest = manifest;
    }

    private String adminToken() {
        if (adminToken == null) {
            adminToken = authApi.login(Config.adminEmail(), Config.adminPassword()).getToken();
        }
        return adminToken;
    }

    public GenerationManifest run() {
        // Statuses are global → once.
        for (int i = 0; i < plan.getStatuses(); i++) {
            manifest.getStatuses().add(statusFactory.create().getName());
        }
        for (int b = 0; b < plan.getBrands(); b++) {
            TestBrand brand = brandFactory.create();
            GenerationManifest.BrandEntry entry = manifest.addBrand(brand.getId(), brand.getName());

            // Per-brand agents via the integration import (they carry external_id).
            String apiKey = brandUserFactory.enableIntegration(brand.getId());
            List<TestBrandUser> agents = new ArrayList<>();
            for (int u = 0; u < plan.getUsersPerBrand(); u++) {
                TestBrandUser agent = brandUserFactory.importMapped(brand.getId());
                if (agent.getDialerUserId() != 0) {
                    usersApi.changePassword(adminToken(), agent.getDialerUserId(), AGENT_PASSWORD);
                }
                agents.add(agent);
                entry.getAgents().add(new GenerationManifest.AgentEntry(
                        agent.getDialerUserId(), agent.getSourceUserId(), agent.getEmail(), AGENT_PASSWORD));
            }

            // Trunks: country-specific then global.
            List<TestSipTrunk> trunks = new ArrayList<>();
            for (Map.Entry<String, Integer> ct : plan.getCountryTrunks().entrySet()) {
                for (int t = 0; t < ct.getValue(); t++) {
                    TestSipTrunk trunk = sipFactory.createForCountry(brand.getId(), ct.getKey(), true);
                    trunks.add(trunk);
                    entry.getTrunks().add(trunk.getName() + " (" + ct.getKey() + ")");
                }
            }
            for (int g = 0; g < plan.getGlobalTrunks(); g++) {
                TestSipTrunk trunk = sipFactory.createGlobal(brand.getId(), true);
                trunks.add(trunk);
                entry.getTrunks().add(trunk.getName() + " (global)");
            }

            // Lead queues: distribute trunks across them; assign all brand agents to each LQ.
            List<Long> agentIds = agents.stream()
                    .map(TestBrandUser::getDialerUserId).filter(id -> id != 0).toList();
            int[] trunkSplit = plan.getLqTrunkDistribution().split(trunks.size(), plan.getLeadQueues());
            int cursor = 0;
            for (int q = 0; q < plan.getLeadQueues(); q++) {
                List<Long> trunkIds = new ArrayList<>();
                for (int k = 0; k < trunkSplit[q]; k++) {
                    trunkIds.add(parseTrunkId(trunks.get(cursor++).getId()));
                }
                TestLeadQueue lq = lqFactory.createForBrand(
                        brand.getId(), brand.getName(), LeadQueueFactory.uniqueName(), agentIds, trunkIds);
                entry.getLeadQueues().add(lq.getName());
            }

            // Customers + leads distributed across the brand's agents by external_id.
            if (!agents.isEmpty()) {
                String country = plan.getCountryTrunks().keySet().stream().findFirst().orElse("GB");
                int[] custSplit = plan.getCustomerDistribution().split(plan.getCustomers(), agents.size());
                int[] leadSplit = plan.getLeadDistribution().split(plan.getLeads(), agents.size());
                for (int a = 0; a < agents.size(); a++) {
                    long extId = agents.get(a).getSourceUserId();
                    for (int c = 0; c < custSplit[a]; c++) {
                        customerFactory.createForAgent(brand.getId(), extId, country);
                    }
                    for (int l = 0; l < leadSplit[a]; l++) {
                        leadFactory.importForAgent(apiKey, extId, country, phoneFor(country));
                    }
                }
                entry.setCustomers(plan.getCustomers());
                entry.setLeads(plan.getLeads());
            }
        }
        return manifest;
    }

    private static long parseTrunkId(String id) {
        try { return Long.parseLong(id); } catch (NumberFormatException e) { return 0L; }
    }

    private static String phoneFor(String country) {
        return switch (country) {
            case "GB" -> SipTrunkFactory.gbPhone();
            case "DE" -> SipTrunkFactory.dePhone();
            default -> FALLBACK_PHONE;
        };
    }
}
```

> **Verify-first during the live run:** confirm `LeadQueueFactory.createForBrand(brandId, brandName, name, userIds, trunkIds)` signature and `TestBrandUser` getters (`getSourceUserId`, `getDialerUserId`, `getEmail`). Adjust calls to the real signatures (they are in `data-fabrica`).

- [ ] **Step 2: Compile**

Run: `mvn -o -pl test-data-generator -am test-compile`
Expected: `BUILD SUCCESS`.

- [ ] **Step 3: Commit**

```bash
git add -A && git commit -m "feat(generator): GenerationOrchestrator (sequences factories, no cleanup)"
```

---

### Task 11: `Main` (picocli wiring) + live verification

**Files:**
- Modify: `test-data-generator/src/main/java/io/example/qa/gen/Main.java`

**Interfaces:**
- Produces: a `java -jar` entry point mapping CLI options → `GenerationPlan` → (dry-run print | orchestrator run) → manifest (pretty to stdout + JSON to `--manifest` path).

- [ ] **Step 1: Implement `Main` with picocli**

```java
package io.example.qa.gen;

import io.example.qa.config.Config;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Path;
import java.util.concurrent.Callable;

@Command(name = "test-data-generator", mixinStandardHelpOptions = true,
        description = "Pump test data (brands/users/trunks/statuses/LQ/customers/leads) into a CRM env.")
public final class Main implements Callable<Integer> {

    @Option(names = "--env", required = true, description = "Target env: pre-prod | stage | release | demo") String env;
    @Option(names = "--brands", defaultValue = "0") int brands;
    @Option(names = "--users-per-brand", defaultValue = "0") int usersPerBrand;
    @Option(names = "--country-trunks", defaultValue = "", description = "e.g. GB:2,DE:1") String countryTrunks;
    @Option(names = "--global-trunks", defaultValue = "0") int globalTrunks;
    @Option(names = "--statuses", defaultValue = "0") int statuses;
    @Option(names = "--lead-queues", defaultValue = "0") int leadQueues;
    @Option(names = "--customers", defaultValue = "0") int customers;
    @Option(names = "--leads", defaultValue = "0") int leads;
    @Option(names = "--lq-trunk-distribution", defaultValue = "even") String lqDist;
    @Option(names = "--customer-distribution", defaultValue = "even") String custDist;
    @Option(names = "--lead-distribution", defaultValue = "even") String leadDist;
    @Option(names = "--run-label", defaultValue = "") String runLabel;
    @Option(names = "--manifest", defaultValue = "manifest.json") String manifestPath;
    @Option(names = "--dry-run", defaultValue = "false") boolean dryRun;

    @Override
    public Integer call() {
        GenerationPlan plan = GenerationPlan.builder()
                .env(env).brands(brands).usersPerBrand(usersPerBrand)
                .countryTrunks(GenerationPlan.parseCountryTrunks(countryTrunks))
                .globalTrunks(globalTrunks).statuses(statuses).leadQueues(leadQueues)
                .customers(customers).leads(leads)
                .lqTrunkDistribution(DistributionStrategy.from(lqDist))
                .customerDistribution(DistributionStrategy.from(custDist))
                .leadDistribution(DistributionStrategy.from(leadDist))
                .runLabel(runLabel.isBlank() ? null : runLabel)
                .dryRun(dryRun)
                .build();
        plan.validate();

        System.out.println("Target API: " + Config.apiBaseUrl() + "  (env=" + env + ")");
        if (dryRun) {
            System.out.println("DRY RUN — plan validated, nothing created:\n" + plan);
            return 0;
        }
        GenerationManifest manifest = new GenerationManifest(env, plan.getRunLabel());
        new GenerationOrchestrator(plan, manifest).run();
        manifest.writeJson(Path.of(manifestPath));
        System.out.println(manifest.toPrettyText());
        System.out.println("Manifest written to " + manifestPath);
        return 0;
    }

    public static void main(String[] args) {
        System.exit(new CommandLine(new Main()).execute(args));
    }
}
```

> The generator resolves the API host the same way the autotests do: pass `-DapiBaseUrl=…` (and admin creds via `-DadminEmail/-DadminPassword` or the `UI_AUTO_ADMIN_*` env vars). The CI job sets these from `$ENV` + secrets (Task 12).

- [ ] **Step 2: Build the jar**

Run: `mvn -o -pl test-data-generator -am clean package`
Expected: `BUILD SUCCESS`; all unit tests pass; jar produced.

- [ ] **Step 3: Dry-run (no env needed)**

Run:
```bash
java -jar test-data-generator/target/test-data-generator.jar \
  --env=pre-prod --brands=2 --users-per-brand=3 --country-trunks=GB:2,DE:1 \
  --global-trunks=1 --statuses=4 --lead-queues=2 --customers=10 --leads=20 \
  --customer-distribution=even --lead-distribution=remainder --dry-run=true
```
Expected: prints the resolved plan, exits 0, creates nothing.

- [ ] **Step 4: Small REAL run against pre-prod (verification)**

Run:
```bash
java -DapiBaseUrl=https://api.example.com \
     -DadminEmail="$UI_AUTO_ADMIN_EMAIL" -DadminPassword="$UI_AUTO_ADMIN_PASSWORD" \
     -jar test-data-generator/target/test-data-generator.jar \
  --env=pre-prod --brands=1 --users-per-brand=2 --country-trunks=GB:1 \
  --global-trunks=1 --statuses=2 --lead-queues=1 --customers=4 --leads=4 \
  --customer-distribution=even --lead-distribution=even
```
Expected: exits 0; `manifest.json` lists 1 brand, 2 agents (with logins+passwords+external ids), 2 trunks, 1 LQ, customers/leads split 2/2 across agents. Manually verify in the CRM front-end that the brand, agents, trunks, LQ, and the assigned customers/leads exist.

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "feat(generator): picocli Main — plan -> orchestrator -> manifest"
```

---

## Phase 3 — CI/CD

### Task 12: `PIPELINE_MODE` + `generate:test-data` job

**Files:**
- Modify: `.gitlab-ci.yml`

**Interfaces:**
- Produces: a `test_data_generator` pipeline mode that runs ONE job building + running the generator jar and publishing `manifest.json`; the existing autotest jobs stay off in that mode.

- [ ] **Step 0: Realign the existing CI to the reactor layout (closes the Task-2 CI breakage)**

Task 2 moved every `testng*.xml` into `autotests/` and Maven now writes results to `autotests/target/`, so the existing repo-root paths in `.gitlab-ci.yml` no longer resolve (confirmed gap from the Task-2 review). Fix them:

In the `validate` job — prefix the suite globs with `autotests/`:
- `ls -1 testng*.xml` → `ls -1 autotests/testng*.xml`
- `if [ -f "testng-$s.xml" ]` → `if [ -f "autotests/testng-$s.xml" ]`

In the `.ui_test` THREADS computation — point the grep at the moved file (leave the `mvn -DsuiteXmlFile="$SUITE_FILE"` value unchanged: surefire runs inside the `autotests` module and resolves the suite path relative to that module's basedir):
- `THREADS=$(grep -c '<test ' "$SUITE_FILE")` → `THREADS=$(grep -c '<test ' "autotests/$SUITE_FILE")`

In every job's `artifacts:` paths and Allure result checks — prefix `target/` with `autotests/`:
- `.ui_test` artifacts: `target/allure-results` → `autotests/target/allure-results`; `target/surefire-reports` → `autotests/target/surefire-reports`; junit glob `target/surefire-reports/junitreports/*.xml` → `autotests/target/surefire-reports/junitreports/*.xml`
- `test:scheduled` after_script and `allure-upload`: every `target/allure-results` → `autotests/target/allure-results`
- `notify:slack`: if `ci/notify_slack.sh` hard-codes `target/...`, grep it and update to `autotests/target/...`

Verify: `grep -nE 'testng|target/' .gitlab-ci.yml` shows no repo-root testng/target path remaining for the autotest jobs (the generator job's `test-data-generator/target/...` paths are correct and stay).

- [ ] **Step 1: Add `PIPELINE_MODE` + generator variables to the `variables:` block**

```yaml
  PIPELINE_MODE:
    value: "autotests"
    options: ["autotests", "test_data_generator"]
    description: "autotests = run the test suites (existing jobs). test_data_generator = run ONLY the data generator job (fills the env with brands/users/trunks/statuses/LQ/customers/leads)."

  # --- test_data_generator inputs (ignored unless PIPELINE_MODE=test_data_generator) ---
  GEN_BRANDS:            { value: "1",        description: "How many brands to create." }
  GEN_USERS_PER_BRAND:   { value: "3",        description: "Brand agents per brand (created via the integration import; own external_id)." }
  GEN_COUNTRY_TRUNKS:    { value: "GB:1",     description: "Country-specific trunks per brand, e.g. GB:2,DE:1 (ISO alpha-2:count)." }
  GEN_GLOBAL_TRUNKS:     { value: "1",        description: "Global trunks (isGlobal=true) per brand." }
  GEN_STATUSES:          { value: "4",        description: "Global statuses to create (once)." }
  GEN_LEAD_QUEUES:       { value: "1",        description: "Lead queues per brand." }
  GEN_LQ_TRUNK_DISTRIBUTION: { value: "even", options: ["even", "remainder"], description: "How trunks are spread across the brand's lead queues." }
  GEN_CUSTOMERS:         { value: "10",       description: "Customers per brand, distributed across the brand's agents." }
  GEN_CUSTOMER_DISTRIBUTION: { value: "even", options: ["even", "remainder"], description: "How customers are split across agents." }
  GEN_LEADS:             { value: "20",       description: "Leads per brand, distributed across the brand's agents." }
  GEN_LEAD_DISTRIBUTION: { value: "even",     options: ["even", "remainder"], description: "How leads are split across agents." }
  GEN_RUN_LABEL:         { value: "",         description: "Optional label recorded in the manifest." }
  GEN_DRY_RUN:           { value: "false",    options: ["true", "false"], description: "Validate the plan and print intended counts without creating anything." }
```

- [ ] **Step 2: Gate the autotest jobs on `PIPELINE_MODE`**

Add to the **`workflow:`** rules (so the whole pipeline still triggers) — no change needed there. Instead, add `&& $PIPELINE_MODE != "test_data_generator"` to the **web** rule of each autotest job (`test:full`, `test:users`, `test:brands`, `test:statuses`) so they don't run in generator mode. Example for `test:full`:

```yaml
test:full:
  extends: .ui_test
  variables:
    SUITE_FILE: "testng.xml"
  rules:
    - if: '$CI_PIPELINE_SOURCE == "web" && $PIPELINE_MODE == "test_data_generator"'
      when: never
    - if: '$CI_PIPELINE_SOURCE == "web" && $SUITES =~ /^\s*(all|full)?\s*$/i'
    - if: '$CI_PIPELINE_SOURCE == "web"'
      when: never
    - if: '$CI_PIPELINE_SOURCE == "schedule"'
      when: never
    - when: on_success
```
Add the same first `when: never` rule to `test:users`, `test:brands`, `test:statuses`, `allure-upload`, `notify:slack`.

- [ ] **Step 3: Add the generator job**

```yaml
# ---------------------------------------------------------------------------
#  generate:test-data — pumps test data into $ENV via the test-data-generator
#  shaded jar. Runs ONLY when PIPELINE_MODE=test_data_generator. Builds the jar
#  on the runner (nothing to download locally) and publishes manifest.json.
# ---------------------------------------------------------------------------
generate:test-data:
  stage: test
  image: maven:3.9-eclipse-temurin-17
  needs: []
  rules:
    - if: '$CI_PIPELINE_SOURCE == "web" && $PIPELINE_MODE == "test_data_generator"'
    - when: never
  script:
    - |
      case "$ENV" in
        pre-prod) API="${API_BASE_URL:-https://api.example.com}";;
        stage)    API="${API_BASE_URL:-https://api.stage.example.com}";;
        release)  API="${API_BASE_URL:-https://api.release.example.io}";;
        demo)      API="${API_BASE_URL:-https://crm.demo.example.io}";;
        *) if [ -n "$API_BASE_URL" ]; then API="$API_BASE_URL"; else echo "✗ unknown ENV"; exit 1; fi;;
      esac
    - mvn $MAVEN_CLI_OPTS -pl test-data-generator -am clean package
    - >
      java -DapiBaseUrl="$API"
      -DadminEmail="$UI_AUTO_ADMIN_EMAIL" -DadminPassword="$UI_AUTO_ADMIN_PASSWORD"
      -jar test-data-generator/target/test-data-generator.jar
      --env="$ENV"
      --brands="$GEN_BRANDS"
      --users-per-brand="$GEN_USERS_PER_BRAND"
      --country-trunks="$GEN_COUNTRY_TRUNKS"
      --global-trunks="$GEN_GLOBAL_TRUNKS"
      --statuses="$GEN_STATUSES"
      --lead-queues="$GEN_LEAD_QUEUES"
      --lq-trunk-distribution="$GEN_LQ_TRUNK_DISTRIBUTION"
      --customers="$GEN_CUSTOMERS"
      --customer-distribution="$GEN_CUSTOMER_DISTRIBUTION"
      --leads="$GEN_LEADS"
      --lead-distribution="$GEN_LEAD_DISTRIBUTION"
      --run-label="$GEN_RUN_LABEL"
      --dry-run="$GEN_DRY_RUN"
      --manifest=manifest.json
  artifacts:
    when: always
    expire_in: 30 days
    paths:
      - manifest.json
```

- [ ] **Step 4: Lint the YAML**

Run: `cd repo/automation_test && python3 -c "import yaml,sys; yaml.safe_load(open('.gitlab-ci.yml'))" && echo OK`
Expected: `OK` (well-formed YAML). If GitLab CLI is available: `glab ci lint`.

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "ci: PIPELINE_MODE + generate:test-data job (data generator)"
```

- [ ] **Step 6: (Manual, on GitLab — only when you choose to)** Push the branch, open *Run pipeline*, pick `PIPELINE_MODE=test_data_generator`, `GEN_DRY_RUN=true` first, confirm the job validates the plan; then a small real run and check the `manifest.json` artifact. **Do not push without an explicit go-ahead.**

---

## Self-Review

**Spec coverage** (design §):
- §3 module split → Tasks 1–3. ✓
- §4.2 Customer/Lead gap → Tasks 5–6 (+ change-password Task 4). ✓
- §5.2 DistributionStrategy → Task 7. ✓
- §5.1 GenerationPlan → Task 8. ✓
- §5.4 GenerationManifest → Task 9. ✓
- §5.3 Orchestrator → Task 10. ✓
- §5.5 packaging/Main → Tasks 3 + 11. ✓
- §6 country→id + phone strategy → Task 10 (`createForCountry`, `phoneFor`). ✓
- §8 two-mode CI + variables + manifest artifact → Task 12. ✓
- §9 tests consume the module → Task 2 (dependency + pass-through run). ✓
- Requirement #1 ("all tests/preconditions via the module") → Task 2. ✓
- Requirements #2–#8 (the 8 inputs) → Plan fields + Orchestrator + Task 12 variables. ✓

**Placeholder scan:** the only deferred items are explicit **verify-first** steps against the live FE/BE (customer/lead DTO shape, success codes, exact factory signatures) — these are real verification actions, not vague placeholders, and each names the source file to check.

**Type consistency:** `DistributionStrategy.split(int,int)`, `GenerationPlan.parseCountryTrunks(String)`, `GenerationManifest.addBrand(long,String)`/`AgentEntry(long,long,String,String)`, `CustomerFactory.createForAgent(long,long,String)`, `LeadFactory.importForAgent(String,long,String,String)`, `UsersApiClient.changePassword(String,long,String)` — referenced consistently across Tasks 7–11.

**Open verification carried into implementation:** (a) `TestBrandUser` getter names (`getSourceUserId`/`getDialerUserId`/`getEmail`); (b) `LeadQueueFactory.createForBrand(...)` overload with `(userIds, trunkIds)`; (c) `SipTrunkFactory.createForCountry/createGlobal` boolean param meaning (`enabled`); (d) trunk id is numeric-as-String (`parseTrunkId`); (e) `POST /customers` success code and `contacts.email` nesting; (f) `import-leads` auth header name. All localised to the task that uses them.
