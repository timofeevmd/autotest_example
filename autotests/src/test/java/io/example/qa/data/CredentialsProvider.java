package io.example.qa.data;

import org.testng.annotations.DataProvider;

/**
 * Supplies the varying parameter for the data-driven login test: one row per role.
 * Demo credentials are the seeded accounts exposed by app's LoginPage.
 */
public class CredentialsProvider {

    @DataProvider(name = "roleCredentials")
    public static Object[][] roleCredentials() {
        return new Object[][]{
                {Role.ADMIN, "admin@example.com", "AdminPass123"},
                {Role.MANAGER, "manager@example.com", "ManagerPass123"},
                {Role.AGENT, "agent@example.com", "AgentPass123"},
        };
    }
}
