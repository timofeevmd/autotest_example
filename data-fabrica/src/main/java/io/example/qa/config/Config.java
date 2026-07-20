package io.example.qa.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Resolution order for every key: -D system property → config.properties (classpath) → built-in default.
 * Keeps secrets/URLs out of code and lets CI override via -Dkey=value.
 * <p>
 * Credentials additionally resolve from an environment variable FIRST (e.g. {@code UI_AUTO_ADMIN_PASSWORD}),
 * so CI secrets never need to live in the repo. The built-in defaults are demo-stand accounts only —
 * never put a real/production secret in a default here.
 */
public final class Config {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = Config.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (in != null) {
                PROPS.load(in);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load config.properties", e);
        }
    }

    private Config() {
    }

    public static String get(String key, String defaultValue) {
        return System.getProperty(key, PROPS.getProperty(key, defaultValue));
    }

    /**
     * Like {@link #get} but consults an environment variable FIRST (for CI secrets):
     * -D system property → {@code $envKey} → config.properties → built-in default.
     */
    public static String getSecret(String envKey, String key, String defaultValue) {
        String sys = System.getProperty(key);
        if (sys != null) {
            return sys;
        }
        String env = System.getenv(envKey);
        if (env != null && !env.isBlank()) {
            return env;
        }
        return PROPS.getProperty(key, defaultValue);
    }

    public static String baseUrl() {
        return get("baseUrl", "https://app.example.com");
    }

    public static String apiBaseUrl() {
        return get("apiBaseUrl", "https://api.example.com");
    }

    /**
     * Whether the api {@code /integration/*} endpoints expect camelCase JSON for THIS env.
     * <p>The integration contract was renamed snake_case → camelCase on the {@code develop} build
     * and is rolling out per env. Verified via each stand's live swagger on 2026-07-03:
     * <b>STAGE = camelCase, RELEASE = camelCase, PRE-PROD = snake_case</b> (prod still snake_case).
     * Resolution: {@code -DintegrationCamelCase} system property wins; otherwise inferred from the
     * API host ({@code .stage.} or {@code .release.} ⇒ camelCase). Add the next host here (or pass
     * {@code -DintegrationCamelCase=true}) as the camelCase contract reaches pre-prod / prod.
     * Consumed by {@code IntegrationJson}.
     */
    public static boolean integrationCamelCase() {
        String override = System.getProperty("integrationCamelCase");
        if (override != null && !override.isBlank()) {
            return Boolean.parseBoolean(override);
        }
        String host = apiBaseUrl();
        return host.contains(".stage.") || host.contains(".release.");
    }

    public static String browser() {
        return get("browser", "chrome");
    }

    public static boolean headless() {
        return Boolean.parseBoolean(get("headless", "true"));
    }

    public static long timeoutMs() {
        return Long.parseLong(get("timeout", "15000"));
    }

    public static String browserSize() {
        return get("browserSize", "1600x900");
    }

    /**
     * How many times a failed test is retried before it is reported failed (default 1 — retry once).
     * Set {@code -DretryCount=0} to disable retries entirely (e.g. when chasing a real flake down).
     */
    public static int retryCount() {
        return Integer.parseInt(get("retryCount", "1"));
    }

    /**
     * Explicit parallel thread-count override from CI ({@code -DthreadCount=N}); {@code null} when not
     * set, in which case the suite default is capped to (CPU cores − 1) by {@code ParallelismConfigurator}.
     */
    public static Integer threadCountOverride() {
        String v = System.getProperty("threadCount");
        return (v == null || v.isBlank()) ? null : Integer.valueOf(v.trim());
    }

    /** Admin account used to provision test users via the API (POST /users). Resolved from CI secret first. */
    public static String adminEmail() {
        return getSecret("UI_AUTO_ADMIN_EMAIL", "adminEmail", "admin@example.com");
    }

    public static String adminPassword() {
        return getSecret("UI_AUTO_ADMIN_PASSWORD", "adminPassword", "AdminPass123");
    }

    /** Agent demo account (used for negative permission checks). Resolved from CI secret first. */
    public static String agentEmail() {
        return getSecret("UI_AUTO_AGENT_EMAIL", "agentEmail", "agent@example.com");
    }

    public static String agentPassword() {
        return getSecret("UI_AUTO_AGENT_PASSWORD", "agentPassword", "AgentPass123");
    }
}
