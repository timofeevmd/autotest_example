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
    int usersPerBrand;           // AGENTS per brand
    int managersPerBrand;        // MANAGERS per brand (imported with is_manager=true)
    Map<String, Integer> countryTrunks; // ISO alpha-2 → count, per brand
    int globalTrunks;
    int statuses;
    int leadQueues;
    int customers;
    int leads;
    DistributionStrategy lqTrunkDistribution;
    DistributionStrategy agentDistribution;     // how agents are spread across the brand's managers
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
        nonNeg("managersPerBrand", managersPerBrand);
        nonNeg("globalTrunks", globalTrunks);
        nonNeg("statuses", statuses);
        nonNeg("leadQueues", leadQueues);
        nonNeg("customers", customers);
        nonNeg("leads", leads);
        if (env == null || env.isBlank()) {
            throw new IllegalArgumentException("env is required");
        }
        if ((customers > 0 || leads > 0) && usersPerBrand + managersPerBrand < 1) {
            throw new IllegalArgumentException(
                "customers/leads need at least 1 agent or manager per brand (assigned by external_id)");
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
