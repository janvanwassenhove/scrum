package scrum.expression.operator;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import scrum.exception.ImpedimentCode;
import scrum.exception.ScrumRuntimeException;
import scrum.expression.Expression;

@RequiredArgsConstructor
@Getter
public abstract class BinaryOperatorExpression implements OperatorExpression {
    private final Expression left;
    private final Expression right;
    
    /**
     * Build a Scrum-style runtime exception with current execution context.
     */
    protected ScrumRuntimeException buildRuntimeException(String message, ImpedimentCode code, Throwable cause) {
        return ScrumRuntimeException.of(code, message, cause);
    }
}

