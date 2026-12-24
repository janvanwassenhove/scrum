package scrum;

import lombok.Setter;
import lombok.SneakyThrows;
import scrum.context.ExecutionContext;
import scrum.context.MemoryContext;
import scrum.context.MemoryScope;
import scrum.context.Rehearsal;
import scrum.context.ReturnContext;
import scrum.context.definition.DefinitionContext;
import scrum.context.definition.DefinitionScope;
import scrum.exception.ScrumRuntimeException;
import scrum.exception.SyntaxException;
import scrum.exception.TokenException;
import scrum.preprocessor.IntentMemory;
import scrum.preprocessor.IntentPreprocessor;
import scrum.statement.AcceptanceCriteria;
import scrum.statement.CompositeStatement;

import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public class ScrumLanguage {

    /** Behind the file name when line numbers are those of the program with generated code in it. */
    static final String REFINED = " (with the intents refined)";
    /** Room for stories that call themselves; only what is used takes memory. */
    private static final long STACK_SIZE = 512L * 1024 * 1024;

    /** Ask the AI again, also for an #INTENT that already has code. */
    @Setter
    private boolean fresh;

    /** Run a program. */
    public void execute(Path path) {
        String original = read(path);
        // From here on the program contains no AI: every #INTENT has become ordinary SCRUM code.
        String source = refine(path);
        onSprintThread(() -> withProgram(nameOf(path, original, source), source, program -> {
            sayWhenNothingRuns(program);
            program.main().execute();
        }));
    }

    /** Run a program in the rehearsal room. */
    public void rehearse(Path path, Rehearsal rehearsal) {
        String original = read(path);
        String source = refine(path);
        onSprintThread(() -> withProgram(nameOf(path, original, source), source,
                program -> {
                    sayWhenNothingRuns(program);
                    rehearsal.run(program.main()::execute);
                }));
    }

    /** What happened to one of the ACCEPTANCE CRITERIA. The impediment is null when they are met. */
    public record Result(String name, ScrumRuntimeException impediment) {
    }

    /** Check every ACCEPTANCE CRITERIA. The lines outside them do not run. */
    public List<Result> test(Path path, long maxSteps, Duration maxTime) {
        String original = read(path);
        String source = refine(path);
        List<Result> results = new ArrayList<>();
        onSprintThread(() -> withProgram(nameOf(path, original, source), source, program -> {
            for (AcceptanceCriteria criteria : program.definitions().getCriteria()) {
                ReturnContext.reset();
                MemoryContext.pushScope(new MemoryScope(null));
                PrintStream console = System.out;
                System.setOut(new PrintStream(OutputStream.nullOutputStream()));
                try {
                    new Rehearsal(maxSteps, maxTime).run(criteria::execute);
                    results.add(new Result(criteria.getName(), null));
                } catch (ScrumRuntimeException impediment) {
                    results.add(new Result(criteria.getName(), impediment));
                } finally {
                    System.setOut(console);
                    MemoryContext.endScope();
                }
            }
        }));
        return results;
    }

    /** Check a program without running it or asking an AI provider. */
    public void validate(Path path) {
        String source = read(path);
        String refined = IntentPreprocessor.refineFromMemory(source, IntentMemory.of(path));
        withProgram(nameOf(path, source, refined), refined, program -> { });
    }

    /** The program with every #INTENT replaced by generated SCRUM code. */
    @SneakyThrows
    public String refine(Path path) {
        return IntentPreprocessor.refineWithConfiguredTeam(read(path), IntentMemory.of(path), fresh);
    }

    private record Program(CompositeStatement main, DefinitionScope definitions) {
    }

    /** Read and check a program, and do something with it. */
    private static void withProgram(String name, String source, Consumer<Program> action) {
        DefinitionScope definitions = new DefinitionScope(null);
        ExecutionContext.initialize(name, source);
        DefinitionContext.pushScope(definitions);
        MemoryContext.pushScope(new MemoryScope(null));
        ReturnContext.reset();
        try {
            CompositeStatement main = parse(name, source);
            new Planning(name, source, definitions, main).check();
            action.accept(new Program(main, definitions));
        } finally {
            DefinitionContext.endScope();
            MemoryContext.endScope();
            ExecutionContext.clear();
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

    @SneakyThrows
    private static void onSprintThread(Runnable work) {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread sprint = new Thread(null, () -> {
            try {
                work.run();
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

    private static void sayWhenNothingRuns(Program program) {
        if (program.main().getStatements2Execute().isEmpty())
            System.err.println(nothingToRun(program.definitions()));
    }

    private static String nothingToRun(DefinitionScope definitions) {
        String example = definitions.getLocalClasses().stream().findFirst().map(epic -> {
            String make = "work IS NEW " + epic.getName() + using(epic.getArguments());
            return epic.getDefinitionScope().getLocalFunctions().stream().findFirst()
                    .map(story -> make + "\n    work::" + story.getName() + " USING [" + answers(story.getArguments()) + "]").orElse(make);
        }).or(() -> definitions.getLocalFunctions().stream().findFirst()
                .map(story -> story.getName() + " USING [" + answers(story.getArguments()) + "]")).orElse(null);
        return "There is nothing to run: this program " + (example == null ? "has no statements."
                : "describes its work, but never starts it. Add for example:\n\n    " + example);
    }

    private static String using(List<String> arguments) {
        return arguments.isEmpty() ? "" : " USING [" + answers(arguments) + "]";
    }

    private static String answers(List<String> arguments) {
        return arguments.isEmpty() ? "" : " " + String.join(", ", arguments) + " ";
    }

    private static String nameOf(Path path, String original, String refined) {
        return path.getFileName() + (refined.equals(original) ? "" : REFINED);
    }

    @SneakyThrows
    private static String read(Path path) {
        return Files.readString(path);
    }
}
