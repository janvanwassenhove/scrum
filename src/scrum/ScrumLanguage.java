package scrum;

import lombok.SneakyThrows;
import scrum.context.ExecutionContext;
import scrum.context.MemoryContext;
import scrum.context.definition.DefinitionContext;
import scrum.preprocessor.IntentPreprocessor;
import scrum.statement.CompositeStatement;

import java.nio.file.Files;
import java.nio.file.Path;

public class ScrumLanguage {

    @SneakyThrows
    public void execute(Path path) {
        // From here on the program contains no AI: every #INTENT has become ordinary SCRUM code.
        String source = IntentPreprocessor.refineWithConfiguredTeam(Files.readString(path));

        ExecutionContext.initialize(path.getFileName().toString(), source);
        DefinitionContext.pushScope(DefinitionContext.newScope());
        MemoryContext.pushScope(MemoryContext.newScope());
        try {
            CompositeStatement statement = new CompositeStatement();
            StatementParser.parse(new LexicalParser(source).parse(), statement);
            statement.execute();
        } finally {
            DefinitionContext.endScope();
            MemoryContext.endScope();
            ExecutionContext.clear();
        }
    }

    /** Check the syntax of a program without running it or asking an AI provider. */
    @SneakyThrows
    public void validate(Path path) {
        String source = Files.readString(path);
        ExecutionContext.initialize(path.getFileName().toString(), source);
        DefinitionContext.pushScope(DefinitionContext.newScope());
        try {
            StatementParser.parseProgram(new LexicalParser(source).parse(), new CompositeStatement());
        } finally {
            DefinitionContext.endScope();
            ExecutionContext.clear();
        }
    }

    /** The program with every #INTENT replaced by generated SCRUM code. */
    @SneakyThrows
    public String refine(Path path) {
        return IntentPreprocessor.refineWithConfiguredTeam(Files.readString(path));
    }
}
