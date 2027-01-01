package jenkins.advancedqueue.priority.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import hudson.model.Cause;
import hudson.model.CauseAction;
import hudson.model.FreeStyleProject;
import java.util.List;
import jenkins.advancedqueue.JobGroup;
import jenkins.advancedqueue.PriorityConfiguration;
import jenkins.advancedqueue.PrioritySorterConfiguration;
import jenkins.advancedqueue.jobinclusion.strategy.AllJobsJobInclusionStrategy;
import jenkins.advancedqueue.sorter.ItemInfo;
import jenkins.advancedqueue.sorter.QueueItemCache;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.Issue;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class UpstreamCauseStrategyPipelineTest {

    private static final int USER_PRIORITY = 1;

    @Test
    @Issue("JENKINS-65603")
    void jobTriggeredByBuildStepTakesThePriorityOfThePipeline(JenkinsRule j) throws Exception {
        JobGroup jobGroup = new JobGroup();
        jobGroup.setJobGroupStrategy(new AllJobsJobInclusionStrategy());
        jobGroup.setPriority(PrioritySorterConfiguration.get().getStrategy().getNumberOfPriorities());
        jobGroup.setUsePriorityStrategies(true);
        jobGroup.setPriorityStrategies(List.of(new UserIdCauseStrategy(USER_PRIORITY), new UpstreamCauseStrategy()));
        PriorityConfiguration.get().setJobGroups(List.of(jobGroup));

        FreeStyleProject downstream = j.createFreeStyleProject("downstream");
        WorkflowJob upstream = j.createProject(WorkflowJob.class, "upstream");
        upstream.setDefinition(new CpsFlowDefinition("build 'downstream'", true));

        j.assertBuildStatusSuccess(upstream.scheduleBuild2(0, new CauseAction(new Cause.UserIdCause())));

        assertEquals(USER_PRIORITY, priorityOfLastItem(upstream.getName()));
        assertEquals(USER_PRIORITY, priorityOfLastItem(downstream.getName()));
    }

    private static int priorityOfLastItem(String jobName) {
        ItemInfo itemInfo = QueueItemCache.get().getItem(jobName);
        return itemInfo.getPriority();
    }
}
