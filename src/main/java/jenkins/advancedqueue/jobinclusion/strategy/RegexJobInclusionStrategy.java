package jenkins.advancedqueue.jobinclusion.strategy;

import hudson.Extension;
import hudson.model.Job;
import hudson.util.FormValidation;
import java.util.regex.Pattern;
import jenkins.advancedqueue.DecisionLogger;
import jenkins.advancedqueue.jobinclusion.JobInclusionStrategy;
import org.jenkinsci.Symbol;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.QueryParameter;

public class RegexJobInclusionStrategy extends JobInclusionStrategy {

    private final String jobPattern;
    private transient Pattern compiledPattern;

    @DataBoundConstructor
    public RegexJobInclusionStrategy(String jobPattern) {
        this.jobPattern = jobPattern;
        this.compiledPattern = compilePattern(jobPattern);
    }

    public String getJobPattern() {
        return jobPattern;
    }

    private Object readResolve() {
        // Rebuild the compiled pattern when Jenkins loads a saved configuration.
        compiledPattern = compilePattern(jobPattern);
        return this;
    }

    private static Pattern compilePattern(String jobPattern) {
        if (jobPattern == null || jobPattern.isBlank()) {
            throw new IllegalArgumentException(Messages.Job_pattern_required());
        }
        return Pattern.compile(jobPattern);
    }

    @Override
    public boolean contains(DecisionLogger decisionLogger, Job<?, ?> job) {
        return compiledPattern.matcher(job.getFullName()).matches();
    }

    @Extension
    @Symbol("regex")
    public static class RegexJobInclusionStrategyDescriptor
            extends AbstractJobInclusionStrategyDescriptor<RegexJobInclusionStrategy> {

        public RegexJobInclusionStrategyDescriptor() {
            super(Messages.Jobs_matching_a_regular_expression());
        }

        public FormValidation doCheckJobPattern(@QueryParameter String jobPattern) {
            try {
                compilePattern(jobPattern);
                return FormValidation.ok(Messages.Pattern_is_valid());
            } catch (IllegalArgumentException exception) {
                return FormValidation.error(exception.getMessage());
            }
        }
    }
}
