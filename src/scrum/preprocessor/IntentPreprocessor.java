package scrum.preprocessor;

import scrum.LexicalParser;
import scrum.StatementParser;
import scrum.context.definition.DefinitionContext;
import scrum.exception.SyntaxException;
import scrum.exception.TokenException;
import scrum.preprocessor.llm.LLMException;
import scrum.preprocessor.llm.LLMProvider;
import scrum.preprocessor.llm.Team;
import scrum.statement.CompositeStatement;
import scrum.token.Token;
import scrum.token.TokenType;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Backlog refinement: replaces every #INTENT block in a program's source with SCRUM code written by the team.
 * The result is an ordinary SCRUM program without any AI in it.
 */
public class IntentPreprocessor {

    private static final int MAX_ATTEMPTS = 3;

    /** Comments and texts are matched too, so that a mention of #INTENT inside them is left alone. */
    private static final Pattern DIRECTIVES = Pattern.compile(
            "#REVIEW[^\\n]*|#SPRINTGOAL[^\\n]*|\"[^\"]*\"|#TEAM(?<team>[^\\r\\n]*)|#INTENT(?<intent>(?s:.*?))#END INTENT");
    private static final Pattern FENCE = Pattern.compile("(?s)```[a-zA-Z]*[ \\t]*\\R(.*?)```");
    private static final Pattern WRAPPED_IN_STORY =
            Pattern.compile("(?s)USER STORY\\s+\"[^\"]*\"[ \\t]*\\R(.*?)\\R?[ \\t]*END OF STORY\\b.*");

    private final List<LLMProvider> team;

    /** Null when nothing is remembered. */
    private final IntentMemory memory;
    /** Also give the provider the code around the intent. */
    private final boolean withContext;

    public IntentPreprocessor(List<LLMProvider> team) {
        this(team, null, false);
    }

    IntentPreprocessor(List<LLMProvider> team, IntentMemory memory, boolean withContext) {
        this.team = new ArrayList<>(team);
        this.memory = memory;
        this.withContext = withContext;
    }

    public static boolean hasIntents(String source) {
        return intents(source).findAny().isPresent();
    }

    /** Refine a program with the team that its #TEAM line and the user's settings select. */
    public static String refineWithConfiguredTeam(String source) throws IntentPreprocessorException {
        return refineWithConfiguredTeam(source, null, false);
    }

    /**
     * Refine a program, and only ask the team for intents without remembered code.
     *
     * @param fresh ask for every intent, also when there is code for it
     */
    public static String refineWithConfiguredTeam(String source, IntentMemory memory, boolean fresh)
            throws IntentPreprocessorException {
        if (!hasIntents(source)) {
            return source;
        }
        boolean withContext;
        try {
            withContext = new Team().sharesContext();
        } catch (IllegalArgumentException e) {
            throw new IntentPreprocessorException(e.getMessage(), e);
        }
        if (memory != null && !fresh && intents(source).allMatch(match -> memory.recall(keyOf(source, match, withContext)).isPresent())) {
            return new IntentPreprocessor(List.of(), memory, withContext).refine(source);
        }
        return new IntentPreprocessor(readyTeam(source), memory, withContext).refine(source, fresh);
    }

    /** Fill in the code that is remembered. Other intents stay as they are, and nobody is asked. */
    public static String refineFromMemory(String source, IntentMemory memory) {
        if (!hasIntents(source)) {
            return source;
        }
        boolean withContext = new Team().sharesContext();
        return replaceIntents(source, match -> memory.recall(keyOf(source, match, withContext)).orElse(match.group()));
    }

    private static List<LLMProvider> readyTeam(String source) throws IntentPreprocessorException {
        List<LLMProvider> ready = new ArrayList<>();
        StringBuilder reasons = new StringBuilder();
        try {
            for (LLMProvider provider : new Team().assemble(teamOf(source))) {
                Optional<String> impediment = provider.impediment();
                if (impediment.isEmpty()) {
                    ready.add(provider);
                } else {
                    reasons.append("\n  - ").append(provider.getProviderName()).append(": ").append(impediment.get());
                }
            }
        } catch (IllegalArgumentException e) {
            throw new IntentPreprocessorException(e.getMessage(), e);
        }
        if (ready.isEmpty()) {
            throw new IntentPreprocessorException("This program has an #INTENT, but nobody on the team is available:"
                    + (reasons.isEmpty() ? " the team is empty" : reasons)
                    + "\nStart Ollama, or pick a provider, for example " + Team.TEAM_ENV + "=claude."
                    + "\nRun 'scrum --team' to see who can help.");
        }
        return ready;
    }

    /** Replace every #INTENT block in the source with generated code. */
    public String refine(String source) throws IntentPreprocessorException {
        return refine(source, false);
    }

    private String refine(String source, boolean fresh) throws IntentPreprocessorException {
        long total = intents(source).count();
        int[] current = {0};
        boolean[] asked = {false};
        Set<String> written = new HashSet<>(); // the same intent twice in one program is one question
        boolean complete = false;
        try {
            String refined = replaceIntents(source, match -> {
                String intent = match.group("intent");
                if (intent.isBlank()) {
                    return "";
                }
                current[0]++;
                String key = keyOf(source, match, withContext);
                if (memory != null && (!fresh || written.contains(key))) {
                    Optional<String> remembered = memory.recall(key);
                    if (remembered.isPresent()) {
                        return remembered.get();
                    }
                }
                String code = generate(intent.strip(), withContext ? contextOf(source, match) : "",
                        "intent " + current[0] + " of " + total, key);
                written.add(key);
                asked[0] = true;
                return code;
            });
            complete = true;
            return refined;
        } finally {
            if (memory != null && asked[0]) {
                memory.save(complete);
            }
        }
    }

    private interface Refinement<E extends Exception> {
        String codeFor(MatchResult intent) throws E;
    }

    private static <E extends Exception> String replaceIntents(String source, Refinement<E> refinement) throws E {
        StringBuilder refined = new StringBuilder();
        Matcher matcher = DIRECTIVES.matcher(source);
        while (matcher.find()) {
            if (matcher.group("intent") == null) {
                continue; // stays in the source as it is
            }
            String code = refinement.codeFor(matcher.toMatchResult());
            int lineStart = source.lastIndexOf('\n', matcher.start()) + 1;
            String indent = source.substring(lineStart, matcher.start());
            boolean kept = code.equals(matcher.group());
            matcher.appendReplacement(refined, Matcher.quoteReplacement(
                    indent.isBlank() && !kept ? code.replace("\n", "\n" + indent) : code));
        }
        return matcher.appendTail(refined).toString();
    }

    private static String keyOf(String source, MatchResult match, boolean withContext) {
        return IntentMemory.key(match.group("intent"), withContext ? contextOf(source, match) : "");
    }

    /** The story around an intent, or the whole program when it is not in a story, with a mark where the code goes. */
    static String contextOf(String source, MatchResult match) {
        String before = source.substring(0, match.start());
        String after = source.substring(match.end());
        int story = before.lastIndexOf("USER STORY \"");
        int end = after.indexOf("END OF STORY");
        if (story >= 0 && before.indexOf("END OF STORY", story) < 0 && end >= 0) {
            before = before.substring(story);
            after = after.substring(0, end) + "END OF STORY";
        }
        return (before + "<<HERE>>" + after).replace("\r\n", "\n").strip();
    }

    private static Stream<MatchResult> intents(String source) {
        return DIRECTIVES.matcher(source).results()
                .filter(match -> match.group("intent") != null && !match.group("intent").isBlank());
    }

    private String generate(String intent, String context, String label, String key) throws IntentPreprocessorException {
        String prompt = buildPrompt(intent, context);
        StringBuilder failures = new StringBuilder();
        for (LLMProvider provider : List.copyOf(team)) {
            System.err.println("Refining " + label + " with " + provider.getProviderName() + "...");
            String feedback = "";
            try {
                for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
                    String code = clean(provider.generate(prompt + feedback));
                    Optional<String> problem = findProblem(code);
                    if (problem.isEmpty()) {
                        if (memory != null) {
                            memory.remember(key, provider.getProviderName(), intent, code);
                        }
                        return code;
                    }
                    feedback = "\n\nYour previous answer was not valid SCRUM.\nAnswer:\n" + code
                            + "\nProblem: " + problem.get() + "\nAnswer again with corrected statements only.";
                    if (attempt == MAX_ATTEMPTS) {
                        failures.append("\n  - ").append(provider.getProviderName())
                                .append(": no valid SCRUM after ").append(MAX_ATTEMPTS)
                                .append(" attempts (").append(problem.get()).append(")");
                    }
                }
            } catch (LLMException e) {
                failures.append("\n  - ").append(e.getMessage());
                System.err.println("  " + e.getMessage());
                team.remove(provider); // do not wait for it again for the next intent
            }
        }
        throw new IntentPreprocessorException("Nobody on the team could refine " + label + ":\n    "
                + intent.lines().findFirst().orElse("") + (failures.isEmpty() ? "\n  - nobody is left on the team" : failures));
    }

    static String buildPrompt(String intent) {
        return buildPrompt(intent, "");
    }

    static String buildPrompt(String intent, String context) {
        try (var template = IntentPreprocessor.class.getResourceAsStream("/scrum/intent-prompt.md")) {
            return new String(template.readAllBytes(), StandardCharsets.UTF_8)
                    .replace("{{today}}", LocalDate.now().toString())
                    .replace("{{context}}", context.isEmpty() ? "" : "Your statements replace <<HERE>> in this code. You can use the "
                            + "names that have a value there. Do not repeat the code:\n" + context + "\n\n")
                    .replace("{{intent}}", intent);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Models like to add reasoning, markdown or a USER STORY around the statements. */
    static String clean(String answer) {
        String code = answer.replaceAll("(?s)<think>.*?</think>", "").replace("\r\n", "\n");
        Matcher fence = FENCE.matcher(code);
        if (fence.find()) {
            code = fence.group(1);
        }
        Matcher story = WRAPPED_IN_STORY.matcher(code.strip());
        if (story.matches() && code.indexOf("USER STORY") == code.lastIndexOf("USER STORY")) {
            code = story.group(1);
        }
        return code.stripIndent().strip();
    }

    /** Check the code the way it will be used: as the statements of a story. */
    static Optional<String> findProblem(String code) {
        if (code.isBlank()) {
            return Optional.of("The answer is empty.");
        }
        DefinitionContext.pushScope(DefinitionContext.newScope());
        try {
            List<Token> tokens = new LexicalParser(code).parse();
            for (Token token : tokens) {
                if (token.getType() == TokenType.Keyword
                        && List.of("EPIC", "USER STORY", "END OF STORY", "END OF EPIC", "ACCEPTANCE CRITERIA", "#INTENT").contains(token.getValue())) {
                    return Optional.of("`" + token.getValue() + "` is not allowed here, write statements only.");
                }
            }
            StatementParser.parseProgram(tokens, new CompositeStatement());
            return Optional.empty();
        } catch (SyntaxException e) {
            return Optional.of((e.getLine() > 0 ? "Line " + e.getLine() + ": " : "") + e.getMessage());
        } catch (TokenException e) {
            return Optional.of((e.getLine() > 0 ? "Line " + e.getLine() + ": " : "") + e.getMessage());
        } catch (RuntimeException e) { // the parser does not only throw SyntaxException on malformed code
            return Optional.of(e.getMessage() == null ? "The code is incomplete." : e.getMessage());
        } finally {
            DefinitionContext.endScope();
        }
    }

    static String teamOf(String source) {
        return DIRECTIVES.matcher(source).results().map(match -> match.group("team"))
                .filter(team -> team != null).findFirst().orElse(null);
    }
}
