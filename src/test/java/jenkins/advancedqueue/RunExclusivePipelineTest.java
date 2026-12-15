package jenkins.advancedqueue;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import hudson.model.FreeStyleProject;
import hudson.model.Queue;
import java.util.List;
import jenkins.advancedqueue.jobinclusion.strategy.ViewBasedJobInclusionStrategy;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@Timeout(180)
@WithJenkins
class RunExclusivePipelineTest {

    private static final int TIMEOUT_MILLIS = 30_000;

    private JenkinsRule j;

    @BeforeEach
    void beforeEach(JenkinsRule rule) {
        j = rule;

        ViewBasedJobInclusionStrategy onlyExclusiveJob = new ViewBasedJobInclusionStrategy("all");
        onlyExclusiveJob.setUseJobFilter(true);
        onlyExclusiveJob.setJobPattern("exclusive");
        JobGroup jobGroup = new JobGroup();
        jobGroup.setId(1);
        jobGroup.setJobGroupStrategy(onlyExclusiveJob);
        jobGroup.setRunExclusive(true);
        PriorityConfiguration.get().setJobGroups(List.of(jobGroup));
    }

    @Test
    void pipelineIsNotBlockedByItself() throws Exception {
        WorkflowRun build = createExclusivePipeline("node { echo 'Hello' }")
                .scheduleBuild2(0)
                .waitForStart();

        // The node step used to wait for the build it belongs to
        j.waitUntilNoActivityUpTo(TIMEOUT_MILLIS);
        j.assertBuildStatusSuccess(build);
    }

    @Test
    void otherJobsWaitForPipeline() throws Exception {
        WorkflowRun build = createExclusivePipeline("node { echo 'Hello'; sleep 300 }")
                .scheduleBuild2(0)
                .waitForStart();
        j.waitForMessage("Sleeping for", build);

        FreeStyleProject other = j.createFreeStyleProject("other");
        other.scheduleBuild2(0);
        j.jenkins.getQueue().maintain();
        Queue.Item waiting = j.jenkins.getQueue().getItem(other);
        assertNotNull(waiting);
        assertThat(waiting.getCauseOfBlockage().getShortDescription(), startsWith("Run Exclusive"));
        assertNull(other.getLastBuild());

        build.doStop();
        j.waitForCompletion(build);
        j.waitUntilNoActivityUpTo(TIMEOUT_MILLIS);
        assertEquals(1, other.getLastBuild().getNumber());
    }

    private WorkflowJob createExclusivePipeline(String script) throws Exception {
        WorkflowJob pipeline = j.createProject(WorkflowJob.class, "exclusive");
        pipeline.setDefinition(new CpsFlowDefinition(script, true));
        return pipeline;
    }
}
