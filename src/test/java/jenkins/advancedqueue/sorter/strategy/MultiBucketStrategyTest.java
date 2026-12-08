package jenkins.advancedqueue.sorter.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.model.Queue;
import hudson.util.ListBoxModel;
import jenkins.advancedqueue.PrioritySorterConfiguration;
import jenkins.advancedqueue.sorter.SorterStrategy;
import jenkins.advancedqueue.sorter.SorterStrategyCallback;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class MultiBucketStrategyTest extends MultiBucketStrategy {

    /** @{inheritDoc} */
    @Override
    public SorterStrategyCallback onNewItem(@NonNull Queue.Item item, SorterStrategyCallback weightCallback) {
        return weightCallback;
    }

    private static JenkinsRule j;

    private static MultiBucketStrategy strategy;
    private static MultiBucketStrategy.MultiBucketStrategyDescriptor descriptor;
    private static final int TEST_PRIORITY_COUNT = 10;
    private static final int TEST_PRIORITY_DEFAULT = 5;

    @BeforeAll
    static void beforeAll(JenkinsRule rule) {
        j = rule;
    }

    @BeforeEach
    void beforeEach() {
        strategy = new MultiBucketStrategy(TEST_PRIORITY_COUNT, TEST_PRIORITY_DEFAULT) {
            @Override
            public SorterStrategyCallback onNewItem(@NonNull Queue.Item item, SorterStrategyCallback weightCallback) {
                return weightCallback;
            }
        };

        descriptor = new MultiBucketStrategy.MultiBucketStrategyDescriptor() {
            @Override
            public String getShortName() {
                return "";
            }

            @Override
            protected MultiBucketStrategy getStrategy() {
                return strategy;
            }
        };
    }

    @Test
    void getNumberOfPrioritiesReturnsCorrectValue() {
        assertEquals(TEST_PRIORITY_COUNT, strategy.getNumberOfPriorities());
    }

    @Test
    void getDefaultPriorityReturnsCorrectValue() {
        assertEquals(TEST_PRIORITY_DEFAULT, strategy.getDefaultPriority());
    }

    @Test
    void doFillDefaultPriorityItemsReturnsCorrectItems() {
        ListBoxModel items = descriptor.doFillDefaultPriorityItems();
        assertEquals(TEST_PRIORITY_COUNT, items.size());
        for (int i = 0; i < TEST_PRIORITY_COUNT; i++) {
            assertEquals(String.valueOf(i + 1), items.get(i).value);
        }
    }

    @Test
    void doUpdateDefaultPriorityItemsHandlesInvalidInput() {
        ListBoxModel items = descriptor.doUpdateDefaultPriorityItems("invalid");
        assertEquals(MultiBucketStrategy.DEFAULT_PRIORITY, items.size());
        for (int i = 0; i < MultiBucketStrategy.DEFAULT_PRIORITY; i++) {
            assertEquals(String.valueOf(i + 1), items.get(i).value);
        }
    }

    @Test
    void doUpdateDefaultPriorityItemsHandlesValidInput() {
        ListBoxModel items = descriptor.doUpdateDefaultPriorityItems("3");
        assertEquals(3, items.size());
        for (int i = 0; i < 3; i++) {
            assertEquals(String.valueOf(i + 1), items.get(i).value);
        }
    }

    @Test
    void doUpdateDefaultPriorityItemsHandlesNegativeInput() {
        ListBoxModel items = descriptor.doUpdateDefaultPriorityItems("-1");
        assertEquals(0, items.size());
    }

    @Test
    void doUpdateDefaultPriorityItemsHandlesZeroInput() {
        ListBoxModel items = descriptor.doUpdateDefaultPriorityItems("0");
        assertEquals(0, items.size());
    }

    @Test
    void doUpdateDefaultPriorityItemsHandlesLargeInput() {
        ListBoxModel items = descriptor.doUpdateDefaultPriorityItems("100");
        assertEquals(100, items.size());
        for (int i = 0; i < 100; i++) {
            assertEquals(String.valueOf(i + 1), items.get(i).value);
        }
    }

    @Test
    void descriptorUsesConfiguredMultiBucketStrategy() {
        PrioritySorterConfiguration configuration = PrioritySorterConfiguration.get();
        SorterStrategy previousStrategy = configuration.getStrategy();
        try {
            configuration.setStrategy(new AbsoluteStrategy(7, 4));
            MultiBucketStrategyDescriptor realDescriptor =
                    j.jenkins.getDescriptorByType(AbsoluteStrategy.DescriptorImpl.class);

            assertEquals(7, realDescriptor.getDefaultPrioritiesNumber());
            assertEquals(4, realDescriptor.getDefaultPriority());
            assertEquals(7, realDescriptor.doFillDefaultPriorityItems().size());
        } finally {
            configuration.setStrategy(previousStrategy);
        }
    }

    @Test
    void descriptorFallsBackToDefaultsWithoutMultiBucketStrategy() {
        MultiBucketStrategyDescriptor descriptorWithoutStrategy = new MultiBucketStrategyDescriptor() {
            @Override
            public String getShortName() {
                return "";
            }

            @Override
            protected MultiBucketStrategy getStrategy() {
                return null;
            }
        };

        assertEquals(
                MultiBucketStrategy.DEFAULT_PRIORITIES_NUMBER, descriptorWithoutStrategy.getDefaultPrioritiesNumber());
        assertEquals(MultiBucketStrategy.DEFAULT_PRIORITY, descriptorWithoutStrategy.getDefaultPriority());
        ListBoxModel items = descriptorWithoutStrategy.doFillDefaultPriorityItems();
        assertEquals(MultiBucketStrategy.DEFAULT_PRIORITIES_NUMBER, items.size());
        for (int i = 0; i < MultiBucketStrategy.DEFAULT_PRIORITIES_NUMBER; i++) {
            assertEquals(String.valueOf(i + 1), items.get(i).value);
        }
    }

    @Test
    void doDefaultPriorityReturnsSameItemsAsDoUpdateDefaultPriorityItems() throws Exception {
        ListBoxModel items = descriptor.doDefaultPriority("4");
        assertEquals(4, items.size());
        for (int i = 0; i < 4; i++) {
            assertEquals(String.valueOf(i + 1), items.get(i).value);
        }
    }
}
