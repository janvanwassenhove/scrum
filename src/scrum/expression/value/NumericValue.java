package scrum.expression.value;

import scrum.exception.ImpedimentCode;
import scrum.exception.ScrumRuntimeException;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * A decimal number, so that 0.1 + 0.2 is 0.3. Calculations use 34 digits. What a program sees (printing, comparing)
 * is rounded to 15 digits, so that 1 / 3 * 3 is 1. Whole numbers are never rounded.
 */
public class NumericValue extends ComparableValue<Double> {
    private static final MathContext PRECISION = MathContext.DECIMAL128;
    private static final int VISIBLE_DIGITS = 15;
    private static final BigDecimal LARGEST = BigDecimal.valueOf(9007199254740991L);

    private final BigDecimal exact;

    public NumericValue(Double value) {
        this(BigDecimal.valueOf(value));
    }

    public NumericValue(BigDecimal value) {
        super(visible(value).doubleValue());
        this.exact = value;
    }

    /** The result of a calculation, or an impediment when it is too large. */
    public static NumericValue of(BigDecimal value) {
        if (isTooLarge(value))
            throw ScrumRuntimeException.of(ImpedimentCode.SCRUM_RUNTIME_ARITH_001, tooLarge());
        return new NumericValue(value);
    }

    public static boolean isTooLarge(BigDecimal value) {
        return value.abs().compareTo(LARGEST) > 0;
    }

    public static String tooLarge() {
        return "This number is too large. SCRUM counts exactly up to " + LARGEST;
    }

    public NumericValue plus(NumericValue other) {
        return of(exact.add(other.exact, PRECISION));
    }

    public NumericValue minus(NumericValue other) {
        return of(exact.subtract(other.exact, PRECISION));
    }

    public NumericValue times(NumericValue other) {
        return of(exact.multiply(other.exact, PRECISION));
    }

    public NumericValue dividedBy(NumericValue other) {
        return of(exact.divide(other.divisor(), PRECISION));
    }

    /** How many times the other number fits in this one, rounded down. */
    public NumericValue wholeTimes(NumericValue other) {
        return of(visible(exact.divide(other.divisor(), PRECISION)).setScale(0, RoundingMode.FLOOR));
    }

    public NumericValue remainderOf(NumericValue other) {
        BigDecimal divisor = other.divisor();
        if (exact.abs().compareTo(divisor.abs()) < 0)
            return this;
        // more digits than a result can have: a large number divided by a very small one
        return of(exact.remainder(divisor));
    }

    private BigDecimal divisor() {
        if (exact.signum() == 0)
            throw ScrumRuntimeException.of(ImpedimentCode.SCRUM_RUNTIME_ARITH_001, "Division by zero is not allowed");
        return exact;
    }

    private static BigDecimal visible(BigDecimal value) {
        int digitsBeforePoint = value.precision() - value.scale();
        int decimals = Math.max(0, VISIBLE_DIGITS - digitsBeforePoint);
        return value.scale() > decimals ? value.setScale(decimals, RoundingMode.HALF_EVEN) : value;
    }

    @Override
    public String toString() {
        BigDecimal value = visible(exact);
        return value.signum() == 0 ? "0" : value.stripTrailingZeros().toPlainString();
    }
}
