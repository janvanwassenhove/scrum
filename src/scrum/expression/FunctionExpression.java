package scrum.expression;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import scrum.context.ClassInstanceContext;
import scrum.context.ExecutionContext;
import scrum.context.MemoryContext;
import scrum.context.MemoryScope;
import scrum.context.Rehearsal;
import scrum.context.ReturnContext;
import scrum.context.definition.ClassDefinition;
import scrum.context.definition.DefinitionContext;
import scrum.context.definition.DefinitionScope;
import scrum.context.definition.FunctionDefinition;
import scrum.exception.ImpedimentCode;
import scrum.exception.ScrumRuntimeException;
import scrum.expression.value.ClassValue;
import scrum.expression.value.NullValue;
import scrum.expression.value.Value;
import scrum.statement.FunctionStatement;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@RequiredArgsConstructor
@Getter
public class FunctionExpression implements Expression {
    /** Deep enough for real recursion; the thread in ScrumLanguage has room for it. */
    private static final int MAX_DEPTH = 10_000;
    private static int depth;

    private final String name;
    private final List<Expression> argumentExpressions;

    @Override
    public Value<?> evaluate() {
        //initialize function arguments
        List<Value<?>> values = argumentExpressions.stream().map(Expression::evaluate).collect(Collectors.toList());
        return evaluate(values);
    }

    /**
     * Evaluate class's function
     *
     * @param classValue instance of class where the function is placed in
     */
    public Value<?> evaluate(ClassValue classValue) {
        //initialize function arguments
        List<Value<?>> values = argumentExpressions.stream().map(Expression::evaluate).collect(Collectors.toList());

        //get definition and memory scopes from class definition
        ClassDefinition classDefinition = classValue.getValue();
        DefinitionScope classDefinitionScope = classDefinition.getDefinitionScope();
        MemoryScope memoryScope = classValue.getMemoryScope();

        //set class's definition and memory scopes
        DefinitionContext.pushScope(classDefinitionScope);
        MemoryContext.pushScope(memoryScope);
        ClassInstanceContext.pushValue(classValue);
        String epic = ExecutionContext.getEpicName();
        ExecutionContext.setEpicName(classDefinition.getName());

        try {
            //proceed function
            FunctionDefinition story = classDefinitionScope.findLocalFunction(name)
                    .orElseThrow(() -> ScrumRuntimeException.of(ImpedimentCode.SCRUM_RUNTIME_NAME_001,
                            "EPIC " + classDefinition.getName() + " has no USER STORY " + name));
            return run(story, values);
        } finally {
            DefinitionContext.endScope();
            MemoryContext.endScope();
            ClassInstanceContext.popValue();
            ExecutionContext.setEpicName(epic);
        }
    }

    private Value<?> evaluate(List<Value<?>> values) {
        return run(DefinitionContext.getScope().getFunction(name), values);
    }

    private Value<?> run(FunctionDefinition definition, List<Value<?>> values) {
        FunctionStatement statement = definition.getStatement();
        checkAnswers("USER STORY", name, definition.getArguments(), values.size());
        // A story sees what it gets after USING, its own names, and what its EPIC shares.
        ClassValue epic = definition.getEpic() == null ? null : ClassInstanceContext.getValue();
        if (definition.getEpic() != null && (epic == null || epic.getValue() != definition.getEpic()))
            throw ScrumRuntimeException.of(ImpedimentCode.SCRUM_RUNTIME_LINK_001, "USER STORY " + name + " belongs to EPIC "
                    + definition.getEpic().getName() + ". Run it with a NEW " + definition.getEpic().getName() + " and `::`");

        if (depth >= MAX_DEPTH)
            throw ScrumRuntimeException.of(ImpedimentCode.SCRUM_RUNTIME_RECURSION_001,
                    "USER STORY \"" + name + "\" keeps calling itself. Add an IF that makes it stop.");

        //set new memory scope
        MemoryContext.pushScope(new MemoryScope(epic == null ? null : epic.getMemoryScope()));
        ClassInstanceContext.pushValue(epic);
        DefinitionContext.pushScope(definition.getDefinitionScope());
        
        // Track USER STORY context
        String caller = ExecutionContext.getStoryName();
        String callingEpic = ExecutionContext.getEpicName();
        ExecutionContext.setStoryName(definition.getName());
        ExecutionContext.setEpicName(definition.getEpic() == null ? null : definition.getEpic().getName());
        depth++;
        Rehearsal.storyStarts(definition.getName());

        try {
            //initialize function arguments
            IntStream.range(0, definition.getArguments().size()).boxed()
                    .forEach(i -> MemoryContext.getScope()
                            .setLocal(definition.getArguments().get(i), values.get(i)));

            //execute function body
            statement.execute();

            //obtain function result
            Value<?> result = ReturnContext.getScope().getResult();
            return result == null ? NullValue.NULL_INSTANCE : result;
        } finally {
            // release function memory and return context
            MemoryContext.endScope();
            ClassInstanceContext.popValue();
            DefinitionContext.endScope();
            ReturnContext.reset();
            ExecutionContext.setStoryName(caller);
            ExecutionContext.setEpicName(callingEpic);
            depth--;
        }
    }

    /** An impediment unless a story or epic gets exactly what it asks for. */
    static void checkAnswers(String kind, String name, List<String> asked, int given) {
        String problem = answersProblem(kind, name, asked, given);
        if (problem != null)
            throw ScrumRuntimeException.of(ImpedimentCode.SCRUM_RUNTIME_LINK_001, problem);
    }

    public static String answersProblem(String kind, String name, List<String> asked, int given) {
        if (asked.size() == given)
            return null;
        return kind + " " + name + " asks for " + (asked.isEmpty() ? "nothing" : asked.size() + ": " + String.join(", ", asked))
                + ". It gets " + given;
    }
}
