package jenkins.advancedqueue.jobinclusion.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import hudson.model.Job;
import hudson.util.FormValidation;
import hudson.util.XStream2;
import java.util.List;
import jenkins.advancedqueue.DecisionLogger;
import jenkins.advancedqueue.JobGroup;
import jenkins.advancedqueue.PriorityConfiguration;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class RegexJobInclusionStrategyTest {

    private static JenkinsRule j;
    private final DecisionLogger logger = mock(DecisionLogger.class);

    @BeforeAll
    static void beforeAll(JenkinsRule rule) {
        j = rule;
    }

    @Test
    void matchesCompleteJobNames() {
        RegexJobInclusionStrategy strategy = new RegexJobInclusionStrategy(".*-release");
        assertTrue(strategy.contains(logger, job("build-release")));
        assertTrue(strategy.contains(logger, job("team/build-release")));
        assertFalse(strategy.contains(logger, job("build-release-test")));
    }

    @Test
    void canDistinguishJobsWithTheSameNameInDifferentFolders() {
        RegexJobInclusionStrategy strategy = new RegexJobInclusionStrategy("team/.*");
        assertTrue(strategy.contains(logger, job("team/build")));
        assertFalse(strategy.contains(logger, job("other/team/build")));
        assertFalse(strategy.contains(logger, job("other/build")));
    }

    @Test
    void validatesRegularExpressions() {
        var descriptor = new RegexJobInclusionStrategy.RegexJobInclusionStrategyDescriptor();
        assertEquals(FormValidation.Kind.OK, descriptor.doCheckJobPattern(".*-release").kind);
        assertEquals(FormValidation.Kind.ERROR, descriptor.doCheckJobPattern("[").kind);
        assertEquals(FormValidation.Kind.ERROR, descriptor.doCheckJobPattern("").kind);
        assertThrows(IllegalArgumentException.class, () -> new RegexJobInclusionStrategy("["));
        assertThrows(IllegalArgumentException.class, () -> new RegexJobInclusionStrategy(""));
    }

    @Test
    void restoresCompiledPatternAfterDeserialization() {
        XStream2 xstream = new XStream2();
        RegexJobInclusionStrategy original = new RegexJobInclusionStrategy("team/.*");
        RegexJobInclusionStrategy restored = (RegexJobInclusionStrategy) xstream.fromXML(xstream.toXML(original));
        assertEquals(original.getJobPattern(), restored.getJobPattern());
        assertTrue(restored.contains(logger, job("team/build")));
        assertFalse(restored.contains(logger, job("other/build")));
    }

    @Test
    void isAvailableInJobGroupConfiguration() throws Exception {
        RegexJobInclusionStrategy strategy = new RegexJobInclusionStrategy(".*-release");
        assertInstanceOf(RegexJobInclusionStrategy.RegexJobInclusionStrategyDescriptor.class, strategy.getDescriptor());

        JobGroup group = new JobGroup();
        group.setDescription("Release jobs");
        group.setJobGroupStrategy(strategy);
        PriorityConfiguration.get().setJobGroups(List.of(group));

        HtmlPage page = j.createWebClient().goTo("advanced-build-queue/");
        assertTrue(page.asNormalizedText().contains("Jobs matching a regular expression"));
        assertTrue(strategy.contains(logger, j.createFreeStyleProject("example-release")));
    }

    private Job<?, ?> job(String fullName) {
        Job<?, ?> job = mock(Job.class);
        when(job.getFullName()).thenReturn(fullName);
        return job;
    }
}
