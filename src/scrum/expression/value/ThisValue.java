package scrum.expression.value;

import scrum.context.ClassInstanceContext;
import scrum.exception.ExecutionException;

public class ThisValue extends Value<ClassValue> {

    public static final ThisValue THIS_INSTANCE = new ThisValue();

    public ThisValue() {
        super(null);
    }

    @Override
    public ClassValue getValue() {
        return ClassInstanceContext.getValue();
    }

    @Override
    public String toString() {
        return getValue().toString();
    }

    /** The epic itself, so that `this` still means the same when it is given to another story. */
    @Override
    public Value<?> evaluate() {
        if (getValue() == null)
            throw new ExecutionException("`this` only exists inside a USER STORY of an EPIC");
        return getValue();
    }
}
