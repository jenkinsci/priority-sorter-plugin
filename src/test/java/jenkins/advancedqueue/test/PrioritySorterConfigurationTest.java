package jenkins.advancedqueue.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import hudson.model.FreeStyleProject;
import hudson.util.ListBoxModel;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import jenkins.advancedqueue.JobGroup;
import jenkins.advancedqueue.Messages;
import jenkins.advancedqueue.PriorityConfiguration;
import jenkins.advancedqueue.PrioritySorterConfiguration;
import jenkins.advancedqueue.jobinclusion.strategy.AllJobsJobInclusionStrategy;
import jenkins.advancedqueue.priority.strategy.PriorityJobProperty;
import jenkins.advancedqueue.priority.strategy.UserIdCauseStrategy;
import jenkins.advancedqueue.sorter.SorterStrategy;
import jenkins.advancedqueue.sorter.SorterStrategyDescriptor;
import jenkins.advancedqueue.sorter.strategy.AbsoluteStrategy;
import org.htmlunit.FailingHttpStatusCodeException;
import org.htmlunit.html.HtmlForm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;
import org.mockito.MockedStatic;

@WithJenkins
class PrioritySorterConfigurationTest {

    private JenkinsRule j;

    private PrioritySorterConfiguration prioritySorterConfiguration;
    private SorterStrategyDescriptor sorterStrategyDescriptor1, sorterStrategyDescriptor2;

    @BeforeEach
    void beforeEach(JenkinsRule j) {
        this.j = j;
        prioritySorterConfiguration = new PrioritySorterConfiguration();
        sorterStrategyDescriptor1 = mock(SorterStrategyDescriptor.class);
        sorterStrategyDescriptor2 = mock(SorterStrategyDescriptor.class);
    }

    @Test
    void testDoFillStrategyItems() {
        when(sorterStrategyDescriptor1.getDisplayName()).thenReturn("DisplayName1");
        when(sorterStrategyDescriptor1.getKey()).thenReturn("Key1");
        when(sorterStrategyDescriptor2.getDisplayName()).thenReturn("DisplayName2");
        when(sorterStrategyDescriptor2.getKey()).thenReturn("Key2");

        List<SorterStrategyDescriptor> mockStrategies =
                Arrays.asList(sorterStrategyDescriptor1, sorterStrategyDescriptor2);

        try (MockedStatic<SorterStrategy> mocked = mockStatic(SorterStrategy.class)) {
            mocked.when(SorterStrategy::getAllSorterStrategies).thenReturn(mockStrategies);

            ListBoxModel result = prioritySorterConfiguration.doFillStrategyItems();

            assertEquals(2, result.size());
            assertEquals("DisplayName1", result.get(0).name);
            assertEquals("Key1", result.get(0).value);
            assertEquals("DisplayName2", result.get(1).name);
            assertEquals("Key2", result.get(1).value);
        }
    }

    @Test
    void testPrioritiesAreScaledUpWithNumberOfPriorities() throws Exception {
        assertPrioritiesAfterSubmit(5, 10, new int[] {-1, 1, 2, 3, 4, 5}, new int[] {-1, 1, 3, 5, 8, 10});
    }

    @Test
    void testPrioritiesAreScaledDownWithNumberOfPriorities() throws Exception {
        assertPrioritiesAfterSubmit(5, 3, new int[] {-1, 1, 2, 3, 4, 5}, new int[] {-1, 1, 1, 2, 3, 3});
    }

    @Test
    void testPrioritiesAreKeptWithSameNumberOfPriorities() throws Exception {
        assertPrioritiesAfterSubmit(14, 14, new int[] {-1, 1, 8, 14}, new int[] {-1, 1, 8, 14});
    }

    @Test
    void testInvalidNumberOfPrioritiesIsRejected() throws Exception {
        PrioritySorterConfiguration.get().setStrategy(new AbsoluteStrategy(5, 3));

        HtmlForm form = j.createWebClient().goTo("configure").getFormByName("config");
        form.getInputByName("_.numberOfPriorities").setValue("0");

        FailingHttpStatusCodeException e = assertThrows(FailingHttpStatusCodeException.class, () -> j.submit(form));
        assertThat(
                e.getResponse().getContentAsString(),
                containsString(Messages.PrioritySorterConfiguration_enterValueRequestMessage()));
        PrioritySorterConfiguration.get().load();
        assertEquals(5, PrioritySorterConfiguration.get().getStrategy().getNumberOfPriorities());
    }

    private void assertPrioritiesAfterSubmit(int oldNumber, int newNumber, int[] priorities, int[] expected)
            throws Exception {
        PrioritySorterConfiguration.get().setStrategy(new AbsoluteStrategy(oldNumber, 1));
        PriorityConfiguration.get()
                .setJobGroups(IntStream.of(priorities)
                        .mapToObj(PrioritySorterConfigurationTest::createJobGroup)
                        .toList());
        FreeStyleProject[] jobs = new FreeStyleProject[priorities.length];
        for (int i = 0; i < jobs.length; i++) {
            jobs[i] = j.createFreeStyleProject();
            jobs[i].addProperty(new PriorityJobProperty(true, priorities[i]));
        }

        HtmlForm form = j.createWebClient().goTo("configure").getFormByName("config");
        form.getInputByName("_.numberOfPriorities").setValue(String.valueOf(newNumber));
        j.submit(form);

        PrioritySorterConfiguration.get().load();
        PriorityConfiguration.get().load();
        assertEquals(newNumber, PrioritySorterConfiguration.get().getStrategy().getNumberOfPriorities());
        List<JobGroup> jobGroups = PriorityConfiguration.get().getJobGroups();
        assertEquals(expected.length, jobGroups.size());
        for (int i = 0; i < expected.length; i++) {
            JobGroup jobGroup = jobGroups.get(i);
            UserIdCauseStrategy strategy = (UserIdCauseStrategy)
                    jobGroup.getPriorityStrategies().get(0).getPriorityStrategy();
            assertEquals(expected[i], jobGroup.getPriority());
            assertEquals(expected[i], strategy.getPriority());
            assertEquals(
                    expected[i], jobs[i].getProperty(PriorityJobProperty.class).getPriority());
        }
    }

    private static JobGroup createJobGroup(int priority) {
        JobGroup jobGroup = new JobGroup();
        jobGroup.setPriority(priority);
        jobGroup.setJobGroupStrategy(new AllJobsJobInclusionStrategy());
        jobGroup.setPriorityStrategies(List.of(new UserIdCauseStrategy(priority)));
        return jobGroup;
    }
}
