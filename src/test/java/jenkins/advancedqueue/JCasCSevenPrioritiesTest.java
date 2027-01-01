package jenkins.advancedqueue;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import hudson.model.FreeStyleProject;
import io.jenkins.plugins.casc.ConfigurationAsCode;
import io.jenkins.plugins.casc.misc.junit.jupiter.AbstractRoundTripTest;
import java.util.List;
import jenkins.advancedqueue.priority.strategy.PriorityJobProperty;
import jenkins.advancedqueue.priority.strategy.UserIdCauseStrategy;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;

public class JCasCSevenPrioritiesTest extends AbstractRoundTripTest {

    @Override
    protected void assertConfiguredAsExpected(JenkinsRule j, String configContent) {
        assertThat(PrioritySorterConfiguration.get().getStrategy().getNumberOfPriorities(), is(7));
        assertThat(PrioritySorterConfiguration.get().getStrategy().getDefaultPriority(), is(5));

        List<JobGroup> jobGroups = PriorityConfiguration.get().getJobGroups();
        assertThat(jobGroups.size(), is(1));
        assertThat(jobGroups.get(0).getPriority(), is(-1));
        assertThat(getUserPriority(jobGroups.get(0), 1), is(4));
    }

    @Test
    void prioritiesAreKeptWhenReloadChangesNumberOfPriorities(JenkinsRule j) throws Exception {
        FreeStyleProject job = j.createFreeStyleProject();
        job.addProperty(new PriorityJobProperty(true, 2));

        configure("seven-priorities-jcasc.yaml");
        configure("five-priorities-jcasc.yaml");

        assertThat(PrioritySorterConfiguration.get().getStrategy().getNumberOfPriorities(), is(5));
        List<JobGroup> jobGroups = PriorityConfiguration.get().getJobGroups();
        assertThat(jobGroups.stream().map(JobGroup::getPriority).toList(), contains(5, 4, 3, 2, -1));
        assertThat(getUserPriority(jobGroups.get(0), 0), is(5));
        assertThat(job.getProperty(PriorityJobProperty.class).getPriority(), is(2));
    }

    private void configure(String resource) throws Exception {
        ConfigurationAsCode.get().configure(getClass().getResource(resource).toExternalForm());
    }

    private static int getUserPriority(JobGroup jobGroup, int index) {
        return assertInstanceOf(
                        UserIdCauseStrategy.class,
                        jobGroup.getPriorityStrategies().get(index).getPriorityStrategy())
                .getPriority();
    }

    @Override
    protected String stringInLogExpected() {
        return ".description = Group 1 - user priority four of seven";
    }

    @Override
    protected String configResource() {
        return "seven-priorities-jcasc.yaml";
    }
}
