package scrum.preprocessor.llm;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * The SCRUM TEAM: which AI providers exist, and in which order they are asked.
 * <p>
 * Members come from the built-in team.properties, extended by the user's own file. The order comes from, first
 * one wins: SCRUM_TEAM (or its older names), a #TEAM line in the program, "team" in the user's file, "auto".
 */
public class Team {

    public static final String TEAM_ENV = "SCRUM_TEAM";
    public static final String TEAM_FILE_ENV = "SCRUM_TEAM_FILE";
    private static final String GENERIC_MEMBER = "api"; // configured with SCRUM_API_KEY, SCRUM_API_BASE_URL, SCRUM_API_MODEL
    private static final String AUTO = "auto";
    private static final int DEFAULT_TIMEOUT_SECONDS = 300; // a local model on a laptop can need minutes

    private final Properties settings = new Properties();
    private final Map<String, String> env;
    private final Path userFile;

    public Team() {
        this(System.getenv(), defaultFile(System.getenv()));
    }

    Team(Map<String, String> env, Path userFile) {
        this.env = env;
        this.userFile = userFile;
        try (Reader builtIn = new InputStreamReader(
                Team.class.getResourceAsStream("/scrum/team.properties"), StandardCharsets.UTF_8)) {
            settings.load(builtIn);
            if (Files.isRegularFile(userFile)) {
                try (Reader own = Files.newBufferedReader(userFile)) {
                    settings.load(own);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + userFile, e);
        }
    }

    private static Path defaultFile(Map<String, String> env) {
        String file = env.get(TEAM_FILE_ENV);
        return file != null && !file.isBlank()
                ? Path.of(file)
                : Path.of(System.getProperty("user.home"), ".scrum", "team.properties");
    }

    /**
     * The providers to ask, in order.
     *
     * @param programTeam the members on the program's #TEAM line, or null when it has none
     */
    public List<LLMProvider> assemble(String programTeam) {
        String order = chosenByEnvironment() == null ? null : env.get(chosenByEnvironment());
        boolean chosenByProgram = false;
        if (order == null && programTeam != null && !programTeam.isBlank()) {
            order = programTeam;
            chosenByProgram = true;
        }
        if (order == null) {
            order = firstNonBlank(settings.getProperty("team"), AUTO);
        }

        Set<String> names = new LinkedHashSet<>();
        for (String name : order.toLowerCase(Locale.ROOT).split("[,\\s]+")) {
            if (name.equals(AUTO)) {
                names.addAll(automaticMembers());
            } else if (!name.isEmpty()) {
                names.add(canonicalName(name));
            }
        }

        List<LLMProvider> providers = new ArrayList<>();
        for (String name : names) {
            // A program you downloaded must not be able to start an agent on your computer by itself.
            if (chosenByProgram && "command".equals(setting(name, "protocol"))) {
                System.err.println("Skipping " + name + ": it runs a program on this computer, so a #TEAM line cannot "
                        + "choose it. Use " + TEAM_ENV + "=" + name + " to allow it.");
                continue;
            }
            providers.add(provider(name));
        }
        return providers;
    }

    /** The environment variable that sets the order, or null. It wins from the file. */
    public String chosenByEnvironment() {
        return Stream.of(TEAM_ENV, "SCRUM_LLM_FALLBACK_CHAIN", "SCRUM_LLM_PROVIDER")
                .filter(name -> firstNonBlank(env.get(name)) != null).findFirst().orElse(null);
    }

    /** All known member names, for "scrum --team". */
    public Set<String> memberNames() {
        Set<String> names = new TreeSet<>();
        for (String key : settings.stringPropertyNames()) {
            if (key.endsWith(".protocol")) {
                names.add(key.substring(0, key.length() - ".protocol".length()));
            }
        }
        return names;
    }

    /** May a provider see the code around an intent? Only when the user says so: it can hold more than the intent. */
    public boolean sharesContext() {
        String context = firstNonBlank(env.get("SCRUM_CONTEXT"), settings.getProperty("context"), "none");
        return switch (context.toLowerCase(Locale.ROOT)) {
            case "story" -> true;
            case "none" -> false;
            default -> throw new IllegalArgumentException("SCRUM_CONTEXT is '" + context + "'. Use story or none.");
        };
    }

    public Path getUserFile() {
        return userFile;
    }

    /**
     * Without configuration: SCRUM_API_KEY if it is set, then what runs on this computer. A key that happens to be
     * set for another tool is never used unasked, because that could cost money and sends the intent to the cloud.
     */
    private List<String> automaticMembers() {
        List<String> names = new ArrayList<>();
        if (genericKey() != null) {
            names.add(GENERIC_MEMBER);
        }
        names.add("ollama");
        names.add("lmstudio");
        return names;
    }

    public LLMProvider provider(String name) {
        TeamMember member = name.equals(GENERIC_MEMBER) ? genericMember() : member(name);
        return switch (member.protocol()) {
            case "openai" -> new OpenAICompatibleProvider(member);
            case "anthropic" -> new AnthropicProvider(member);
            case "command" -> new CommandProvider(member);
            default -> throw new IllegalArgumentException("Team member '" + name + "' has an unknown protocol '"
                    + member.protocol() + "'. Use openai, anthropic or command.");
        };
    }

    private TeamMember member(String name) {
        String protocol = setting(name, "protocol");
        String required = "command".equals(protocol) ? "command" : "url";
        if (setting(name, required) == null) {
            throw new IllegalArgumentException("Team member '" + name + "' needs " + name + "." + required);
        }
        String keyEnv = setting(name, "key-env");
        String key = keyEnv == null ? null : firstNonBlank(env.get(keyEnv));
        if (key == null && keyEnv != null && name.equals(ownerOfGenericKey())) {
            key = genericKey();
        }
        String url = setting(name, "url");
        if (name.equals("ollama") && !url.endsWith("/v1")) {
            url += "/v1"; // SCRUM_OLLAMA_URL did not include it before 2.1
        }
        return new TeamMember(name, protocol, url, setting(name, "model"), key, keyEnv,
                setting(name, "command"), setting(name, "model-flag"), number(setting(name, "temperature")), timeout());
    }

    /** SCRUM_API_KEY works for any provider: recognised by URL or key, and otherwise assumed OpenAI-compatible. */
    private TeamMember genericMember() {
        String owner = ownerOfGenericKey();
        String url = firstNonBlank(env.get("SCRUM_API_BASE_URL"), owner == null ? null : setting(owner, "url"),
                setting("openai", "url"));
        String protocol = owner == null ? "openai" : setting(owner, "protocol");
        String model = firstNonBlank(env.get("SCRUM_API_MODEL"), owner == null ? null : setting(owner, "model"));
        return new TeamMember(owner == null ? GENERIC_MEMBER : owner, protocol, stripSlash(url), model, genericKey(),
                "SCRUM_API_KEY", null, null, number(env.get("SCRUM_API_TEMPERATURE")), timeout());
    }

    private String genericKey() {
        return firstNonBlank(env.get("SCRUM_API_KEY"));
    }

    /** The member SCRUM_API_KEY belongs to, or null. A key is never sent to a provider it was not meant for. */
    private String ownerOfGenericKey() {
        String key = genericKey();
        if (key == null) {
            return null;
        }
        String url = firstNonBlank(env.get("SCRUM_API_BASE_URL"));
        String owner = null;
        int longest = 0;
        for (String name : memberNames()) {
            if (url != null) {
                if (settings.getProperty(name + ".url") != null && host(url).equals(host(settings.getProperty(name + ".url")))) {
                    return name;
                }
            } else {
                String prefix = settings.getProperty(name + ".key-prefix", "");
                if (prefix.length() > longest && key.startsWith(prefix)) {
                    owner = name;
                    longest = prefix.length();
                }
            }
        }
        return owner;
    }

    /** Keep the order to ask in as "team" in the user's file. The rest of that file stays as it is. */
    public void saveOrder(List<String> order) throws IOException {
        List<String> names = new ArrayList<>();
        for (String name : order) {
            String lower = name.toLowerCase(Locale.ROOT);
            names.add(lower.equals(AUTO) ? AUTO : canonicalName(lower));
        }
        List<String> lines = new ArrayList<>(Files.isRegularFile(userFile) ? Files.readAllLines(userFile) : List.of());
        String line = "team=" + String.join(",", names);
        int existing = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).matches("\\s*team\\s*[=:].*")) {
                existing = i; // the last one counts
            }
        }
        if (existing >= 0) {
            lines.set(existing, line);
        } else {
            lines.add(line);
        }
        if (userFile.toAbsolutePath().getParent() != null) {
            Files.createDirectories(userFile.toAbsolutePath().getParent());
        }
        Files.write(userFile, lines);
        settings.setProperty("team", String.join(",", names));
    }

    public String canonicalName(String name) {
        if (name.equals(GENERIC_MEMBER) || memberNames().contains(name)) {
            return name;
        }
        for (String member : memberNames()) {
            if (List.of(settings.getProperty(member + ".aliases", "").split("[,\\s]+")).contains(name)) {
                return member;
            }
        }
        throw new IllegalArgumentException("Unknown team member '" + name + "'. Known members: "
                + String.join(", ", memberNames()) + ". Add your own in " + userFile);
    }

    /** SCRUM_CLAUDE_MODEL overrides claude.model, and so on. Commands can only be set in the file. */
    private String setting(String member, String name) {
        String override = switch (name) {
            case "url", "model", "temperature" ->
                    env.get("SCRUM_" + (member + "_" + name).toUpperCase(Locale.ROOT).replace('-', '_'));
            default -> null;
        };
        String value = firstNonBlank(override, settings.getProperty(member + "." + name));
        return name.equals("url") ? stripSlash(value) : value;
    }

    private int timeout() {
        Double seconds = number(env.get("SCRUM_LLM_TIMEOUT"));
        return seconds == null || seconds < 1 ? DEFAULT_TIMEOUT_SECONDS : seconds.intValue();
    }

    private static Double number(String text) {
        try {
            return text == null || text.isBlank() ? null : Double.valueOf(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Not a number in the AI settings: " + text);
        }
    }

    private static String host(String url) {
        try {
            return String.valueOf(URI.create(url).getAuthority());
        } catch (IllegalArgumentException e) {
            return url;
        }
    }

    private static String stripSlash(String url) {
        return url == null ? null : url.replaceAll("/+$", "");
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }
}
