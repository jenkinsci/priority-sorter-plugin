package jenkins.advancedqueue;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import hudson.model.Queue;
import java.util.Calendar;
import java.util.List;
import jenkins.advancedqueue.jobinclusion.strategy.ViewBasedJobInclusionStrategy;
import jenkins.advancedqueue.sorter.strategy.AbsoluteStrategy;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class NullPriorityStrategyTest {

    @Test
    void savingConfigurationToleratesMissingStrategy(JenkinsRule j) {
        PriorityConfiguration.get().getJobGroups().add(groupWithMissingStrategy());

        assertDoesNotThrow(() -> PrioritySorterConfiguration.get().setStrategy(new AbsoluteStrategy(5, 3)));
    }

    @Test
    void queuePriorityFallsBackToJobGroupPriority(JenkinsRule j) throws Exception {
        JobGroup group = groupWithMissingStrategy();
        group.setPriority(4);
        group.setUsePriorityStrategies(true);
        group.setJobGroupStrategy(new ViewBasedJobInclusionStrategy("All"));
        PriorityConfiguration.get().getJobGroups().clear();
        PriorityConfiguration.get().getJobGroups().add(group);
        Queue.Item item = new Queue.WaitingItem(Calendar.getInstance(), j.createFreeStyleProject(), List.of());
        PriorityConfigurationCallback callback = mock(PriorityConfigurationCallback.class);

        PriorityConfiguration.get().getPriority(item, callback);

        verify(callback).setPrioritySelection(4, group.getId(), null);
    }

    private static JobGroup groupWithMissingStrategy() {
        JobGroup group = new JobGroup();
        group.setPriorityStrategies(List.of(new JobGroup.PriorityStrategyHolder(0, null)));
        return group;
    }
}
