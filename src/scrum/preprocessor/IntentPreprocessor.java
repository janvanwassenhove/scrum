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
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    public IntentPreprocessor(List<LLMProvider> team) {
        this.team = new ArrayList<>(team);
    }

    public static boolean hasIntents(String source) {
        return countIntents(source) > 0;
    }

    /** Refine a program with the team that its #TEAM line and the user's settings select. */
    public static String refineWithConfiguredTeam(String source) throws IntentPreprocessorException {
        if (!hasIntents(source)) {
            return source;
        }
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
        return new IntentPreprocessor(ready).refine(source);
    }

    /** Replace every #INTENT block in the source with generated code. */
    public String refine(String source) throws IntentPreprocessorException {
        int total = countIntents(source);
        int current = 0;
        StringBuilder refined = new StringBuilder();
        Matcher matcher = DIRECTIVES.matcher(source);
        while (matcher.find()) {
            String intent = matcher.group("intent");
            if (intent == null) {
                continue; // stays in the source as it is
            }
            int lineStart = source.lastIndexOf('\n', matcher.start()) + 1;
            String indent = source.substring(lineStart, matcher.start());
            String code = intent.isBlank() ? "" : generate(intent.strip(), "intent " + ++current + " of " + total);
            matcher.appendReplacement(refined, Matcher.quoteReplacement(
                    indent.isBlank() ? code.replace("\n", "\n" + indent) : code));
        }
        return matcher.appendTail(refined).toString();
    }

    private String generate(String intent, String label) throws IntentPreprocessorException {
        String prompt = buildPrompt(intent);
        StringBuilder failures = new StringBuilder();
        for (LLMProvider provider : List.copyOf(team)) {
            System.err.println("Refining " + label + " with " + provider.getProviderName() + "...");
            String feedback = "";
            try {
                for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
                    String code = clean(provider.generate(prompt + feedback));
                    Optional<String> problem = findProblem(code);
                    if (problem.isEmpty()) {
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
        try (var template = IntentPreprocessor.class.getResourceAsStream("/scrum/intent-prompt.md")) {
            return new String(template.readAllBytes(), StandardCharsets.UTF_8)
                    .replace("{{today}}", LocalDate.now().toString())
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
                        && List.of("EPIC", "USER STORY", "END OF STORY", "END OF EPIC", "#INTENT").contains(token.getValue())) {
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

    private static int countIntents(String source) {
        return (int) DIRECTIVES.matcher(source).results()
                .filter(match -> match.group("intent") != null && !match.group("intent").isBlank()).count();
    }

    static String teamOf(String source) {
        return DIRECTIVES.matcher(source).results().map(match -> match.group("team"))
                .filter(team -> team != null).findFirst().orElse(null);
    }
}
