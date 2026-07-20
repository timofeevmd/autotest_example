package io.example.qa;

/**
 * Base for the Feature: Users test classes. Users tests need no data factory beyond the
 * {@link #sessionFactory} already owned by {@link BaseFeatureUiTest} — they seed their agents/users
 * through it directly — so this class only narrows the name for the suite. All session isolation,
 * retain-on-bug and reproduction-data behaviour is inherited from {@link BaseFeatureUiTest}.
 */
public abstract class BaseUsersUiTest extends BaseFeatureUiTest {
}
