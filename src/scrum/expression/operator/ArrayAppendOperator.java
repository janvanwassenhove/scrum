package scrum.expression.operator;

import scrum.context.Rehearsal;
import scrum.exception.ExecutionException;
import scrum.expression.Expression;
import scrum.expression.value.ArrayValue;
import scrum.expression.value.Value;

public class ArrayAppendOperator extends BinaryOperatorExpression {
    public ArrayAppendOperator(Expression left, Expression right) {
        super(left, right);
    }

    @Override
    public Value<?> evaluate() {
        Value<?> left = getLeft().evaluate();
        if (!(left instanceof ArrayValue)) {
            throw new ExecutionException("ADDING only works on a backlog, but this is `" + left + "`");
        } else {
            Value<?> right = getRight().evaluate();
            Rehearsal.checkSize(((ArrayValue) left).getValue().size() + 1);
            ((ArrayValue) left).appendValue(right);
        }
        return getLeft().evaluate();
    }
}
