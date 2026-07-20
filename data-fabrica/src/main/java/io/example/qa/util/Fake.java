package io.example.qa.util;

import net.datafaker.Faker;

import java.util.Locale;
import java.util.Random;

/**
 * Deterministic, thread-safe Faker access for the fabrica (test-data factory) layer.
 * <p>
 * The per-thread seed is derived from the thread id so parallel runs stay reproducible
 * (no {@code Math.random()} seeding). Used by data factories to feed RestAssured clients.
 */
public final class Fake {

    private static final ThreadLocal<Faker> TL =
            ThreadLocal.withInitial(() -> new Faker(Locale.ENGLISH, new Random(Thread.currentThread().getId())));

    private Fake() {
    }

    public static Faker get() {
        return TL.get();
    }
}
