package scrum.preprocessor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Remembers the code of each #INTENT in a file next to the program: app.scrum gets app.scrum.refined. An intent that
 * did not change gives the same code again, without asking anyone. It is a text file, to read, change and commit.
 */
public class IntentMemory {

    private static final String EXTENSION = ".refined";
    private static final Pattern HEADER = Pattern.compile("=== intent ([0-9a-f]{16})\\b.*");

    /** One remembered intent, exactly as it is in the file. */
    private record Entry(String header, String description, String code) {
    }

    private final Path file;
    private final String program;
    private final Map<String, Entry> known = new LinkedHashMap<>();
    private final Map<String, Entry> used = new LinkedHashMap<>();

    private IntentMemory(Path file, String program) {
        this.file = file;
        this.program = program;
    }

    public static IntentMemory of(Path program) {
        IntentMemory memory = new IntentMemory(program.resolveSibling(program.getFileName() + EXTENSION),
                program.getFileName().toString());
        memory.load();
        return memory;
    }

    public Path getFile() {
        return file;
    }

    /** The same words give the same key, whatever the indentation. */
    static String key(String intent, String context) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest((intent.strip().replaceAll("\\s+", " ") + "\0" + context).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash, 0, 8);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The code for an intent, if it is there and still valid SCRUM. */
    Optional<String> recall(String key) {
        Entry entry = known.get(key);
        if (entry == null || IntentPreprocessor.findProblem(entry.code()).isPresent())
            return Optional.empty();
        used.put(key, entry);
        return Optional.of(entry.code());
    }

    void remember(String key, String provider, String intent, String code) {
        Entry entry = new Entry("=== intent " + key + " by " + provider.replaceAll("\\s+", " ") + " on " + LocalDate.now(),
                intent.strip().lines().map(line -> "> " + line.strip()).reduce((a, b) -> a + "\n" + b).orElse(">"), code);
        known.put(key, entry);
        used.put(key, entry);
    }

    /** Write the file. Intents that are no longer in the program are dropped, unless something went wrong. */
    void save(boolean complete) {
        Map<String, Entry> entries = new LinkedHashMap<>(complete ? used : known);
        StringBuilder text = new StringBuilder("Code for the intents in " + program + ", written by AI and remembered by SCRUM.\n"
                + "You can read it, change it and commit it. \"scrum --fresh " + program + "\" asks again.\n");
        entries.values().forEach(entry -> text.append("\n").append(entry.header()).append("\n").append(entry.description())
                .append("\n").append(entry.code()).append("\n"));
        try {
            Files.writeString(file, text);
        } catch (IOException e) {
            System.err.println("The generated code is not remembered, because " + file + " cannot be written.");
        }
    }

    private void load() {
        if (!Files.isRegularFile(file))
            return;
        String text;
        try {
            text = Files.readString(file).replace("\r\n", "\n");
        } catch (IOException e) {
            System.err.println("Cannot read " + file + ", so the intents are refined again.");
            return;
        }
        String key = null;
        String header = null;
        StringBuilder description = new StringBuilder();
        StringBuilder code = new StringBuilder();
        for (String line : (text + "\n=== end").split("\n")) {
            Matcher matcher = HEADER.matcher(line);
            if (matcher.matches() || line.equals("=== end")) {
                if (key != null)
                    known.put(key, new Entry(header, description.toString().stripTrailing(), code.toString().strip()));
                key = matcher.matches() ? matcher.group(1) : null;
                header = line;
                description.setLength(0);
                code.setLength(0);
            } else if (line.startsWith(">") && code.isEmpty()) {
                description.append(line).append("\n");
            } else {
                code.append(line).append("\n");
            }
        }
    }
}
