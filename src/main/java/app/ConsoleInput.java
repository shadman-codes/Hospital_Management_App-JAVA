package app;

import java.io.Console;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;

final class ConsoleInput {
    private final Console console = System.console();
    private final Scanner scanner = console == null ? new Scanner(System.in) : null;

    String line(String prompt) {
        String value;
        if (console != null) {
            value = console.readLine("%s", prompt);
        } else {
            System.out.print(prompt);
            value = scanner.hasNextLine() ? scanner.nextLine() : null;
        }
        if (value == null) throw new NoSuchElementException("Input ended");
        return value.trim();
    }

    String text(String prompt) {
        return storage.Checks.text(line(prompt), prompt.replace(": ", ""));
    }

    char[] password(String prompt) {
        if (console == null) {
            System.out.println("Password input is visible in this console. Use the GUI for masked input.");
            System.out.print(prompt);
            if (!scanner.hasNextLine()) throw new NoSuchElementException("Input ended");
            return scanner.nextLine().toCharArray();
        }
        char[] value = console.readPassword("%s", prompt);
        if (value == null) throw new NoSuchElementException("Input ended");
        return value;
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

    <T> T choose(String title, List<T> items, Function<T, String> label) {
        if (items.isEmpty()) throw new IllegalStateException("No " + title + " available");
        System.out.println("\n" + title);
        for (int i = 0; i < items.size(); i++) {
            System.out.println((i + 1) + ". " + label.apply(items.get(i)));
        }
        int choice = number("Select (0 to cancel): ", 0, items.size());
        if (choice == 0) throw new IllegalArgumentException("Cancelled");
        return items.get(choice - 1);
    }

    <T extends Enum<T>> T chooseEnum(String title, T[] items) {
        return choose(title, Arrays.asList(items), Enum::name);
    }
}
