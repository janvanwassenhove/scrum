package scrum;

import org.apache.commons.lang3.StringUtils;
import scrum.context.definition.ApiDefinition;
import scrum.context.definition.ClassDefinition;
import scrum.context.definition.DefinitionScope;
import scrum.context.definition.FunctionDefinition;
import scrum.exception.ImpedimentCode;
import scrum.exception.PlanningException;
import scrum.exception.ScrumRuntimeException;
import scrum.expression.ArrayExpression;
import scrum.expression.ClassExpression;
import scrum.expression.Expression;
import scrum.expression.FunctionExpression;
import scrum.expression.VariableExpression;
import scrum.expression.operator.AssignmentOperator;
import scrum.expression.operator.BinaryOperatorExpression;
import scrum.expression.operator.ClassInstanceOperator;
import scrum.expression.operator.ClassPropertyOperator;
import scrum.expression.operator.UnaryOperatorExpression;
import scrum.expression.value.ThisValue;
import scrum.statement.*;
import scrum.statement.loop.*;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Sprint planning: checks the names, the links between stories and epics, and the number of answers in a whole program
 * before its first line runs. It only reports what goes wrong for sure; the rest is still checked while running.
 */
class Planning {

    private final String fileName;
    private final String[] source;
    private final DefinitionScope program;
    private final CompositeStatement main;

    private final List<ScrumRuntimeException> problems = new ArrayList<>();
    private final List<ClassDefinition> epics = new ArrayList<>();
    /** What the stories of an epic can see: its answers, the names in its body, and properties set with `::`. */
    private final Map<ClassDefinition, Set<String>> shared = new IdentityHashMap<>();
    private final Set<String> properties = new HashSet<>();
    private final Set<String> mainNames = new HashSet<>();
    /** The epic that a name was made with, or empty when it is not always the same one. */
    private final Map<Object, Map<String, Optional<ClassDefinition>>> kinds = new IdentityHashMap<>();
    private boolean unrefined;

    Planning(String fileName, String source, DefinitionScope program, CompositeStatement main) {
        this.fileName = fileName;
        this.source = source.split("\n");
        this.program = program;
        this.main = main;
    }

    /** @throws PlanningException with everything that is wrong */
    void check() {
        walk(); // the first time only to collect names: a story may use what is defined further on
        problems.clear();
        walk();
        if (!problems.isEmpty()) {
            problems.sort(Comparator.comparingInt(ScrumRuntimeException::getLine));
            throw new PlanningException(problems);
        }
    }

    private void walk() {
        epics.clear();
        collectEpics(program);
        new Body(main, null, null, program).walk(main);
        walkDefinitions(program);
        for (AcceptanceCriteria criteria : program.getCriteria())
            new Body(criteria, null, null, program).walk(criteria);
    }

    private void collectEpics(DefinitionScope scope) {
        for (ClassDefinition epic : scope.getLocalClasses()) {
            epics.add(epic);
            shared.computeIfAbsent(epic, key -> new HashSet<>()).addAll(epic.getArguments());
            collectEpics(epic.getDefinitionScope());
        }
        scope.getLocalFunctions().forEach(story -> collectEpics(story.getDefinitionScope()));
    }

    private void walkDefinitions(DefinitionScope scope) {
        for (ClassDefinition epic : scope.getLocalClasses()) {
            Body body = new Body(epic, epic, null, epic.getDefinitionScope());
            epic.getArguments().forEach(body::declare);
            body.walk(epic.getStatement());
            walkDefinitions(epic.getDefinitionScope());
        }
        for (FunctionDefinition story : scope.getLocalFunctions()) {
            Body body = new Body(story, story.getEpic(), story, story.getDefinitionScope());
            body.blocks.peek().addAll(story.getArguments());
            story.getArguments().forEach(name -> body.setKind(name, null));
            body.walk(story.getStatement());
            walkDefinitions(story.getDefinitionScope());
        }
        for (ApiDefinition api : scope.getLocalApis()) {
            for (Statement endpoint : api.getStatement().getStatements2Execute()) {
                if (endpoint instanceof ExecutableEndpointStatement handler) {
                    Body body = new Body(handler, null, null, handler.getDefinitionScope());
                    body.open = true; // a request brings its own names
                    body.walk(handler);
                }
            }
        }
    }

    /** One piece of code with its own names: the program itself, a story, the body of an epic, or criteria. */
    private class Body {
        private final Object key;
        private final ClassDefinition epic;
        private final FunctionDefinition story;
        private final DefinitionScope definitions;
        private final Deque<Set<String>> blocks = new ArrayDeque<>();
        /** Names may come from code that is not known here. */
        private boolean open;
        private int iterations;
        private int line = -1;

        Body(Object key, ClassDefinition epic, FunctionDefinition story, DefinitionScope definitions) {
            this.key = key;
            this.epic = epic;
            this.story = story;
            this.definitions = definitions;
            blocks.push(new HashSet<>());
        }

        void walk(CompositeStatement statements) {
            for (int i = 0; i < statements.getStatements2Execute().size(); i++) {
                line = statements.getLines().get(i);
                check(statements.getStatements2Execute().get(i));
            }
        }

        private void block(CompositeStatement statements) {
            blocks.push(new HashSet<>());
            walk(statements);
            blocks.pop();
        }

        private void check(Statement statement) {
            switch (statement) {
                case SayStatement say -> check(say.expression());
                case ExpressionStatement expression -> check(expression.getExpression());
                case ReturnStatement answer -> check(answer.getExpression());
                case ThenStatement then -> check(then.expression());
                case AnswerStatement answer -> check(answer.expression());
                case InputStatement input -> {
                    declare(input.name());
                    setKind(input.name(), null);
                }
                case ConditionStatement condition -> condition.getCases().forEach((when, then) -> {
                    check(when);
                    block(then);
                });
                case ForLoopStatement loop -> {
                    check(loop.getLowerBound());
                    iterate(loop, loop.getVariable().getName(), loop.getUppedBound(), loop.getStep());
                }
                case IterableLoopStatement loop -> {
                    check(loop.getIterableExpression());
                    iterate(loop, loop.getVariableExpression().getName());
                }
                case WhileLoopStatement loop -> {
                    check(loop.getHasNext());
                    iterate(loop, null);
                }
                case BreakStatement ignored -> checkInIteration("break");
                case NextStatement ignored -> checkInIteration("next");
                case IntentBlockStatement ignored -> {
                    open = true;
                    unrefined = true;
                }
                default -> { }
            }
        }

        private void iterate(AbstractLoopStatement loop, String name, Expression... bounds) {
            blocks.push(new HashSet<>());
            if (name != null) {
                declare(name);
                setKind(name, null);
            }
            for (Expression bound : bounds)
                check(bound);
            iterations++;
            block(loop);
            iterations--;
            blocks.pop();
        }

        private void checkInIteration(String word) {
            if (iterations == 0)
                report(ImpedimentCode.SCRUM_SYNTAX_UNEXPECTED_001, "`" + word + "` only means something inside an iteration");
        }

        private void check(Expression expression) {
            switch (expression) {
                case VariableExpression variable -> use(variable.getName());
                case AssignmentOperator assignment -> {
                    check(assignment.getRight());
                    if (assignment.getLeft() instanceof VariableExpression variable) {
                        declare(variable.getName());
                        setKind(variable.getName(), assignment.getRight() instanceof VariableExpression ? null
                                : madeWith(assignment.getRight()));
                    } else {
                        if (assignment.getLeft() instanceof ClassPropertyOperator property
                                && property.getRight() instanceof VariableExpression name)
                            properties.add(name.getName());
                        check(assignment.getLeft());
                    }
                }
                case ClassPropertyOperator property -> checkProperty(property);
                case BinaryOperatorExpression operator -> {
                    check(operator.getLeft());
                    check(operator.getRight());
                }
                case UnaryOperatorExpression operator -> check(operator.getValue());
                case ArrayExpression backlog -> backlog.getValues().forEach(this::check);
                case ClassExpression instance -> {
                    instance.getArgumentExpressions().forEach(this::check);
                    Optional<ClassDefinition> made = definitions.findClass(instance.getName());
                    if (made.isEmpty())
                        report(ImpedimentCode.SCRUM_RUNTIME_NAME_001, "There is no EPIC " + instance.getName()
                                + suggestion(instance.getName(), epics.stream().map(ClassDefinition::getName).toList()));
                    else
                        checkAnswers("EPIC", instance.getName(), made.get().getArguments(), instance.getArgumentExpressions());
                }
                case FunctionExpression call -> checkCall(call);
                default -> { }
            }
        }

        private void checkCall(FunctionExpression call) {
            call.getArgumentExpressions().forEach(this::check);
            String name = call.getName();
            Optional<FunctionDefinition> found = definitions.findFunction(name);
            if (found.isPresent() && (found.get().getEpic() == null || found.get().getEpic() == epic)) {
                checkAnswers("USER STORY", name, found.get().getArguments(), call.getArgumentExpressions());
                return;
            }
            Optional<ClassDefinition> owner = epics.stream().filter(e -> e.getDefinitionScope().findLocalFunction(name).isPresent())
                    .findFirst();
            if (owner.isPresent())
                report(ImpedimentCode.SCRUM_RUNTIME_LINK_001, "USER STORY " + name + " belongs to EPIC " + owner.get().getName()
                        + ". Make one first, with work IS NEW " + owner.get().getName() + ", and run work::" + name + " USING [ ... ]");
            else
                report(ImpedimentCode.SCRUM_RUNTIME_NAME_001, "There is no USER STORY " + name + suggestion(name, stories(definitions)));
        }

        private void checkProperty(ClassPropertyOperator property) {
            check(property.getLeft());
            if (!(property.getRight() instanceof FunctionExpression call))
                return; // whether an epic has a value is only known while running
            call.getArgumentExpressions().forEach(this::check);
            String name = call.getName();
            Optional<ClassDefinition> kind = Optional.ofNullable(madeWith(property.getLeft()));
            List<FunctionDefinition> candidates = kind.map(List::of).orElse(epics).stream()
                    .flatMap(e -> e.getDefinitionScope().findLocalFunction(name).stream()).toList();
            int given = call.getArgumentExpressions().size();
            if (candidates.isEmpty())
                report(ImpedimentCode.SCRUM_RUNTIME_NAME_001, (kind.isPresent() ? "EPIC " + kind.get().getName() + " has no USER STORY "
                        : "No EPIC has a USER STORY ") + name + suggestion(name, kind.map(List::of).orElse(epics).stream()
                        .flatMap(e -> e.getDefinitionScope().getLocalFunctions().stream()).map(FunctionDefinition::getName).toList()));
            else if (candidates.stream().noneMatch(candidate -> candidate.getArguments().size() == given))
                checkAnswers("USER STORY", name, candidates.getFirst().getArguments(), call.getArgumentExpressions());
        }

        private void checkAnswers(String kind, String name, List<String> asked, List<Expression> given) {
            String problem = FunctionExpression.answersProblem(kind, name, asked, given.size());
            if (problem != null)
                report(ImpedimentCode.SCRUM_RUNTIME_LINK_001, problem);
        }

        /** The epic that an expression gives for sure, or null. */
        private ClassDefinition madeWith(Expression expression) {
            return switch (expression) {
                case ClassInstanceOperator made when made.getValue() instanceof ClassExpression instance ->
                        definitions.findClass(instance.getName()).orElse(null);
                case ThisValue ignored -> epic;
                case VariableExpression variable when !isShared(variable.getName()) && !open ->
                        kinds.getOrDefault(key, Map.of()).getOrDefault(variable.getName(), Optional.empty()).orElse(null);
                default -> null;
            };
        }

        private void setKind(String name, ClassDefinition kind) {
            kinds.computeIfAbsent(key, k -> new HashMap<>())
                    .merge(name, Optional.ofNullable(kind), (known, other) -> known.equals(other) ? known : Optional.empty());
        }

        private boolean isShared(String name) {
            return epic != null && shared.get(epic).contains(name);
        }

        private boolean isKnown(String name) {
            return isShared(name) || blocks.stream().anyMatch(block -> block.contains(name));
        }

        private void declare(String name) {
            if (story == null && epic != null && blocks.size() == 1)
                shared.get(epic).add(name);
            if (key == main)
                mainNames.add(name);
            if (!isKnown(name))
                blocks.peek().add(name);
        }

        private void use(String name) {
            if (open || isKnown(name) || epic != null && (unrefined || properties.contains(name)))
                return;
            String message = "`" + name + "` has no value here. ";
            if (definitions.findFunction(name).isPresent()) {
                message += "It is a USER STORY: run it with " + name + " USING []";
            } else if (key != main && mainNames.contains(name)) {
                message += story == null ? "It exists outside, but this block only sees its own names."
                        : "It exists outside, but a story only sees what it gets. Ask for it with USER STORY \"" + story.getName()
                        + "\" USING [ " + String.join(", ", Stream.concat(story.getArguments().stream(), Stream.of(name)).toList()) + " ]";
            } else {
                String suggestion = suggestion(name, blocks.stream().flatMap(Collection::stream).toList());
                message += suggestion.isEmpty() ? VariableExpression.HINT : suggestion.substring(2);
            }
            report(ImpedimentCode.SCRUM_RUNTIME_NAME_001, message);
        }

        private void report(ImpedimentCode code, String message) {
            problems.add(ScrumRuntimeException.builder().impedimentCode(code).message(message).fileName(fileName).line(line)
                    .snippet(line > 0 && line <= source.length ? source[line - 1].trim() : null)
                    .epicName(epic == null ? null : epic.getName()).storyName(story == null ? null : story.getName()).build());
        }
    }

    private static List<String> stories(DefinitionScope scope) {
        return scope.getAllFunctions().stream().map(FunctionDefinition::getName).sorted().toList();
    }

    private static String suggestion(String name, Collection<String> known) {
        int distance = Math.min(2, name.length() / 3);
        return known.stream().filter(other -> StringUtils.getLevenshteinDistance(name.toLowerCase(), other.toLowerCase(), distance) >= 0)
                .findFirst().map(other -> ". Did you mean " + other + "?").orElse("");
    }
}
