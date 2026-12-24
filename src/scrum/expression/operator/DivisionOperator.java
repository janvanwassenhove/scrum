package scrum.expression.operator;

import scrum.exception.ImpedimentCode;
import scrum.expression.Expression;
import scrum.expression.value.NumericValue;
import scrum.expression.value.Value;

public class DivisionOperator extends BinaryOperatorExpression {
    public DivisionOperator(Expression left, Expression right) {
        super(left, right);
    }

    @Override
    public Value<?> evaluate() {
        Value<?> left = getLeft().evaluate();
        Value<?> right = getRight().evaluate();
        
        if (left instanceof NumericValue a && right instanceof NumericValue b)
            return a.dividedBy(b);
        throw buildRuntimeException(String.format("Unable to divide non-numeric values `%s` and `%s`", left, right),
                ImpedimentCode.SCRUM_RUNTIME_TYPE_001, null);
    }
}
