package scrum.statement;

import scrum.context.Rehearsal;
import scrum.exception.ExecutionException;
import scrum.exception.ImpedimentCode;
import scrum.exception.ScrumRuntimeException;
import scrum.expression.Expression;
import scrum.expression.operator.*;
import scrum.expression.value.LogicalValue;
import scrum.expression.value.Value;

import java.util.List;

/** THEN total = 121, or THEN SAYS "Hello" when the program has to print something. */
public record ThenStatement(Expression expression, boolean says) implements Statement {
    @Override
    public void execute() {
        if (says) {
            checkSaid(expression.evaluate().toString());
            return;
        }
        // A comparison is taken apart, to show the values when it fails. Nothing is calculated twice.
        if (expression instanceof BinaryOperatorExpression comparison && isComparison(comparison)) {
            Value<?> left = comparison.getLeft().evaluate();
            Value<?> right = comparison.getRight().evaluate();
            check(comparison.on(left, right).evaluate(), "One side is `" + left + "` and the other is `" + right + "`");
        } else {
            check(expression.evaluate(), "The answer is false");
        }
    }

    private static boolean isComparison(Expression expression) {
        return expression instanceof EqualsOperator || expression instanceof NotEqualsOperator
                || expression instanceof LessThanOperator || expression instanceof LessThanOrEqualToOperator
                || expression instanceof GreaterThanOperator || expression instanceof GreaterThanOrEqualToOperator;
    }

    private static void check(Value<?> result, String reason) {
        if (!(result instanceof LogicalValue answer))
            throw new ExecutionException("THEN needs something that is true or false, but this is `" + result + "`");
        if (!answer.getValue())
            throw notMet(reason);
    }

    private static void checkSaid(String expected) {
        List<String> said = Rehearsal.current().getSaid();
        if (said.stream().noneMatch(line -> line.contains(expected)))
            throw notMet(said.isEmpty() ? "Nothing was said" : "What was said: \"" + String.join("\", \"", said) + "\"");
    }

    private static ScrumRuntimeException notMet(String reason) {
        return ScrumRuntimeException.of(ImpedimentCode.SCRUM_ACCEPTANCE_001, reason);
    }
}
