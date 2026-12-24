package scrum.statement;

import scrum.context.Rehearsal;
import scrum.expression.Expression;

/** GIVEN ANSWER age IS 30: what ASK age will get. */
public record AnswerStatement(String name, Expression expression) implements Statement {
    @Override
    public void execute() {
        Rehearsal.current().prepareAnswer(name, expression.evaluate().toString());
    }
}
