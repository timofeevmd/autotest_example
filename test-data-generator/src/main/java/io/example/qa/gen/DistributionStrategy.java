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
