package scrum.expression;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import scrum.context.MemoryContext;
import scrum.context.definition.DefinitionContext;
import scrum.exception.ImpedimentCode;
import scrum.exception.ScrumRuntimeException;
import scrum.expression.value.Value;

@RequiredArgsConstructor
@Getter
public class VariableExpression implements Expression, AssignExpression {
    public static final String HINT = "Give it a value first, with IS or ASK. A name that is first used inside an IF, "
            + "an iteration or a story only exists there.";

    private final String name;

    @Override
    public Value<?> evaluate() {
        if (!MemoryContext.getScope().contains(name))
            throw ScrumRuntimeException.of(ImpedimentCode.SCRUM_RUNTIME_NAME_001, "`" + name + "` has no value here. " + hint());
        return MemoryContext.getScope().get(name);
    }

    private String hint() {
        boolean story = DefinitionContext.getScope().getAllFunctions().stream().anyMatch(f -> f.getName().equals(name));
        return story ? "It is a USER STORY: run it with " + name + " USING []"
                : HINT;
    }

    @Override
    public void assign(Value<?> value) {
        MemoryContext.getScope().set(name, value);
    }
}
