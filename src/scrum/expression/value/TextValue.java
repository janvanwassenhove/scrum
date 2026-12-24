package scrum.expression.value;

import scrum.context.Rehearsal;

public class TextValue extends ComparableValue<String> {
    public TextValue(String value) {
        super(value);
    }

    public static TextValue join(Value<?> left, Value<?> right) {
        String text = left.toString() + right;
        Rehearsal.checkSize(text.length());
        return new TextValue(text);
    }
}
