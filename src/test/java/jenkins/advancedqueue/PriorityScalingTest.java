package jenkins.advancedqueue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jenkins.advancedqueue.sorter.strategy.AbsoluteStrategy;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class PriorityScalingTest {

    @Test
    void lowestPriorityStaysLowestWhenLevelsIncrease(JenkinsRule j) {
        PrioritySorterConfiguration configuration = PrioritySorterConfiguration.get();
        configuration.setStrategy(new AbsoluteStrategy(5, 3));
        JobGroup group = new JobGroup();
        group.setPriority(5);
        PriorityConfiguration.get().getJobGroups().add(group);

        configuration.setStrategy(new AbsoluteStrategy(10, 5));

        assertEquals(10, group.getPriority());
    }
}
