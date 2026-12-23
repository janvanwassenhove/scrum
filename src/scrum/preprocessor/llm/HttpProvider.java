package scrum.preprocessor.llm;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Optional;

/**
 * What the HTTP protocols share: sending JSON, and turning everything that can go wrong into an
 * {@link LLMException} with a message that helps.
 */
abstract class HttpProvider implements LLMProvider {

    private static final int MAX_ERROR_LENGTH = 300;

    protected final TeamMember member;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    protected HttpProvider(TeamMember member) {
        this.member = member;
    }

    /** Send the request with this protocol's authentication and read the answer from the response. */
    protected abstract String ask(String prompt) throws LLMException;

    protected abstract void authenticate(HttpRequest.Builder request);

    @Override
    public final String generate(String prompt) throws LLMException {
        try {
            return ask(prompt);
        } catch (IllegalStateException | IndexOutOfBoundsException | NullPointerException
                 | ClassCastException | UnsupportedOperationException e) {
            throw new LLMException(member.name() + " sent an answer that SCRUM does not understand", e);
        }
    }

    @Override
    public String getProviderName() {
        return member.toString();
    }

    @Override
    public Optional<String> impediment() {
        if (member.keyEnv() != null) {
            return member.apiKey() == null ? Optional.of(member.keyEnv() + " is not set") : Optional.empty();
        }
        try { // a local server: check that it is running
            get("/models", 2);
            return Optional.empty();
        } catch (LLMException e) {
            return Optional.of("no answer from " + member.url());
        }
    }

    protected JsonObject post(String path, JsonObject body) throws LLMException {
        return send(request(path, member.timeoutSeconds())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString())));
    }

    protected JsonObject get(String path, int timeoutSeconds) throws LLMException {
        return send(request(path, timeoutSeconds).GET());
    }

    protected static JsonArray userMessage(String prompt) {
        JsonObject message = new JsonObject();
        message.addProperty("role", "user");
        message.addProperty("content", prompt);
        JsonArray messages = new JsonArray();
        messages.add(message);
        return messages;
    }

    private HttpRequest.Builder request(String path, int timeoutSeconds) throws LLMException {
        try {
            return HttpRequest.newBuilder(URI.create(member.url() + path)).timeout(Duration.ofSeconds(timeoutSeconds));
        } catch (IllegalArgumentException e) {
            throw new LLMException(member.name() + " has an invalid URL: " + member.url(), e);
        }
    }

    private JsonObject send(HttpRequest.Builder request) throws LLMException {
        if (member.apiKey() != null) {
            authenticate(request);
        }
        try {
            HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new LLMException(member.name() + explain(response.statusCode()) + shorten(response.body()));
            }
            return JsonParser.parseString(response.body()).getAsJsonObject();
        } catch (HttpTimeoutException e) {
            throw new LLMException(member.name() + " did not answer in time. A higher SCRUM_LLM_TIMEOUT (seconds) may help.", e);
        } catch (IOException e) {
            throw new LLMException("cannot reach " + member.name() + " at " + member.url(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LLMException("interrupted while waiting for " + member.name(), e);
        } catch (com.google.gson.JsonParseException e) {
            throw new LLMException(member.name() + " did not answer with JSON. Check its URL: " + member.url(), e);
        }
    }

    private static String explain(int status) {
        return switch (status) {
            case 401, 403 -> " refused the API key (HTTP " + status + "): ";
            case 402 -> " has no credits left (HTTP 402): ";
            case 404 -> " does not know this model or address (HTTP 404): ";
            case 429 -> " is out of quota or rate limited (HTTP 429): ";
            default -> " failed (HTTP " + status + "): ";
        };
    }

    private static String shorten(String body) {
        String line = body.replaceAll("\\s+", " ").trim();
        return line.length() <= MAX_ERROR_LENGTH ? line : line.substring(0, MAX_ERROR_LENGTH) + "...";
    }
}
