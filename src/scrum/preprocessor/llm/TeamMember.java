package scrum.preprocessor.llm;

/**
 * Configuration of one AI provider. Optional settings are null when they are not configured.
 */
record TeamMember(String name, String protocol, String url, String model, String apiKey, String keyEnv,
                  String command, String modelFlag, Double temperature, int timeoutSeconds) {

    @Override
    public String toString() {
        return model == null ? name : name + " (" + model + ")"; // never print the API key
    }
}
