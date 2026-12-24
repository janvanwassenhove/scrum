package scrum.expression.operator;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import scrum.exception.ImpedimentCode;
import scrum.exception.ScrumRuntimeException;
import scrum.expression.Expression;

@RequiredArgsConstructor
@Getter
public abstract class BinaryOperatorExpression implements OperatorExpression {
    private final Expression left;
    private final Expression right;
    
    /** The same operator on other values. */
    @SneakyThrows
    public BinaryOperatorExpression on(Expression left, Expression right) {
        return getClass().getConstructor(Expression.class, Expression.class).newInstance(left, right);
    }

    /**
     * Build a Scrum-style runtime exception with current execution context.
     */
    protected ScrumRuntimeException buildRuntimeException(String message, ImpedimentCode code, Throwable cause) {
        return ScrumRuntimeException.of(code, message, cause);
    }
}

