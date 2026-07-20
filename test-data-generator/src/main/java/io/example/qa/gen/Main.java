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
    @Option(names = "--users-per-brand", defaultValue = "0", description = "Agents per brand") int usersPerBrand;
    @Option(names = "--managers-per-brand", defaultValue = "0", description = "Managers per brand (is_manager=true)") int managersPerBrand;
    @Option(names = "--country-trunks", defaultValue = "", description = "e.g. GB:2,DE:1") String countryTrunks;
    @Option(names = "--global-trunks", defaultValue = "0") int globalTrunks;
    @Option(names = "--statuses", defaultValue = "0") int statuses;
    @Option(names = "--lead-queues", defaultValue = "0") int leadQueues;
    @Option(names = "--customers", defaultValue = "0") int customers;
    @Option(names = "--leads", defaultValue = "0") int leads;
    @Option(names = "--lq-trunk-distribution", defaultValue = "even") String lqDist;
    @Option(names = "--agent-distribution", defaultValue = "even", description = "How agents spread across managers") String agentDist;
    @Option(names = "--customer-distribution", defaultValue = "even") String custDist;
    @Option(names = "--lead-distribution", defaultValue = "even") String leadDist;
    @Option(names = "--run-label", defaultValue = "") String runLabel;
    @Option(names = "--manifest", defaultValue = "manifest.json") String manifestPath;
    @Option(names = "--report", defaultValue = "test-data-report.md") String reportPath;
    @Option(names = "--dry-run", defaultValue = "false") boolean dryRun;

    @Override
    public Integer call() throws Exception {
        GenerationPlan plan = GenerationPlan.builder()
                .env(env).brands(brands).usersPerBrand(usersPerBrand).managersPerBrand(managersPerBrand)
                .countryTrunks(GenerationPlan.parseCountryTrunks(countryTrunks))
                .globalTrunks(globalTrunks).statuses(statuses).leadQueues(leadQueues)
                .customers(customers).leads(leads)
                .lqTrunkDistribution(DistributionStrategy.from(lqDist))
                .agentDistribution(DistributionStrategy.from(agentDist))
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
        java.nio.file.Files.writeString(java.nio.file.Path.of(reportPath), manifest.toMarkdown());
        System.out.println(manifest.toPrettyText());
        System.out.println("Manifest written to " + manifestPath);
        System.out.println("Report (markdown) written to " + reportPath);
        return 0;
    }

    public static void main(String[] args) {
        System.exit(new CommandLine(new Main()).execute(args));
    }
}
