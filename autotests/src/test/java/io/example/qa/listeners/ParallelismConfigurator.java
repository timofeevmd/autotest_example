package io.example.qa.listeners;

import io.example.qa.config.Config;
import org.testng.IAlterSuiteListener;
import org.testng.xml.XmlSuite;

import java.util.List;
import java.util.logging.Logger;

/**
 * Decides the real parallel thread-count at run time instead of trusting the static number in the
 * suite XML. Each parallel UI thread is a full headless Chrome plus an admin login + API seed, so a
 * suite XML asking for 10 threads will time-out and go red on a typical 2–4 core CI runner.
 * <p>
 * Policy:
 * <ul>
 *   <li>{@code -DthreadCount=N} given → honour it verbatim (CI knows its agent — may go higher);</li>
 *   <li>otherwise → cap the suite-XML value at {@code max(1, availableProcessors − 1)} so a small
 *       runner stays stable while a powerful agent still scales up to the XML ceiling.</li>
 * </ul>
 */
public class ParallelismConfigurator implements IAlterSuiteListener {

    private static final Logger LOG = Logger.getLogger(ParallelismConfigurator.class.getName());

    @Override
    public void alter(List<XmlSuite> suites) {
        Integer override = Config.threadCountOverride();
        int safeDefault = Math.max(1, Runtime.getRuntime().availableProcessors() - 1);
        for (XmlSuite suite : suites) {
            if (suite.getParallel() == XmlSuite.ParallelMode.NONE) {
                continue;
            }
            int xmlValue = suite.getThreadCount();
            int chosen = override != null ? override : Math.min(xmlValue, safeDefault);
            suite.setThreadCount(chosen);
            LOG.info("[parallelism] suite '" + suite.getName() + "': xml=" + xmlValue
                    + (override != null ? ", override=" + override : ", cores-1=" + safeDefault)
                    + " -> thread-count=" + chosen);
        }
    }
}
