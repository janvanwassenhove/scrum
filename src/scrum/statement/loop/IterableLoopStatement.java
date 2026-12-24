package scrum.statement.loop;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import scrum.context.MemoryContext;
import scrum.exception.ExecutionException;
import scrum.expression.Expression;
import scrum.expression.VariableExpression;
import scrum.expression.value.IterableValue;
import scrum.expression.value.Value;

import java.util.Iterator;

@RequiredArgsConstructor
@Getter
public class IterableLoopStatement extends AbstractLoopStatement {
    private final VariableExpression variableExpression;
    private final Expression iterableExpression;

    private Iterator<Value<?>> iterator;

    @Override
    protected void init() {
        Value<?> value = iterableExpression.evaluate();
        if (!(value instanceof IterableValue))
            throw new ExecutionException(String.format("Only a backlog can be iterated, but this is `%s`", value));
        this.iterator = ((IterableValue<?>) value).iterator();
    }

    @Override
    protected boolean hasNext() {
        return iterator.hasNext();
    }

    @Override
    protected void preIncrement() {
        MemoryContext.getScope().set(variableExpression.getName(), iterator.next());
    }

    @Override
    protected void postIncrement() {
    }
}
