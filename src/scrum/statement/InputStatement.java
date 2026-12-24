package scrum.statement;

import scrum.context.MemoryContext;
import scrum.context.Rehearsal;
import scrum.exception.ImpedimentCode;
import scrum.exception.ScrumRuntimeException;
import scrum.expression.value.LogicalValue;
import scrum.expression.value.NumericValue;
import scrum.expression.value.TextValue;
import scrum.expression.value.Value;
import scrum.token.TokenType;

import java.math.BigDecimal;
import java.util.NoSuchElementException;
import java.util.function.Supplier;

public record InputStatement(String name, Supplier<String> consoleSupplier) implements Statement {
    @Override
    public void execute() {
        System.out.printf("Enter \"%s\" >>> ", name.replace("_", " "));
        String line;
        try {
            if (Rehearsal.current() != null) {
                line = Rehearsal.current().answer(name);
                System.out.println(line);
            } else {
                line = consoleSupplier.get();
            }
        } catch (NoSuchElementException noMoreInput) {
            throw ScrumRuntimeException.of(ImpedimentCode.SCRUM_RUNTIME_NAME_001, "ASK got no answer: there is no more input");
        }

        Value<?> value;
        if (line.matches(TokenType.Numeric.getRegex())) {
            value = NumericValue.of(new BigDecimal(line));
        } else if (line.matches(TokenType.Logical.getRegex())) {
            value = new LogicalValue(Boolean.valueOf(line));
        } else {
            value = new TextValue(line);
        }

        MemoryContext.getScope().set(name, value);
    }
}
