package scrum;

import lombok.SneakyThrows;
import scrum.context.ExecutionContext;
import scrum.context.MemoryContext;
import scrum.context.definition.DefinitionContext;
import scrum.exception.SyntaxException;
import scrum.exception.TokenException;
import scrum.preprocessor.IntentPreprocessor;
import scrum.statement.CompositeStatement;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

public class ScrumLanguage {

    /** Room for stories that call themselves; only what is used takes memory. */
    private static final long STACK_SIZE = 512L * 1024 * 1024;

    @SneakyThrows
    public void execute(Path path) {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread sprint = new Thread(null, () -> {
            try {
                run(path);
            } catch (Throwable problem) {
                failure.set(problem);
            }
        }, "scrum", STACK_SIZE);
        sprint.start();
        sprint.join();
        if (failure.get() != null) {
            throw failure.get();
        }
    }

    @SneakyThrows
    private void run(Path path) {
        String original = Files.readString(path);
        // From here on the program contains no AI: every #INTENT has become ordinary SCRUM code.
        String source = IntentPreprocessor.refineWithConfiguredTeam(original);
        String name = path.getFileName() + (source.equals(original) ? "" : " (with the intents refined)");

        ExecutionContext.initialize(name, source);
        DefinitionContext.pushScope(DefinitionContext.newScope());
        MemoryContext.pushScope(MemoryContext.newScope());
        try {
            parse(name, source).execute();
        } finally {
            DefinitionContext.endScope();
            MemoryContext.endScope();
            ExecutionContext.clear();
        }
    }

    /** Check the syntax of a program without running it or asking an AI provider. */
    @SneakyThrows
    public void validate(Path path) {
        DefinitionContext.pushScope(DefinitionContext.newScope());
        try {
            parse(path.getFileName().toString(), Files.readString(path));
        } finally {
            DefinitionContext.endScope();
        }
    }

    private static CompositeStatement parse(String name, String source) {
        CompositeStatement program = new CompositeStatement();
        try {
            StatementParser.parseProgram(new LexicalParser(source).parse(), program);
        } catch (SyntaxException ex) {
            throw ex.in(name, source);
        } catch (TokenException ex) {
            throw ex.in(name, source);
        }
        return program;
    }

    /** The program with every #INTENT replaced by generated SCRUM code. */
    @SneakyThrows
    public String refine(Path path) {
        return IntentPreprocessor.refineWithConfiguredTeam(Files.readString(path));
    }
}
