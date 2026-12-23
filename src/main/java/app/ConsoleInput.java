package app;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

final class ConsoleInput {
    private final Scanner scanner = new Scanner(System.in);

    String line(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) throw new NoSuchElementException("Input ended");
        return scanner.nextLine().trim();
    }

    String text(String prompt) {
        return storage.Checks.text(line(prompt), prompt.replace(": ", ""));
    }

    char[] password(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) throw new NoSuchElementException("Input ended");
        return scanner.nextLine().toCharArray();
    }

    char[] newPassword() {
        char[] value = password("New password (at least 8 characters): ");
        char[] confirmation = password("Confirm password: ");
        boolean matches = Arrays.equals(value, confirmation);
        Arrays.fill(confirmation, '\0');
        if (!matches || value.length < 8) {
            Arrays.fill(value, '\0');
            throw new IllegalArgumentException("Passwords must match and have at least 8 characters");
        }
        return value;
    }

    int number(String prompt, int min, int max) {
        int value = Integer.parseInt(line(prompt));
        if (value < min || value > max)
            throw new IllegalArgumentException("Enter a number from " + min + " to " + max);
        return value;
    }

    BigDecimal money(String prompt) {
        return storage.Checks.money(new BigDecimal(storage.Checks.amountText(line(prompt))));
    }

    LocalDate date(String prompt) {
        return LocalDate.parse(text(prompt));
    }

    LocalDateTime dateTime() {
        DateTimeFormatter format = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
                .withResolverStyle(java.time.format.ResolverStyle.STRICT);
        return LocalDateTime.parse(text("Time (yyyy-MM-dd HH:mm): "), format);
    }

    <T extends Enum<T>> T chooseEnum(String title, T[] items) {
        System.out.println(title);
        for (int i = 0; i < items.length; i++) {
            System.out.println((i + 1) + ". " + items[i]);
        }
        int choice = number("Select (0 to cancel): ", 0, items.length);
        if (choice == 0) throw new IllegalArgumentException("Cancelled");
        return items[choice - 1];
    }
}
