package scrum.statement.loop;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import scrum.exception.ExecutionException;
import scrum.expression.Expression;
import scrum.expression.value.LogicalValue;
import scrum.expression.value.Value;

@RequiredArgsConstructor
@Getter
public class WhileLoopStatement extends AbstractLoopStatement {
    private final Expression hasNext;

    @Override
    protected void init() {
    }

    @Override
    protected boolean hasNext() {
        Value<?> value = hasNext.evaluate();
        if (!(value instanceof LogicalValue))
            throw new ExecutionException(String.format("A condition has to be true or false, but this one is `%s`", value));
        return ((LogicalValue) value).getValue();
    }

    @Override
    protected void preIncrement() {
    }

    @Override
    protected void postIncrement() {
    }
}
