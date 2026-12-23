package storage;

import java.math.BigDecimal;

public final class Checks {
    private Checks() {}

    public static String text(String value, String field) {
        if (value == null || value.isBlank())
            throw new IllegalArgumentException(field + " is required");
        return value.strip();
    }

    public static BigDecimal money(BigDecimal value) {
        if (required(value).signum() < 0)
            throw new IllegalArgumentException("Negative amount");
        try {
            return value.setScale(2);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Use at most two decimal places", e);
        }
    }

    public static int positive(int value) {
        if (value <= 0) throw new IllegalArgumentException("Expected a positive number");
        return value;
    }

    public static String amountText(String input) {
        String value = text(input, "Amount");
        int dots = 0;
        int digits = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '.') dots++;
            else if (c >= '0' && c <= '9') digits++;
            else throw new IllegalArgumentException("Enter a nonnegative amount such as 250.50");
        }
        if (dots > 1 || digits == 0)
            throw new IllegalArgumentException("Enter an amount such as 250.50");
        return value;
    }

    public static BigDecimal parseMoney(String value) {
        return money(new BigDecimal(amountText(value)));
    }

    public static <T> T required(T value) {
        if (value == null) throw new IllegalArgumentException("Missing required value");
        return value;
    }
}
