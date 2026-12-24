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

import java.math.BigDecimal;
import java.text.Normalizer;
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
                            // a name with spaces: "Send invoice" USING [], NEW "Big customer"
                            operand = !operators.isEmpty() && operators.peek() == Operator.ClassInstance ? readClassInstance(token)
                                    : tokens.peekSameLine(TokenType.GroupDivider, "USING [") ? readFunctionInvocation(token)
                                    : new TextValue(value);
                            break;
                        case GroupDivider:
                            if (Objects.equals(token.getValue(), "{")) {
                                operand = new ArrayExpression(readList(token, "}"));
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
        BigDecimal number = new BigDecimal(token.getValue());
        if (NumericValue.isTooLarge(number))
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

    // NEW Person USING [ "Ann", 45 ], the shorter NEW Person [ "Ann", 45 ], or NEW Person
    private ClassExpression readClassInstance(Token token) {
        List<Expression> arguments = new ArrayList<>();
        if (tokens.peekSameLine(TokenType.GroupDivider, "USING [", "["))
            arguments = readList(tokens.next(), "]");
        return new ClassExpression(storyName(token.getValue()), arguments);
    }

    // CalculateInvoice USING [ amount ]
    private FunctionExpression readFunctionInvocation(Token token) {
        return new FunctionExpression(storyName(token.getValue()), readList(tokens.next(TokenType.GroupDivider, "USING ["), "]"));
    }

    /** "Send invoice" and Send_invoice are the same name. */
    public static String storyName(String text) {
        return Normalizer.normalize(text.strip().replace(" ", "_"), Normalizer.Form.NFC);
    }

    /** Values with a comma between them, on one or more lines. */
    private List<Expression> readList(Token open, String close) {
        List<Expression> values = new ArrayList<>();
        while (!tokens.peek(TokenType.GroupDivider, close)) {
            if (!tokens.hasNext())
                throw SyntaxException.at(row(open), "`" + open.getValue() + "` is never closed with `" + close + "`");
            values.add(ExpressionReader.readExpression(this));
            if (tokens.peek(TokenType.GroupDivider, ","))
                tokens.next();
            else if (!tokens.peek(TokenType.GroupDivider, close))
                throw SyntaxException.at(tokens.previousLine(), "A `,` or `" + close + "` is missing after this value");
        }
        tokens.next(TokenType.GroupDivider, close);
        return values;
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
