package scrum.expression.value;

import scrum.exception.ImpedimentCode;
import scrum.exception.ScrumRuntimeException;

import java.math.BigDecimal;

public class NumericValue extends ComparableValue<Double> {
    /** Above this a double skips whole numbers, so the answer would be silently wrong. */
    private static final double LARGEST = 9007199254740991d;

    public NumericValue(Double value) {
        super(value);
    }

    /** The result of a calculation, or an impediment when it cannot be exact. */
    public static NumericValue exact(double value) {
        if (!isExact(value))
            throw ScrumRuntimeException.of(ImpedimentCode.SCRUM_RUNTIME_ARITH_001, tooLarge());
        return new NumericValue(value);
    }

    public static boolean isExact(double value) {
        return Math.abs(value) <= LARGEST; // also false for NaN
    }

    public static String tooLarge() {
        return "This number is too large. SCRUM counts exactly up to " + (long) LARGEST;
    }

    @Override
    public String toString() {
        double value = getValue();
        if (!isExact(value))
            return super.toString();
        return value % 1 == 0 ? String.valueOf((long) value) : BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
