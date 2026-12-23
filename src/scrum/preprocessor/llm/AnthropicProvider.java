package scrum.preprocessor.llm;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.net.http.HttpRequest;

/**
 * The Anthropic Messages API, for Claude models.
 */
class AnthropicProvider extends HttpProvider {

    private static final int MAX_TOKENS = 16_000; // also has to hold the model's thinking

    AnthropicProvider(TeamMember member) {
        super(member);
    }

    @Override
    protected void authenticate(HttpRequest.Builder request) {
        request.header("x-api-key", member.apiKey()).header("anthropic-version", "2023-06-01");
    }

    @Override
    protected String ask(String prompt) throws LLMException {
        JsonObject body = new JsonObject();
        body.addProperty("model", member.model());
        body.addProperty("max_tokens", MAX_TOKENS);
        body.add("messages", userMessage(prompt));
        if (member.temperature() != null) {
            body.addProperty("temperature", member.temperature());
        }
        JsonObject answer = post("/v1/messages", body);

        StringBuilder text = new StringBuilder(); // skips thinking blocks
        for (JsonElement block : answer.getAsJsonArray("content")) {
            if ("text".equals(block.getAsJsonObject().get("type").getAsString())) {
                text.append(block.getAsJsonObject().get("text").getAsString());
            }
        }
        if (text.isEmpty()) {
            throw new LLMException(member.name() + " gave no answer (stop reason: " + answer.get("stop_reason") + ")");
        }
        return text.toString();
    }
}
