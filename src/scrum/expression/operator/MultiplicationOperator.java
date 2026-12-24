package scrum.expression.operator;

import scrum.context.Rehearsal;
import scrum.exception.ExecutionException;
import scrum.expression.Expression;
import scrum.expression.value.NumericValue;
import scrum.expression.value.TextValue;
import scrum.expression.value.Value;

import static scrum.expression.value.NullValue.NULL_INSTANCE;

public class MultiplicationOperator extends BinaryOperatorExpression {
    public MultiplicationOperator(Expression left, Expression right) {
        super(left, right);
    }

    @Override
    public Value<?> evaluate() {
        Value<?> left = getLeft().evaluate();
        Value<?> right = getRight().evaluate();
        if (left == NULL_INSTANCE || right == NULL_INSTANCE) {
            throw new ExecutionException(String.format("Unable to perform multiplication for NULL values `%s`, '%s'", left, right));
        } else if (left instanceof NumericValue a && right instanceof NumericValue b) {
            return a.times(b);
        } else if (left instanceof NumericValue) {
            return repeat(right, (NumericValue) left);
        } else if (right instanceof NumericValue) {
            return repeat(left, (NumericValue) right);
        } else {
            throw new ExecutionException(String.format("Unable to multiply non numeric values `%s` and `%s`", left, right));
        }
    }

    private static TextValue repeat(Value<?> text, NumericValue times) {
        if (times.getValue() < 0 || times.getValue() % 1 != 0)
            throw new ExecutionException("A text can be repeated a whole number of times, but this is `" + times + "`");
        Rehearsal.checkSize(text.toString().length() * times.getValue());
        return new TextValue(text.toString().repeat(times.getValue().intValue()));
    }
}
