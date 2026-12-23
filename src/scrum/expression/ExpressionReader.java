package scrum.expression;

import lombok.Getter;
import lombok.SneakyThrows;
import org.apache.commons.lang3.StringUtils;
import scrum.exception.SyntaxException;
import scrum.expression.operator.*;
import scrum.expression.value.LogicalValue;
import scrum.expression.value.NumericValue;
import scrum.expression.value.TextValue;
import scrum.token.Token;
import scrum.token.TokenType;
import scrum.token.TokensStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Stack;

import static scrum.expression.value.NullValue.NULL_INSTANCE;
import static scrum.expression.value.ThisValue.THIS_INSTANCE;

public class ExpressionReader {
    private static final List<String> STATEMENTS = List.of("SAY", "ASK", "ELSEIF", "RETURN ANSWER", "USER STORY", "EPIC");

    private final Stack<Expression> operands;
    private final Stack<Operator> operators;
    @Getter
    private final TokensStack tokens;
    /** The value just read, or null when a value has to come next. */
    private Token lastValue;

    private ExpressionReader(TokensStack tokens) {
        this.operands = new Stack<>();
        this.operators = new Stack<>();
        this.tokens = tokens;
    }

    public static Expression readExpression(TokensStack tokens) {
        ExpressionReader expressionReader = new ExpressionReader(tokens);
        return expressionReader.readExpression();
    }

    public static Expression readExpression(ExpressionReader expressionReader) {
        return readExpression(expressionReader.getTokens());
    }

    private boolean hasNextToken() {
        if (tokens.peekSameLine(TokenType.Operator, TokenType.Variable, TokenType.Numeric, TokenType.Logical,
                TokenType.Null, TokenType.This, TokenType.Text))
            return true;
        //beginning of an array
        if (tokens.peekSameLine(TokenType.GroupDivider, "{"))
            return true;
        return false;
    }

    private Expression readExpression() {
        while (hasNextToken()) {
            Token token = tokens.next();
            switch (token.getType()) {
                case Operator:
                    Operator operator = Operator.getType(token.getValue());
                    if (operator == null)
                        throw SyntaxException.at(row(token), "Unknown operator `" + token.getValue() + "`");
                    checkPosition(operator, token);
                    switch (operator) {
                        case LeftParen:
                            operators.push(operator);
                            break;
                        case RightParen:
                            //until left bracket is not reached
                            while (!operators.empty() && operators.peek() != Operator.LeftParen)
                                applyTopOperator();
                            if (operators.empty())
                                throw SyntaxException.at(row(token), "Closing `)` without `(`");
                            operators.pop(); //pop left bracket
                            break;
                        default:
                            //until top operator has greater precedence
                            while (!operators.isEmpty() && operators.peek().greaterThan(operator))
                                applyTopOperator();
                            operators.push(operator); // finally, add less prioritized operator
                    }
                    break;
                default:
                    if (lastValue != null)
                        throw missingOperator(token);
                    lastValue = token;
                    String value = token.getValue();
                    Expression operand;
                    switch (token.getType()) {
                        case Numeric:
                            operand = readNumber(token);
                            break;
                        case Logical:
                            operand = new LogicalValue(Boolean.valueOf(value));
                            break;
                        case Text:
                            operand = new TextValue(value);
                            break;
                        case GroupDivider:
                            if (Objects.equals(token.getValue(), "{")) {
                                operand = readArrayInstance();
                                break;
                            }
                        case Null:
                            operand = NULL_INSTANCE;
                            break;
                        case This:
                            operand = THIS_INSTANCE;
                            break;
                        case Variable:
                        default:
                            if (!operators.isEmpty() && operators.peek() == Operator.ClassInstance) {
                                operand = readClassInstance(token);
                            } else if (tokens.peekSameLine(TokenType.GroupDivider, "USING [")) {
                                operand = readFunctionInvocation(token);
                            } else if (tokens.peekSameLine(TokenType.GroupDivider, "{")) {
                                operand = readArrayValue(token);
                            } else {
                                operand = new VariableExpression(value);
                            }
                    }
                    operands.push(operand);
            }
        }

        if (lastValue == null)
            throw SyntaxException.at(tokens.previousLine(), operators.isEmpty() ? "A value is missing here"
                    : "`" + operators.peek().getCharacter() + "` is missing the value after it");

        while (!operators.isEmpty()) {
            applyTopOperator();
        }
        return operands.pop();
    }

    /** An operator belongs between two values; `!`, `NEW` and `(` come before one. */
    private void checkPosition(Operator operator, Token token) {
        boolean opens = operator == Operator.LeftParen || operator == Operator.Not || operator == Operator.ClassInstance;
        if (opens && lastValue != null)
            throw missingOperator(token);
        if (!opens && lastValue == null)
            throw SyntaxException.at(row(token), "`" + token.getValue() + "` is missing the value before it");
        lastValue = operator == Operator.RightParen ? token : null;
    }

    private SyntaxException missingOperator(Token token) {
        String first = lastValue.getValue();
        String hint = lastValue.getType() != TokenType.Variable || first.length() < 3 ? "" : STATEMENTS.stream()
                .filter(keyword -> StringUtils.getLevenshteinDistance(first.toUpperCase(), keyword, 2) >= 0).findFirst()
                .map(keyword -> ". Did you mean " + keyword + "?").orElse("");
        return SyntaxException.at(row(token), "There is no operator between `" + first + "` and `" + token.getValue() + "`"
                + (hint.isEmpty() ? ". Join values with AND" : hint));
    }

    private static NumericValue readNumber(Token token) {
        double number = Double.parseDouble(token.getValue());
        if (!NumericValue.isExact(number))
            throw SyntaxException.at(row(token), NumericValue.tooLarge());
        return new NumericValue(number);
    }

    private static int row(Token token) {
        return token.getRow() == null ? -1 : token.getRow();
    }

    @SneakyThrows
    private void applyTopOperator() {
        // e.g. a + b
        Operator operator = operators.pop();
        Class<? extends OperatorExpression> operatorType = operator.getType();
        if (operatorType == null)
            throw SyntaxException.at(tokens.previousLine(), "`" + operator.getCharacter() + "` is never closed");
        int required = BinaryOperatorExpression.class.isAssignableFrom(operatorType) ? 2 : 1;
        if (operands.size() < required)
            throw SyntaxException.at(tokens.previousLine(), "`" + operator.getCharacter() + "` is missing a value");
        Expression left = operands.pop();
        if (BinaryOperatorExpression.class.isAssignableFrom(operatorType)) {
            Expression right = operands.pop();
            operands.push(operatorType
                    .getConstructor(Expression.class, Expression.class)
                    .newInstance(right, left));
        } else if (UnaryOperatorExpression.class.isAssignableFrom(operatorType)) {
            // e.g. new Instance []
            operands.push(operatorType
                    .getConstructor(Expression.class)
                    .newInstance(left));
        } else {
            throw new SyntaxException(String.format("Operator `%s` is not supported", operatorType));
        }
    }

    // read class instance: new Class[arguments]
    private ClassExpression readClassInstance(Token token) {
        List<Expression> arguments = new ArrayList<>();
        if (tokens.peekSameLine(TokenType.GroupDivider, "[")) {

            tokens.next(TokenType.GroupDivider, "["); //skip open square bracket

            while (!tokens.peekSameLine(TokenType.GroupDivider, "]")) {
                Expression value = ExpressionReader.readExpression(this);
                arguments.add(value);

                if (tokens.peekSameLine(TokenType.GroupDivider, ","))
                    tokens.next();
            }

            tokens.next(TokenType.GroupDivider, "]"); //skip close square bracket
        }
        return new ClassExpression(token.getValue(), arguments);
    }

    // read function invocation: function_call[arguments]
    private FunctionExpression readFunctionInvocation(Token token) {
        List<Expression> arguments = new ArrayList<>();
        if (tokens.peekSameLine(TokenType.GroupDivider, "USING [")) {

            tokens.next(TokenType.GroupDivider, "USING ["); //skip open square bracket

            while (!tokens.peekSameLine(TokenType.GroupDivider, "]")) {
                Expression value = ExpressionReader.readExpression(this);
                arguments.add(value);

                if (tokens.peekSameLine(TokenType.GroupDivider, ","))
                    tokens.next();
            }

            tokens.next(TokenType.GroupDivider, "]"); //skip close square bracket
        }

        return new FunctionExpression(token.getValue(), arguments);
    }

    // read array instantiation: array = {1,2,3}
    private ArrayExpression readArrayInstance() {
        List<Expression> values = new ArrayList<>();

        while (!tokens.peekSameLine(TokenType.GroupDivider, "}")) {
            Expression value = ExpressionReader.readExpression(this);
            values.add(value);

            if (tokens.peekSameLine(TokenType.GroupDivider, ","))
                tokens.next();
        }

        tokens.next(TokenType.GroupDivider, "}"); //skip close square bracket

        return new ArrayExpression(values);
    }

    // read array value: array{index}
    private ArrayValueOperator readArrayValue(Token token) {
        VariableExpression array = new VariableExpression(token.getValue());
        tokens.next(TokenType.GroupDivider, "{");
        Expression arrayIndex = ExpressionReader.readExpression(this);
        tokens.next(TokenType.GroupDivider, "}");

        return new ArrayValueOperator(array, arrayIndex);
    }
}

