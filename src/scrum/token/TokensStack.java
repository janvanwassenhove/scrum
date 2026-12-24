package scrum.token;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.ArrayUtils;
import scrum.exception.SyntaxException;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@RequiredArgsConstructor
public class TokensStack {
	private final List<Token> tokens;
	private int position;

	private static final List<TokenType> EMPTY_TOKENS = List.of(TokenType.LineBreak, TokenType.Comment);

	public Token next(TokenType type, TokenType... types) {
		skipEmptyTokens();
		TokenType[] tokenTypes = ArrayUtils.add(types, type);
		if (position < tokens.size()) {
			Token token = tokens.get(position);
			if (Stream.of(tokenTypes).anyMatch(t -> t == token.getType())) {
				position++;
				return token;
			}
		}
		throw unexpected(Stream.of(ArrayUtils.addFirst(types, type)).map(TokensStack::describe).collect(Collectors.joining(" or ")));
	}

	/** Is the token after the next one this, on the same line? */
	public boolean isFollowedBy(TokenType type, String value) {
		return hasNext() && position + 1 < tokens.size() && tokens.get(position + 1).getType() == type
				&& tokens.get(position + 1).getValue().equals(value);
	}

	public void back() {
		position--;
	}

	public boolean hasNext() {
		skipEmptyTokens();
		return position < tokens.size();
	}

	public Token next(TokenType type, String value, String... values) {
		skipEmptyTokens();
		if (position < tokens.size()) {
			String[] allValues = ArrayUtils.add(values, value);
			Token token = tokens.get(position);
			if (token.getType() == type && Arrays.stream(allValues).anyMatch(t -> Objects.equals(t, token.getValue()))) {
				position++;
				return token;
			}
		}
		throw unexpected(Stream.of(ArrayUtils.addFirst(values, value)).map(v -> "`" + v + "`").collect(Collectors.joining(" or ")));
	}

	public Token next() {
		if (!hasNext())
			throw unexpected("more code");
		return tokens.get(position++);
	}

	public boolean peek(TokenType type, String value, String... values) {
		skipEmptyTokens();
		return peekSameLine(type, value, values);
	}

	public boolean peekSameLine(TokenType type, String value, String... values) {
		if (position < tokens.size()) {
			String[] allValues = ArrayUtils.add(values, value);
			Token token = tokens.get(position);
			return type == token.getType() && Arrays.stream(allValues).anyMatch(t -> Objects.equals(t, token.getValue()));
		}
		return false;
	}

	public boolean peek(TokenType type, TokenType... types) {
		skipEmptyTokens();
		return peekSameLine(type, types);
	}

	public boolean peekSameLine(TokenType type, TokenType... types) {
		if (position < tokens.size()) {
			TokenType[] tokenTypes = ArrayUtils.add(types, type);
			Token token = tokens.get(position);
			return Stream.of(tokenTypes).anyMatch(t -> t == token.getType());
		}
		return false;
	}

	private SyntaxException unexpected(String expected) {
		skipEmptyTokens();
		String found = position < tokens.size() ? "`" + tokens.get(position).getValue() + "`" : "the end of the program";
		return SyntaxException.at(line(), "Expected " + expected + " but found " + found);
	}

	/** The line of the next token, or of the last one at the end of the program. */
	public int line() {
		for (int i = Math.min(position, tokens.size() - 1); i >= 0; i--) {
			Token token = tokens.get(i);
			if (token.getRow() != null && (i == position || !EMPTY_TOKENS.contains(token.getType())))
				return token.getRow();
		}
		return -1;
	}

	/** The line of the last token that was read. */
	public int previousLine() {
		for (int i = Math.min(position, tokens.size()) - 1; i >= 0; i--) {
			if (tokens.get(i).getRow() != null && !EMPTY_TOKENS.contains(tokens.get(i).getType()))
				return tokens.get(i).getRow();
		}
		return -1;
	}

	private static String describe(TokenType type) {
		return switch (type) {
			case Text -> "a text in double quotes";
			case Variable -> "a name";
			case Numeric -> "a number";
			case Keyword -> "a keyword";
			default -> type.name().toLowerCase();
		};
	}

	private void skipEmptyTokens() {
		while (position != tokens.size() && EMPTY_TOKENS.contains(tokens.get(position).getType()))
			position++;
	}

	/**
	 * Get the next raw token without skipping line breaks or comments.
	 * Used for special parsing contexts like #INTENT blocks where whitespace matters.
	 */
	public Token nextRaw() {
		if (position < tokens.size()) {
			return tokens.get(position++);
		}
		throw new SyntaxException("Unexpected end of tokens");
	}

	/**
	 * Check if there are more raw tokens without skipping line breaks or comments.
	 */
	public boolean hasNextRaw() {
		return position < tokens.size();
	}

	/**
	 * Peek at the next raw token without advancing position or skipping.
	 */
	public Token peekRaw() {
		if (position < tokens.size()) {
			return tokens.get(position);
		}
		return null;
	}

}
