package scrum.preprocessor.llm;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class TeamTest {

    @TempDir
    Path folder;
    private HttpServer server;
    private String url;
    private int status = 200;
    private final Map<String, String> answers = new ConcurrentHashMap<>();
    private final Map<String, String> bodies = new ConcurrentHashMap<>();
    private final Map<String, String> headers = new ConcurrentHashMap<>();

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        url = "http://127.0.0.1:" + server.getAddress().getPort();
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            bodies.put(path, new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.getRequestHeaders().forEach((name, values) -> headers.put(name.toLowerCase(), values.getFirst()));
            byte[] answer = answers.getOrDefault(path, "{}").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private Team team(Map<String, String> env, String... lines) throws Exception {
        Path file = folder.resolve("team.properties");
        Files.write(file, List.of(lines));
        return new Team(env, file);
    }

    private static List<String> names(List<LLMProvider> providers) {
        return providers.stream().map(provider -> provider.getProviderName().replaceAll(" .*", "")).toList();
    }

    @Test
    void everyBuiltInMemberIsUsable() throws Exception {
        Team team = team(Map.of());
        assertTrue(team.memberNames().containsAll(List.of("claude", "grok", "openai", "opencode", "ollama", "mistral")));
        for (String name : team.memberNames()) {
            assertNotNull(team.provider(name).getProviderName());
        }
    }

    @Test
    void setupKeepsTheRestOfTheFile() throws Exception {
        Team team = team(Map.of(), "# mine", "claude.model=x", "team=grok");
        team.saveOrder(List.of("Anthropic", "ollama"));
        assertEquals(List.of("# mine", "claude.model=x", "team=claude,ollama"), Files.readAllLines(team.getUserFile()));
        assertEquals("claude", names(team.assemble(null)).getFirst());
        assertThrows(IllegalArgumentException.class, () -> team.saveOrder(List.of("nobody")));
        assertEquals("team=claude,ollama", Files.readAllLines(team.getUserFile()).getLast());
    }

    @Test
    void contextIsOnlySharedOnRequest() throws Exception {
        assertFalse(team(Map.of()).sharesContext());
        assertTrue(team(Map.of("SCRUM_CONTEXT", "story")).sharesContext());
        assertTrue(team(Map.of(), "context=story").sharesContext());
        assertThrows(IllegalArgumentException.class, () -> team(Map.of("SCRUM_CONTEXT", "all")).sharesContext());
    }

    @Test
    void speaksOpenAiProtocol() throws Exception {
        answers.put("/v1/chat/completions", "{\"choices\":[{\"message\":{\"content\":\"SAY 1\"}}]}");
        LLMProvider grok = team(Map.of("XAI_API_KEY", "key-1", "SCRUM_GROK_URL", url + "/v1/")).provider("grok");
        assertTrue(grok.impediment().isEmpty());
        assertEquals("SAY 1", grok.generate("prompt"));
        assertEquals("Bearer key-1", headers.get("authorization"));
        JsonObject body = JsonParser.parseString(bodies.get("/v1/chat/completions")).getAsJsonObject();
        assertEquals("grok-4.7", body.get("model").getAsString());
        assertFalse(body.has("temperature") || body.has("max_tokens"), "newer models reject these");
    }

    @Test
    void speaksAnthropicProtocolAndSkipsThinking() throws Exception {
        answers.put("/v1/messages", "{\"content\":[{\"type\":\"thinking\",\"thinking\":\"hm\"},{\"type\":\"text\",\"text\":\"SAY 1\"}]}");
        LLMProvider claude = team(Map.of("ANTHROPIC_API_KEY", "key-2", "SCRUM_CLAUDE_URL", url)).provider("claude");
        assertEquals("SAY 1", claude.generate("prompt"));
        assertEquals("key-2", headers.get("x-api-key"));
        assertEquals("2023-06-01", headers.get("anthropic-version"));
        assertNull(headers.get("authorization"));
        assertFalse(JsonParser.parseString(bodies.get("/v1/messages")).getAsJsonObject().has("temperature"));
    }

    @Test
    void localServerUsesItsFirstModelWithoutKey() throws Exception {
        answers.put("/v1/models", "{\"data\":[{\"id\":\"local-model\"}]}");
        answers.put("/v1/chat/completions", "{\"choices\":[{\"message\":{\"content\":\"SAY 1\"}}]}");
        LLMProvider ollama = team(Map.of("SCRUM_OLLAMA_URL", url)).provider("ollama"); // the 2.0 setting, without /v1
        assertTrue(ollama.impediment().isEmpty());
        assertEquals("SAY 1", ollama.generate("prompt"));
        assertTrue(bodies.get("/v1/chat/completions").contains("local-model"));
        assertNull(headers.get("authorization"));
    }

    @Test
    void explainsProblemsWithoutLeakingTheKey() throws Exception {
        LLMProvider openai = team(Map.of("OPENAI_API_KEY", "secret-key", "SCRUM_OPENAI_URL", url)).provider("openai");
        status = 429;
        String message = assertThrows(LLMException.class, () -> openai.generate("p")).getMessage();
        assertTrue(message.contains("rate limited"), message);
        status = 200;
        assertThrows(LLMException.class, () -> openai.generate("p"), "an unexpected answer is a normal failure");
        answers.put("/chat/completions", "<html>");
        assertThrows(LLMException.class, () -> openai.generate("p"));
        assertFalse(openai.toString().contains("secret-key") || message.contains("secret-key"));
    }

    @Test
    void missingKeyIsAnImpediment() throws Exception {
        assertEquals("XAI_API_KEY is not set", team(Map.of()).provider("grok").impediment().orElseThrow());
    }

    @Test
    void anyoneCanAddAMember() throws Exception {
        Team team = team(Map.of("MY_KEY", "k"), "team=mine, ollama", "mine.protocol=openai", "mine.url=" + url,
                "mine.model=m1", "mine.key-env=MY_KEY");
        assertEquals(List.of("mine", "ollama"), names(team.assemble(null)));
    }

    @Test
    void orderComesFromEnvironmentThenProgramThenFile() throws Exception {
        assertEquals(List.of("claude"), names(team(Map.of("SCRUM_TEAM", "anthropic"), "team=groq").assemble("grok")));
        assertEquals(List.of("grok", "ollama"), names(team(Map.of(), "team=groq").assemble(" xai, ollama")));
        assertEquals(List.of("groq"), names(team(Map.of(), "team=groq").assemble(null)));
        assertEquals(List.of("ollama", "lmstudio"), names(team(Map.of("OPENAI_API_KEY", "x")).assemble(null)),
                "a key of another tool is not used unasked");
    }

    @Test
    void settingsOfVersion20StillWork() throws Exception {
        assertEquals(List.of("claude", "ollama", "lmstudio"), names(team(Map.of("SCRUM_API_KEY", "sk-ant-1")).assemble(null)));
        assertEquals(List.of("groq", "ollama"), names(team(Map.of("SCRUM_API_KEY", "gsk_1",
                "SCRUM_LLM_FALLBACK_CHAIN", "groq,ollama")).assemble(null)));

        answers.put("/chat/completions", "{\"choices\":[{\"message\":{\"content\":\"SAY 1\"}}]}");
        LLMProvider custom = team(Map.of("SCRUM_API_KEY", "k", "SCRUM_API_BASE_URL", url, "SCRUM_API_MODEL", "m",
                "SCRUM_API_TEMPERATURE", "0.3")).assemble(null).getFirst();
        custom.generate("p");
        assertTrue(bodies.get("/chat/completions").contains("\"model\":\"m\""));
        assertTrue(bodies.get("/chat/completions").contains("0.3"));
    }

    @Test
    void genericKeyOnlyGoesToItsOwnProvider() throws Exception {
        Team team = team(Map.of("SCRUM_API_KEY", "sk-or-v1-1"));
        assertTrue(team.provider("openrouter").impediment().isEmpty());
        assertTrue(team.provider("openai").impediment().isPresent());
        assertTrue(team.provider("claude").impediment().isPresent());
    }

    @Test
    void programCannotStartACommand() throws Exception {
        assertEquals(List.of("ollama"), names(team(Map.of()).assemble("opencode, ollama")));
        assertEquals(List.of("opencode"), names(team(Map.of("SCRUM_TEAM", "opencode")).assemble("ollama")));
    }

    @Test
    void unknownMemberIsAClearError() throws Exception {
        Team team = team(Map.of("SCRUM_TEAM", "claud"));
        String message = assertThrows(IllegalArgumentException.class, () -> team.assemble(null)).getMessage();
        assertTrue(message.contains("claud") && message.contains("ollama"), message);
    }

    @Test
    void runsACommandWithThePromptOnStdin() throws Exception {
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        if (java.toString().contains(" ")) {
            Files.createDirectories(folder);
            boolean windows = System.getProperty("os.name").startsWith("Windows");
            org.junit.jupiter.api.Assumptions.assumeTrue(windows, "only Windows installs Java in a folder with spaces");
            Path script = folder.resolve("echo-tool.cmd");
            Files.writeString(script, "@echo off\r\n\"" + java + "\" %*\r\n");
            java = folder.resolve("echo-tool");
        }
        Path source = folder.resolve("Echo.java");
        Files.writeString(source, """
                public class Echo {
                    public static void main(String[] args) throws Exception {
                        String in = new String(System.in.readAllBytes(), "UTF-8");
                        if (in.equals("fail")) { System.err.print("no luck"); System.exit(3); }
                        System.out.print(String.join(" ", args) + ": " + in.length());
                    }
                }
                """);
        String slash = source.toString().replace('\\', '/');
        LLMProvider echo = team(Map.of(), "echo.protocol=command", "echo.command=" + java.toString().replace('\\', '/') + " " + slash,
                "echo.model=m1", "echo.model-flag=--model").provider("echo");
        assertTrue(echo.impediment().isEmpty(), () -> echo.impediment().orElseThrow());
        assertEquals("--model m1: 100000", echo.generate("x".repeat(100_000)));
        assertTrue(assertThrows(LLMException.class, () -> echo.generate("fail")).getMessage().contains("no luck"));

        LLMProvider missing = team(Map.of(), "x.protocol=command", "x.command=surely-not-installed").provider("x");
        assertTrue(missing.impediment().isPresent());
    }
}
