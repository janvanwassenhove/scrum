package scrum;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import scrum.context.definition.ClassDefinition;
import scrum.context.definition.DefinitionContext;
import scrum.context.definition.DefinitionScope;
import scrum.context.definition.FunctionDefinition;
import scrum.context.definition.ApiDefinition;
import scrum.context.definition.EndpointDefinition;
import scrum.exception.SyntaxException;
import scrum.expression.Expression;
import scrum.expression.ExpressionReader;
import scrum.expression.AssignExpression;
import scrum.expression.FunctionExpression;
import scrum.expression.VariableExpression;
import scrum.expression.operator.*;
import scrum.expression.value.LogicalValue;
import scrum.expression.value.NullValue;
import scrum.statement.*;
import scrum.statement.loop.*;
import scrum.token.Token;
import scrum.token.TokenType;
import scrum.token.TokensStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

@RequiredArgsConstructor
@Getter
public class StatementParser {
    private final TokensStack tokens;
    private final Scanner scanner;
    private final CompositeStatement compositeStatement;
    /** The line where the statement that is being read starts. */
    private int line = -1;

    public static void parse(StatementParser parent, CompositeStatement compositeStatement, DefinitionScope definitionScope) {
        DefinitionContext.pushScope(definitionScope);
        try {
            StatementParser parser = new StatementParser(parent.getTokens(), parent.getScanner(), compositeStatement);
            while (parser.hasNextStatement()) {
                parser.parseExpression();
            }
        } finally {
            DefinitionContext.endScope();
        }
    }

    public static void parse(List<Token> tokens, CompositeStatement compositeStatement) {
        StatementParser parser = new StatementParser(new TokensStack(tokens), new Scanner(System.in), compositeStatement);
        while (parser.hasNextStatement()) {
            parser.parseExpression();
        }
    }

    /**
     * Like {@link #parse(List, CompositeStatement)}, but every token has to be part of a statement.
     */
    public static void parseProgram(List<Token> tokens, CompositeStatement compositeStatement) {
        TokensStack stack = new TokensStack(tokens);
        StatementParser parser = new StatementParser(stack, new Scanner(System.in), compositeStatement);
        while (parser.hasNextStatement()) {
            parser.parseExpression();
        }
        if (stack.hasNext()) {
            int line = stack.line();
            throw SyntaxException.at(line, "Unexpected `" + stack.next().getValue() + "`: this is not the start of a statement");
        }
    }

    private boolean hasNextStatement() {
        if (!tokens.hasNext())
            return false;
        if (tokens.peek(TokenType.Operator, TokenType.Variable, TokenType.This))
            return true;
        if (tokens.peek(TokenType.Text)) // "Send invoice" USING []
            return tokens.isFollowedBy(TokenType.GroupDivider, "USING [");
        if (tokens.peek(TokenType.Keyword)) {
            return !tokens.peek(TokenType.Keyword, "ELSE", "ELSEIF","end", "END OF STORY", "END OF EPIC", "END IF", "END OF ITERATION", "END OF API", "END OF ENDPOINT", "END WHEN", "END OF CRITERIA", "WHEN", "#END INTENT");
        }
        return false;
    }

    private void add(Statement statement) {
        compositeStatement.addStatement(statement, line);
    }

    /** Read the end of a block, such as END OF STORY. */
    private void close(String end, String block) {
        if (!tokens.hasNext())
            throw SyntaxException.at(line, block + " has no " + end);
        tokens.next(TokenType.Keyword, end);
    }

    private void parseExpression() {
        line = tokens.line();
        Token token = tokens.next(TokenType.Keyword, TokenType.Variable, TokenType.This, TokenType.Operator, TokenType.Text);
        switch (token.getType()) {
            case Variable:
            case Text:
            case Operator:
            case This:
                parseExpressionStatement();
                break;
            case Keyword:
                parseKeywordStatement(token);
                break;
            default:
                throw new SyntaxException(String.format("Statement can't start with the following lexeme `%s`", token));
        }
    }

    private void parseExpressionStatement() {
        tokens.back(); // go back to read an expression from the beginning
        Expression value = ExpressionReader.readExpression(tokens);
        checkEffect(value);
        ExpressionStatement statement = new ExpressionStatement(value);
        add(statement);
    }

    /** A line that only calculates something is a mistake, usually `=` instead of IS or a story without USING. */
    private void checkEffect(Expression expression) {
        if (expression instanceof AssignmentOperator assignment) {
            if (!(assignment.getLeft() instanceof AssignExpression))
                throw SyntaxException.at(line, "Only a name, a property or an item in a backlog can get a value with IS");
        } else if (expression instanceof VariableExpression variable) {
            throw SyntaxException.at(line, "`" + variable.getName() + "` does nothing on its own. Run a story with "
                    + variable.getName() + " USING []");
        } else if (!(expression instanceof ArrayAppendOperator || expression instanceof FunctionExpression
                || expression instanceof ClassInstanceOperator
                || expression instanceof ClassPropertyOperator property && property.getRight() instanceof FunctionExpression)) {
            throw SyntaxException.at(line, expression instanceof EqualsOperator
                    ? "This line compares two values but does nothing with the answer. Give a name a value with IS"
                    : "This line does nothing with its value. Print it with SAY or keep it with IS");
        }
    }

    private void parseKeywordStatement(Token token) {
        switch (token.getValue()) {
            case "SAY":
                parsePrintStatement();
                break;
            case "ASK":
                parseInputStatement();
                break;
            case "IF":
                parseConditionStatement();
                break;
            case "EPIC":
                parseClassDefinition();
                break;
            case "USER STORY":
                parseFunctionDefinition();
                break;
            case "I WANT TO DEFINE":
                parseDefinition();
                break;
            case "ACCEPTANCE CRITERIA":
                parseAcceptanceCriteria();
                break;
            case "RETURN ANSWER":
                parseReturnStatement();
                break;
            case "I WANT TO ITERATE":
                parseLoopStatement();
                break;
            case "break":
                parseBreakStatement();
                break;
            case "next":
                parseNextStatement();
                break;
            case "#INTENT":
                parseIntentBlock();
                break;
            default:
                throw SyntaxException.at(line, "`" + token.getValue() + "` cannot start a statement");
        }
    }
    @SuppressWarnings("unused")
    private void parseExecutionStatement(){
        @SuppressWarnings("unused")
        Token type = tokens.next(TokenType.Text);
    }
    private void parsePrintStatement() {
        Expression expression = ExpressionReader.readExpression(tokens);
        SayStatement statement = new SayStatement(expression);
        add(statement);
    }

    private void parseInputStatement() {
        Token variable = tokens.next(TokenType.Variable);
        InputStatement statement = new InputStatement(variable.getValue(), scanner::nextLine);
        add(statement);
    }

    private void parseConditionStatement() {
        tokens.back();
        ConditionStatement conditionStatement = new ConditionStatement();

        while (!tokens.peek(TokenType.Keyword, "END IF")) {
            //read condition case
            Token type = tokens.next(TokenType.Keyword, "IF", "ELSEIF",  "ELSE");
            Expression caseCondition;
            if (type.getValue().equals("ELSE")) {
                caseCondition = new LogicalValue(true); //else case does not have the condition
            } else {
                caseCondition = ExpressionReader.readExpression(tokens);
            }

            //read case statements
            CompositeStatement caseStatement = new CompositeStatement();
            DefinitionScope caseScope = DefinitionContext.newScope();
            StatementParser.parse(this, caseStatement, caseScope);

            //add case
            conditionStatement.addCase(caseCondition, caseStatement);
            if (!tokens.hasNext())
                break;
        }
        close("END IF", "This IF");

        add(conditionStatement);
    }

    private void parseClassDefinition() {
        String name = ExpressionReader.storyName(tokens.next(TokenType.Text).getValue());
        int start = line;
        List<String> arguments = parseArguments("EPIC \"" + name + "\"");
        checkUnique("EPIC", name, DefinitionContext.getScope().getLocalClasses().stream()
                .filter(epic -> epic.getName().equals(name)).map(ClassDefinition::getLine).findAny());

        ClassStatement classStatement = new ClassStatement();
        DefinitionScope classScope = DefinitionContext.newScope();
        ClassDefinition classDefinition = new ClassDefinition(name, arguments, classStatement, classScope, start);
        classScope.setEpic(classDefinition);
        DefinitionContext.getScope().addClass(classDefinition);

        StatementParser.parse(this, classStatement, classScope);
        close("END OF EPIC", "EPIC \"" + name + "\"");
    }

    private void parseFunctionDefinition() {
        String name = ExpressionReader.storyName(tokens.next(TokenType.Text).getValue());
        int start = line;
        List<String> arguments = parseArguments("USER STORY \"" + name + "\"");
        DefinitionScope scope = DefinitionContext.getScope();
        checkUnique("USER STORY", name, scope.findLocalFunction(name).map(FunctionDefinition::getLine));

        FunctionStatement functionStatement = new FunctionStatement();
        DefinitionScope functionScope = DefinitionContext.newScope();
        scope.addFunction(new FunctionDefinition(name, arguments, functionStatement, functionScope, scope.getEpic(), start));

        StatementParser.parse(this, functionStatement, functionScope);
        close("END OF STORY", "USER STORY \"" + name + "\"");
    }

    /** The names after USING in the first line of an EPIC or USER STORY. */
    private List<String> parseArguments(String block) {
        List<String> arguments = new ArrayList<>();
        if (!tokens.peek(TokenType.GroupDivider, "USING ["))
            return arguments;
        tokens.next(TokenType.GroupDivider, "USING [");
        while (!tokens.peek(TokenType.GroupDivider, "]")) {
            String argument = tokens.next(TokenType.Variable).getValue();
            if (arguments.contains(argument))
                throw SyntaxException.at(line, block + " asks for `" + argument + "` twice");
            arguments.add(argument);
            if (tokens.peek(TokenType.GroupDivider, ","))
                tokens.next();
        }
        tokens.next(TokenType.GroupDivider, "]");
        return arguments;
    }

    private void checkUnique(String kind, String name, Optional<Integer> earlier) {
        if (earlier.isPresent())
            throw SyntaxException.at(line, "There already is " + (kind.startsWith("E") ? "an " : "a ") + kind + " \"" + name
                    + "\" on line " + earlier.get() + ". Give one of them another name");
    }

    /**
     * ACCEPTANCE CRITERIA "name", lines that start with GIVEN, WHEN, THEN or AND, END OF CRITERIA.
     * These words only have a meaning here, so a program can still use them as names.
     */
    private void parseAcceptanceCriteria() {
        String name = tokens.next(TokenType.Text).getValue();
        String block = "ACCEPTANCE CRITERIA \"" + name + "\"";
        DefinitionScope scope = DefinitionContext.getScope();
        if (scope.getParent() != null)
            throw SyntaxException.at(line, "ACCEPTANCE CRITERIA belong outside every EPIC, USER STORY and other block");
        int start = line;
        AcceptanceCriteria criteria = new AcceptanceCriteria(name, start);
        StatementParser steps = new StatementParser(tokens, scanner, criteria);
        String kind = null;
        boolean checks = false;
        while (!tokens.peek(TokenType.Keyword, "END OF CRITERIA")) {
            if (!tokens.hasNext())
                throw SyntaxException.at(start, block + " has no END OF CRITERIA");
            steps.line = tokens.line();
            Token word = tokens.next();
            if (!(word.getValue().equals("AND") && kind != null))
                kind = word.getValue();
            if (tokens.peekSameLine(TokenType.LineBreak) || !tokens.hasNext())
                throw SyntaxException.at(steps.line, "There is nothing after " + word.getValue());
            switch (kind) {
                case "GIVEN" -> {
                    if (!steps.parsePreparedAnswer())
                        steps.parseStep();
                }
                case "WHEN" -> steps.parseStep();
                case "THEN" -> {
                    checks = true;
                    boolean says = steps.nextIsWord("SAYS");
                    steps.add(new ThenStatement(ExpressionReader.readExpression(tokens), says));
                }
                default -> throw SyntaxException.at(steps.line,
                        "A line in ACCEPTANCE CRITERIA starts with GIVEN, WHEN, THEN or AND, not with `" + kind + "`");
            }
            if (tokens.hasNext() && tokens.line() == steps.line && steps.line > 0)
                throw SyntaxException.at(steps.line, "Unexpected `" + tokens.next().getValue() + "` at the end of this line");
        }
        tokens.next(TokenType.Keyword, "END OF CRITERIA");
        if (!checks)
            throw SyntaxException.at(start, block + " has no THEN, so there is nothing to check");
        scope.getCriteria().add(criteria);
    }

    private void parseStep() {
        if (!hasNextStatement())
            throw SyntaxException.at(line, "There is no statement after GIVEN, WHEN or AND");
        parseExpression();
    }

    /** GIVEN ANSWER age IS 30 */
    private boolean parsePreparedAnswer() {
        if (!nextIsWord("ANSWER"))
            return false;
        String name = tokens.next(TokenType.Variable).getValue();
        tokens.next(TokenType.Operator, "IS");
        add(new AnswerStatement(name, ExpressionReader.readExpression(tokens)));
        return true;
    }

    /** Read a word such as SAYS, unless it is the name of a value: SAYS = 5. */
    private boolean nextIsWord(String word) {
        if (!tokens.peek(TokenType.Variable, word))
            return false;
        tokens.next();
        if (tokens.peekSameLine(TokenType.Operator) && !tokens.peekSameLine(TokenType.Operator, "(", "-", "!")
                || tokens.peekSameLine(TokenType.LineBreak) || tokens.peekSameLine(TokenType.GroupDivider)) {
            tokens.back();
            return false;
        }
        return true;
    }

    private void parseReturnStatement() {
        Expression expression = tokens.peekSameLine(TokenType.LineBreak) || !tokens.hasNext()
                ? NullValue.NULL_INSTANCE : ExpressionReader.readExpression(tokens);
        ReturnStatement statement = new ReturnStatement(expression);
        add(statement);
    }

    private void parseLoopStatement() {
        Expression loopExpression = ExpressionReader.readExpression(tokens);
        if (loopExpression instanceof OperatorExpression || loopExpression instanceof VariableExpression
                || loopExpression instanceof FunctionExpression || loopExpression instanceof LogicalValue) {
            AbstractLoopStatement loopStatement;

            if (loopExpression instanceof VariableExpression && tokens.peek(TokenType.Keyword, "FOR RANGE")) {
                // loop <variable> in <bounds>
                VariableExpression variable = (VariableExpression) loopExpression;
                tokens.next(TokenType.Keyword, "FOR RANGE");
                Expression bounds = ExpressionReader.readExpression(tokens);

                if (tokens.peek(TokenType.GroupDivider, "TILL")) {
                    // loop <variable> in <lower_bound>..<upper_bound>
                    tokens.next(TokenType.GroupDivider, "TILL");
                    Expression upperBound = ExpressionReader.readExpression(tokens);

                    if (tokens.peek(TokenType.Keyword, "by")) {
                        // loop <variable> in <lower_bound>..<upper_bound> by <step>
                        tokens.next(TokenType.Keyword, "by");
                        Expression step = ExpressionReader.readExpression(tokens);
                        loopStatement = new ForLoopStatement(variable, bounds, upperBound, step);
                    } else {
                        // use default step
                        // loop <variable> in <lower_bound>..<upper_bound>
                        loopStatement = new ForLoopStatement(variable, bounds, upperBound);
                    }

                } else {
                    // loop <variable> in <iterable>
                    loopStatement = new IterableLoopStatement(variable, bounds);
                }

            } else {
                // loop <condition>
                loopStatement = new WhileLoopStatement(loopExpression);
            }

            DefinitionScope loopScope = DefinitionContext.newScope();
            StatementParser.parse(this, loopStatement, loopScope);
            close("END OF ITERATION", "This iteration");

            add(loopStatement);
        } else {
            throw SyntaxException.at(line, "I WANT TO ITERATE needs a name with FOR RANGE, or a condition");
        }

    }

    private void parseBreakStatement() {
        BreakStatement statement = new BreakStatement();
        add(statement);
    }

    private void parseNextStatement() {
        NextStatement statement = new NextStatement();
        add(statement);
    }

    private void parseDefinition() {
        Token nextToken = tokens.next(TokenType.Keyword);
        if (nextToken.getValue().equals("API")) {
            parseApiDefinition();
        } else if (nextToken.getValue().equals("ENDPOINT")) {
            parseEndpointDefinition();
        } else {
            throw new SyntaxException(String.format("Expected API or ENDPOINT after 'I WANT TO DEFINE', got: %s", nextToken.getValue()));
        }
    }

    private void parseApiDefinition() {
        String apiName = tokens.next(TokenType.Text).getValue().replace(" ", "_");
        
        // Parse BASE IS "path"
        String basePath = "";
        if (tokens.peek(TokenType.Keyword, "BASE")) {
            tokens.next(TokenType.Keyword, "BASE");
            tokens.next(TokenType.Operator, "IS");
            basePath = tokens.next(TokenType.Text).getValue();
        }
        
        // Create API definition
        ApiStatement apiStatement = new ApiStatement();
        DefinitionScope apiScope = DefinitionContext.newScope();
        ApiDefinition apiDefinition = new ApiDefinition(apiName, basePath, apiStatement, apiScope);
        DefinitionContext.getScope().addApi(apiDefinition);
        
        // Parse API body (including nested endpoints)
        StatementParser.parse(this, apiStatement, apiScope);
        
        tokens.next(TokenType.Keyword, "END OF API");
    }

    private void parseEndpointDefinition() {
        String endpointName = tokens.next(TokenType.Text).getValue().replace(" ", "_");
        
        String method = "";
        String path = "";
        String queryParams = "";
        String returnType = "";
        
        // Parse endpoint properties
        while (!tokens.peek(TokenType.Keyword, "END OF ENDPOINT") && !tokens.peek(TokenType.Keyword, "WHEN")) {
            if (tokens.peek(TokenType.Keyword, "METHOD")) {
                tokens.next(TokenType.Keyword, "METHOD");
                tokens.next(TokenType.Operator, "IS");
                method = tokens.next(TokenType.Text).getValue();
            } else if (tokens.peek(TokenType.Keyword, "PATH")) {
                tokens.next(TokenType.Keyword, "PATH");
                tokens.next(TokenType.Operator, "IS");
                path = tokens.next(TokenType.Text).getValue();
            } else if (tokens.peek(TokenType.Keyword, "QUERY_PARAMS")) {
                tokens.next(TokenType.Keyword, "QUERY_PARAMS");
                // Handle both "IS" and "ARE"
                Token operator = tokens.next(TokenType.Operator, TokenType.Keyword);
                if (!operator.getValue().equals("IS") && !operator.getValue().equals("ARE")) {
                    throw new SyntaxException("Expected IS or ARE after QUERY_PARAMS");
                }
                // Parse array syntax { "param1", "param2" }
                tokens.next(TokenType.GroupDivider, "{");
                StringBuilder params = new StringBuilder();
                while (!tokens.peek(TokenType.GroupDivider, "}")) {
                    if (params.length() > 0) {
                        params.append(", ");
                    }
                    params.append(tokens.next(TokenType.Text).getValue());
                    if (tokens.peek(TokenType.GroupDivider, ",")) {
                        tokens.next();
                    }
                }
                tokens.next(TokenType.GroupDivider, "}");
                queryParams = params.toString();
            } else if (tokens.peek(TokenType.Keyword, "RETURNS")) {
                tokens.next(TokenType.Keyword, "RETURNS");
                tokens.next(TokenType.Operator, "IS");
                returnType = tokens.next(TokenType.Text).getValue();
            } else {
                Token unexpectedToken = tokens.next(TokenType.Keyword, TokenType.Operator, TokenType.Text);
                throw new SyntaxException(String.format("Unexpected token in endpoint definition: %s", unexpectedToken.getValue()));
            }
        }
        
        // Check for WHEN REQUEST block (executable endpoint)
        if (tokens.peek(TokenType.Keyword, "WHEN")) {
            tokens.next(TokenType.Keyword, "WHEN");
            tokens.next(TokenType.Keyword, "REQUEST");
            
            // Create executable endpoint with handler body
            List<String> queryParamsList = new ArrayList<>();
            if (!queryParams.isEmpty()) {
                for (String param : queryParams.split(", ")) {
                    queryParamsList.add(param);
                }
            }
            
            // Create a new definition scope for the endpoint handler
            DefinitionScope handlerScope = DefinitionContext.newScope();
            
            // Create executable endpoint statement
            ExecutableEndpointStatement executableEndpoint = new ExecutableEndpointStatement(
                endpointName, method, path, queryParams, returnType, handlerScope
            );
            
            // Parse statements within WHEN REQUEST block
            StatementParser.parse(this, executableEndpoint, handlerScope);
            
            tokens.next(TokenType.Keyword, "END WHEN");
            tokens.next(TokenType.Keyword, "END OF ENDPOINT");
            
            add(executableEndpoint);
            
            // Create endpoint definition
            @SuppressWarnings("unused")
            EndpointDefinition endpointDefinition = new EndpointDefinition(
                endpointName, method, path, queryParamsList, returnType
            );
        } else {
            // Declarative endpoint (no handler)
            tokens.next(TokenType.Keyword, "END OF ENDPOINT");
            
            // Create endpoint statement and add to composite
            EndpointStatement endpointStatement = new EndpointStatement(endpointName, method, path, queryParams, returnType);
            add(endpointStatement);
            
            // Create endpoint definition and add to current API (if we're inside an API definition)
            List<String> queryParamsList = new ArrayList<>();
            if (!queryParams.isEmpty()) {
                for (String param : queryParams.split(", ")) {
                    queryParamsList.add(param);
                }
            }
            @SuppressWarnings("unused")
            EndpointDefinition endpointDefinition = new EndpointDefinition(endpointName, method, path, queryParamsList, returnType);
            
            // Try to find the parent API definition and add this endpoint to it
            // For now, we'll rely on the execution phase to link endpoints to APIs
            // A more sophisticated implementation could track the current API context
        }
    }
    
    /**
     * Parse an #INTENT block.
     * Captures all text between #INTENT and #END INTENT tokens as raw natural language.
     * This will be processed by the IntentPreprocessor to generate actual SCRUM code.
     */
    private void parseIntentBlock() {
        // The lexer has already captured the intent text as a single Text token
        // between #INTENT and #END INTENT keywords
        
        String intentText = "";
        
        // Check if there's a Text token with the intent content
        if (tokens.peek(TokenType.Text)) {
            Token textToken = tokens.next(TokenType.Text);
            intentText = textToken.getValue().trim();
        }
        
        // Expect #END INTENT keyword
        tokens.next(TokenType.Keyword, "#END INTENT");
        
        // Create the intent block statement
        IntentBlockStatement intentBlock = new IntentBlockStatement(intentText);
        add(intentBlock);
    }
}
