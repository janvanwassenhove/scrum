package scrum.preprocessor.llm;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.net.http.HttpRequest;

/**
 * The /chat/completions protocol, spoken by most cloud providers and by local servers such as Ollama,
 * LM Studio, llama.cpp and vLLM.
 */
class OpenAICompatibleProvider extends HttpProvider {

    OpenAICompatibleProvider(TeamMember member) {
        super(member);
    }

    @Override
    protected void authenticate(HttpRequest.Builder request) {
        request.header("Authorization", "Bearer " + member.apiKey());
    }

    @Override
    protected String ask(String prompt) throws LLMException {
        // Only the fields every server accepts: newer models reject max_tokens and a custom temperature.
        JsonObject body = new JsonObject();
        body.addProperty("model", member.model() != null ? member.model() : firstModel());
        body.add("messages", userMessage(prompt));
        body.addProperty("stream", false);
        if (member.temperature() != null) {
            body.addProperty("temperature", member.temperature());
        }
        return post("/chat/completions", body)
                .getAsJsonArray("choices").get(0).getAsJsonObject()
                .getAsJsonObject("message").get("content").getAsString();
    }

    private String firstModel() throws LLMException {
        JsonObject answer = get("/models", 10);
        JsonArray models = answer.get("data") instanceof JsonArray list ? list : new JsonArray();
        if (models.isEmpty()) {
            throw new LLMException(member.name() + " has no models yet. Download one first.");
        }
        return models.get(0).getAsJsonObject().get("id").getAsString();
    }
}
