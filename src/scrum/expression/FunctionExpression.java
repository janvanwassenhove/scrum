package scrum.expression;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import scrum.context.ClassInstanceContext;
import scrum.context.ExecutionContext;
import scrum.context.MemoryContext;
import scrum.context.MemoryScope;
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
            return evaluate(values);
        } finally {
            DefinitionContext.endScope();
            MemoryContext.endScope();
            ClassInstanceContext.popValue();
            ExecutionContext.setEpicName(epic);
        }
    }

    private Value<?> evaluate(List<Value<?>> values) {
        //get function's definition and statement
        FunctionDefinition definition = DefinitionContext.getScope().getFunction(name);
        FunctionStatement statement = definition.getStatement();

        if (depth >= MAX_DEPTH)
            throw ScrumRuntimeException.of(ImpedimentCode.SCRUM_RUNTIME_RECURSION_001,
                    "USER STORY \"" + name + "\" keeps calling itself. Add an IF that makes it stop.");

        //set new memory scope
        MemoryContext.pushScope(MemoryContext.newScope());
        
        // Track USER STORY context
        String caller = ExecutionContext.getStoryName();
        ExecutionContext.setStoryName(definition.getName());
        depth++;

        try {
            //initialize function arguments
            IntStream.range(0, definition.getArguments().size()).boxed()
                    .forEach(i -> MemoryContext.getScope()
                            .setLocal(definition.getArguments().get(i), values.size() > i ? values.get(i) : NullValue.NULL_INSTANCE));

            //execute function body
            statement.execute();

            //obtain function result
            return ReturnContext.getScope().getResult();
        } finally {
            // release function memory and return context
            MemoryContext.endScope();
            ReturnContext.reset();
            ExecutionContext.setStoryName(caller);
            depth--;
        }
    }
}
