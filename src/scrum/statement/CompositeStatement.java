package scrum.statement;

import lombok.Getter;
import scrum.context.Rehearsal;
import scrum.context.ReturnContext;
import scrum.exception.ScrumRuntimeException;

import java.util.ArrayList;
import java.util.List;

@Getter
public class CompositeStatement implements Statement {
    private final List<Statement> statements2Execute = new ArrayList<>();
    private final List<Integer> lines = new ArrayList<>();

    public void addStatement(Statement statement) {
        addStatement(statement, -1);
    }

    public void addStatement(Statement statement, int line) {
        if (statement != null) {
            statements2Execute.add(statement);
            lines.add(line);
        }
    }

    /** Execute one statement; a failure becomes an impediment that knows the line. */
    protected void execute(int index) {
        try {
            Rehearsal.step();
            statements2Execute.get(index).execute();
        } catch (RuntimeException failure) {
            throw ScrumRuntimeException.at(lines.get(index), failure);
        }
    }

    @Override
    public void execute() {
        for (int i = 0; i < statements2Execute.size(); i++) {
            execute(i);

            //stop the execution in case ReturnStatement has been invoked
            if (ReturnContext.getScope().isInvoked())
                return;
        }
    }
}
