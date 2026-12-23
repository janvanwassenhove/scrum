package scrum.expression.operator;

import scrum.expression.AssignExpression;
import scrum.exception.ExecutionException;
import scrum.exception.ImpedimentCode;
import scrum.expression.Expression;
import scrum.expression.VariableExpression;
import scrum.expression.value.ArrayValue;
import scrum.expression.value.NumericValue;
import scrum.expression.value.Value;

public class ArrayValueOperator extends BinaryOperatorExpression implements AssignExpression {
    public ArrayValueOperator(Expression left, Expression right) {
        super(left, right);
    }

    @Override
    public Value<?> evaluate() {
        ArrayValue backlog = backlog();
        return backlog.getValue(index(backlog));
    }

    @Override
    public void assign(Value<?> value) {
        ArrayValue backlog = backlog();
        backlog.setValue(index(backlog), value);
    }

    private ArrayValue backlog() {
        if (getLeft().evaluate() instanceof ArrayValue backlog)
            return backlog;
        throw new ExecutionException("Only a backlog has items, and " + name() + " is not a backlog");
    }

    private int index(ArrayValue backlog) {
        Value<?> index = getRight().evaluate();
        if (!(index instanceof NumericValue number))
            throw new ExecutionException("The number of an item has to be a number, but this is `" + index + "`");
        int size = backlog.getValue().size();
        if (number.getValue() < 0 || number.getValue() >= size)
            throw buildRuntimeException("There is no item " + number + " in " + name() + ". " + (size == 0 ? "It is empty."
                    : "It has " + size + " item" + (size == 1 ? "" : "s") + " and the first one has number 0."),
                    ImpedimentCode.SCRUM_RUNTIME_ITEM_001, null);
        return number.getValue().intValue();
    }

    private String name() {
        return getLeft() instanceof VariableExpression variable ? "`" + variable.getName() + "`" : "this";
    }
}
