package jenkins.advancedqueue.sorter;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hudson.model.FreeStyleProject;
import hudson.model.Queue;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class QueueItemCacheTest {

    @Test
    @SuppressWarnings("deprecation")
    void findsAndRemovesItemsByIntegerId(JenkinsRule j) throws Exception {
        QueueItemCache cache = QueueItemCache.get();
        ItemInfo item = newItem(j.createFreeStyleProject());
        Integer id = Math.toIntExact(item.getItemId());
        cache.addItem(item);

        assertSame(item, cache.getItem(id));
        assertSame(item, cache.removeItem(id));
        assertNull(cache.getItem(id));
    }

    @Test
    void sortsByWeightAndReturnsReadOnlyList(JenkinsRule j) throws Exception {
        QueueItemCache cache = QueueItemCache.get();
        FreeStyleProject project = j.createFreeStyleProject();
        ItemInfo heavy = newItem(project);
        ItemInfo light = newItem(project);
        heavy.setWeightSelection(2);
        light.setWeightSelection(1);
        cache.addItem(heavy);
        cache.addItem(light);

        try {
            List<ItemInfo> sorted = cache.getSortedList();

            assertTrue(sorted.indexOf(light) < sorted.indexOf(heavy));
            assertThrows(UnsupportedOperationException.class, sorted::clear);
        } finally {
            cache.removeItem(heavy.getItemId());
            cache.removeItem(light.getItemId());
        }
    }

    private static ItemInfo newItem(FreeStyleProject project) {
        return new ItemInfo(new Queue.WaitingItem(Calendar.getInstance(), project, Collections.emptyList()));
    }
}
