package scrum.preprocessor.llm;

import java.util.Optional;

/**
 * A team member that can answer a prompt. Implementations only transport text; what is asked and how the
 * answer is checked is up to {@link scrum.preprocessor.IntentPreprocessor}.
 */
public interface LLMProvider {

    /** Send the prompt and return the raw answer. */
    String generate(String prompt) throws LLMException;

    /** Name to show to the user, e.g. "claude (claude-sonnet-5-6)". */
    String getProviderName();

    /** Why this provider cannot work right now, or empty when it is ready. */
    default Optional<String> impediment() {
        return Optional.empty();
    }
}
