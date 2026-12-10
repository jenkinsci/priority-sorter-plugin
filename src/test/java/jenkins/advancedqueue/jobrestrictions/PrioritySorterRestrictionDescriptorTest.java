package jenkins.advancedqueue.jobrestrictions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import hudson.util.ListBoxModel;
import jenkins.advancedqueue.Messages;
import jenkins.advancedqueue.PrioritySorterConfiguration;
import jenkins.advancedqueue.sorter.SorterStrategy;
import jenkins.advancedqueue.sorter.strategy.AbsoluteStrategy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class PrioritySorterRestrictionDescriptorTest {

    private static final int NUMBER_OF_PRIORITIES = 7;
    private static final int DEFAULT_PRIORITY = 4;

    private PrioritySorterRestriction.DescriptorImpl descriptor;
    private SorterStrategy previousStrategy;

    @BeforeEach
    void beforeEach(JenkinsRule j) {
        PrioritySorterConfiguration configuration = PrioritySorterConfiguration.get();
        previousStrategy = configuration.getStrategy();
        configuration.setStrategy(new AbsoluteStrategy(NUMBER_OF_PRIORITIES, DEFAULT_PRIORITY));
        descriptor = j.jenkins.getDescriptorByType(PrioritySorterRestriction.DescriptorImpl.class);
        assertNotNull(descriptor);
    }

    @AfterEach
    void afterEach() {
        PrioritySorterConfiguration.get().setStrategy(previousStrategy);
    }

    @Test
    void getDisplayName() {
        assertEquals(Messages.Priority_from_prioritySorter(), descriptor.getDisplayName());
    }

    @Test
    void getDefaultPriorityReturnsConfiguredDefaultPriority() {
        assertEquals(DEFAULT_PRIORITY, descriptor.getDefaultPriority());
    }

    @Test
    void doFillFromPriorityItemsListsAllPriorities() {
        assertItems(1, NUMBER_OF_PRIORITIES, descriptor.doFillFromPriorityItems());
    }

    @Test
    void doFillToPriorityItemsListsAllPriorities() {
        assertItems(1, NUMBER_OF_PRIORITIES, descriptor.doFillToPriorityItems());
    }

    @Test
    void doUpdateFromPriorityItemsStartsAtSelectedPriority() {
        assertItems(3, NUMBER_OF_PRIORITIES, descriptor.doUpdateFromPriorityItems("3"));
    }

    @Test
    void doUpdateFromPriorityItemsFallsBackToFirstPriorityForInvalidInput() {
        assertItems(1, NUMBER_OF_PRIORITIES, descriptor.doUpdateFromPriorityItems("invalid"));
    }

    private static void assertItems(int from, int to, ListBoxModel items) {
        assertEquals(to - from + 1, items.size());
        for (int i = 0; i < items.size(); i++) {
            assertEquals(String.valueOf(from + i), items.get(i).value);
        }
    }
}
