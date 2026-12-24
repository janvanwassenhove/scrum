package scrum.expression.operator;

import scrum.exception.ExecutionException;
import scrum.exception.ImpedimentCode;
import scrum.expression.AssignExpression;
import scrum.expression.Expression;
import scrum.expression.FunctionExpression;
import scrum.expression.VariableExpression;
import scrum.expression.value.ClassValue;
import scrum.expression.value.ThisValue;
import scrum.expression.value.Value;

public class ClassPropertyOperator extends BinaryOperatorExpression implements AssignExpression {
    public ClassPropertyOperator(Expression left, Expression right) {
        super(left, right);
    }

    @Override
    public Value<?> evaluate() {
        Value<?> left = getLeft().evaluate();

        // access class's property via this instance
        // this :: class_argument
        if (left instanceof ThisValue) {
            left = ((ThisValue) left).getValue();
        }

        if (left instanceof ClassValue) {
            if (getRight() instanceof VariableExpression) {
                // access class's property
                // new ClassInstance[] :: class_argument
                String property = ((VariableExpression) getRight()).getName();
                if (((ClassValue) left).getMemoryScope().getLocal(property) == null)
                    throw buildRuntimeException("EPIC " + ((ClassValue) left).getValue().getName() + " has no value for `" + property + "`",
                            ImpedimentCode.SCRUM_RUNTIME_PROPERTY_001, null);
                return ((ClassValue) left).getValue(property);
            } else if (getRight() instanceof FunctionExpression) {
                // execute class's function
                // new ClassInstance[] :: class_function []
                return ((FunctionExpression) getRight()).evaluate((ClassValue) left);
            }
        }

        throw notAnEpic(left);
    }

    @Override
    public void assign(Value<?> value) {
        Value<?> left = getLeft().evaluate();

        // access class's property via this instance
        // this :: class_argument
        if (left instanceof ThisValue) {
            left = ((ThisValue) left).getValue();
        }

        if (left instanceof ClassValue && getRight() instanceof VariableExpression) {
            String propertyName = ((VariableExpression) getRight()).getName();
            ((ClassValue) left).setValue(propertyName, value);
        } else {
            throw notAnEpic(left);
        }
    }

    private RuntimeException notAnEpic(Value<?> left) {
        return new ExecutionException("`::` needs an EPIC on its left, made with NEW, but this is `" + left + "`");
    }
}
