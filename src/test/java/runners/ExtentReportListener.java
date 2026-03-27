package runners;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import utils.LogUtils;

/**
 * ExtentReportListener — TestNG suite-level listener for ExtentReports lifecycle.
 *
 * Registered in parallel-suite.xml via <listeners> block.
 *
 * Responsibilities:
 *  • onStart  → initialise ExtentReports once for the entire suite.
 *  • onFinish → flush (write) the HTML report after all tests complete.
 *
 * This guarantees the report is initialised before any @BeforeClass runs
 * and flushed after all @AfterClass methods complete, even in parallel mode.
 *
 * Registration in parallel-suite.xml:
 *   <listeners>
 *     <listener class-name="runners.ExtentReportListener"/>
 *   </listeners>
 */
public class ExtentReportListener implements ISuiteListener {

    private static final Logger log = LogManager.getLogger(ExtentReportListener.class);

    /**
     * Fires once when the TestNG suite starts — before any test class is loaded.
     * Initialises the shared ExtentReports instance.
     */
    @Override
    public void onStart(ISuite suite) {
        log.info("Suite started: '{}' — initialising ExtentReports", suite.getName());
        LogUtils.initExtentReports();
    }

    /**
     * Fires once when all tests in the suite have finished.
     * Flushes the HTML report to disk.
     */
    @Override
    public void onFinish(ISuite suite) {
        log.info("Suite finished: '{}' — flushing ExtentReports", suite.getName());
        LogUtils.flushExtentReports();
    }
}
