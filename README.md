# CRM Dialer — UI/API Autotests (Java)

E2E test framework for **app** (UI) and **api** (API) on the target stack:

> **Maven · Java 17 · Selenide · RestAssured · TestNG · Allure · Lombok · datafaker · Git · GitLab CI · Docker**

## Architecture

Page Object is the **mandatory core**. All UI access goes through Page Objects — tests never touch the DOM.

```
src/main/java/io/example/qa/
├─ core/        BasePage<T>            # thin typed base for every Page Object (fluent self())
├─ pages/       LoginPage, HomePage    # Page Objects — own the XPath locators + business actions
├─ api/         AuthApiClient          # RestAssured client (foundation for API tests / fast-auth)
│  └─ dto/      LoginRequest/Response  # Lombok DTOs mapped to swagger schemas
├─ config/      Config                 # -D → config.properties → default resolution
└─ util/        Fake                   # deterministic per-thread datafaker (fabrica layer)

src/test/java/io/example/qa/
├─ BaseUiTest                          # Selenide + Allure setup, fresh browser per test method
├─ data/        Role, CredentialsProvider   # the varying parameter (data-driven)
└─ ui/login/    LoginTest              # the implemented test
```

### Locator policy

XPath-first (project standard). Anchor priority: stable attribute (`@name`/`@id`) → text via
`normalize-space()` → `contains()` → class via `contains(concat(' ',normalize-space(@class),' '),' C ')`.
Never absolute paths, magic numeric indices, bare `text()=`, or generated `css-xxxx` classes.

## The implemented test

`LoginTest#userWithValidCredentialsCanLogIn` — **one data-driven test** whose varying parameter is the
role/credential pair. It runs once per row:

| role | email | password |
|------|-------|----------|
| ADMIN | admin@example.com | AdminPass123 |
| MANAGER | manager@example.com | ManagerPass123 |
| AGENT | agent@example.com | AgentPass123 |

Oracle (role-agnostic): after login the browser has left `/login` and the login form is gone.

## Run

```bash
# all defaults (stage, headless Chrome)
mvn test

# visible browser, locally
mvn test -Dheadless=false

# target another env / browser
mvn test -DbaseUrl=https://app.release.example.com -Dbrowser=chrome

# Allure report
mvn io.qameta.allure:allure-maven:report   # output: target/site/allure-maven-plugin
```

Prereqs: JDK 17, Maven 3.9+, a local Chrome (Selenium Manager auto-resolves the driver), network access to the target env.

## Docker

```bash
docker build -t crm-ui-tests .
docker run --rm -e BASE_URL=https://app.stage.example.com crm-ui-tests
```

## Next steps (foundation already in place)

- API tests on `AuthApiClient` + the DTO layer.
- `fabrica` data factories combining `Fake` + RestAssured clients (e.g. `POST /customers`) for UI/E2E preconditions.
- A reusable `GridTable` component object parsing MUI tables by header text / `data-column`.
