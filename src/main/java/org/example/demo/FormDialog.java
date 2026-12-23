package org.example.demo;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

final class FormDialog {
    interface Action {
        void run() throws Exception;
    }

    private final Dialog<ButtonType> dialog = new Dialog<>();
    private final GridPane grid = new GridPane();
    private final Label error = new Label();
    private int row;

    FormDialog(Window owner, String title) {
        dialog.initOwner(owner);
        dialog.setTitle(title);
        dialog.setHeaderText(title);
        dialog.getDialogPane().getStylesheets().add(
                FormDialog.class.getResource("hospital.css").toExternalForm());
        dialog.getDialogPane().getStyleClass().add("form-dialog");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().setPrefWidth(560);

        grid.setHgap(18);
        grid.setVgap(12);
        grid.setPadding(new Insets(8, 2, 8, 2));
        ColumnConstraints labels = new ColumnConstraints();
        labels.setPercentWidth(34);
        ColumnConstraints controls = new ColumnConstraints();
        controls.setPercentWidth(66);
        controls.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labels, controls);

        error.getStyleClass().add("error-text");
        error.setWrapText(true);
        VBox content = new VBox(12, grid, this.controls, error);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(430);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        dialog.getDialogPane().setContent(scroll);
    }

    private void add(String label, Control control, String id) {
        Label fieldLabel = new Label(label);
        fieldLabel.setWrapText(true);
        fieldLabel.setLabelFor(control);
        control.setId(id);
        control.setMaxWidth(Double.MAX_VALUE);
        grid.add(fieldLabel, 0, row);
        grid.add(control, 1, row++);
    }

    private final HBox controls = new HBox(8);

    VBox options() {
        VBox choices = new VBox(5);
        grid.add(choices, 0, row++, 2, 1);
        return choices;
    }

    void notice(String message) {
        Label note = new Label(message);
        note.setWrapText(true);
        grid.add(note, 0, row++, 2, 1);
    }

    void removeLastRows(int count) {
        for (int i = 0; i < count; i++) {
            int last = grid.getChildren().size() - 1;
            grid.getChildren().remove(last);
            grid.getChildren().remove(last - 1);
            row--;
        }
    }

    void button(String caption, String id, Runnable handler) {
        Button button = new Button(caption);
        button.setId(id);
        button.setOnAction(event -> handler.run());
        controls.getChildren().add(button);
    }

    TextField text(String label, String id, String initial) {
        TextField field = new TextField(initial == null ? "" : initial);
        add(label, field, id);
        return field;
    }

    PasswordField password(String label, String id) {
        PasswordField field = new PasswordField();
        add(label, field, id);
        return field;
    }

    TextArea notes(String label, String id, String initial) {
        TextArea field = new TextArea(initial);
        field.setPrefRowCount(3);
        field.setWrapText(true);
        add(label, field, id);
        return field;
    }

    ComboBox<String> editableChoice(String label, String id) {
        ComboBox<String> box = new ComboBox<>();
        box.setEditable(true);
        add(label, box, id);
        return box;
    }

    <T> ComboBox<T> choice(String label, String id, List<T> values, Function<T, String> display) {
        ComboBox<T> combo = new ComboBox<>(FXCollections.observableArrayList(values));
        combo.setPromptText("Select " + label.toLowerCase());
        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(T item) {
                return item == null ? "" : display.apply(item);
            }

            @Override
            public T fromString(String value) {
                return null;
            }
        });

        add(label, combo, id);
        return combo;
    }

    <T extends Enum<T>> ComboBox<T> choices(String label, String id, T[] values) {
        return choice(label, id, Arrays.asList(values), Enum::name);
    }

    static String required(TextInputControl field, String label) {
        return storage.Checks.text(field.getText(), label);
    }

    static <T> T selected(ComboBox<T> field, String label) {
        T value = field.getValue();
        if (value == null) throw new IllegalArgumentException("Select " + label);
        return value;
    }

    static BigDecimal amount(TextField field) {
        return storage.Checks.money(new BigDecimal(storage.Checks.amountText(field.getText())));
    }

    static int number(TextField field, int min, int max) {
        int value;
        try {
            value = Integer.parseInt(required(field, "Number"));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a valid whole number");
        }
        if (value < min || value > max)
            throw new IllegalArgumentException("Enter a number between " + min + " and " + max);
        return value;
    }

    DatePicker calendar(String title, String id, LocalDate initial, boolean birth) {
        DatePicker picker = new DatePicker(initial);
        picker.setPromptText("YYYY-MM-DD");
        picker.setConverter(new javafx.util.converter.LocalDateStringConverter(
                DateTimeFormatter.ISO_LOCAL_DATE, DateTimeFormatter.ISO_LOCAL_DATE));
        picker.setDayCellFactory(calendar -> new DateCell() {
            @Override
            public void updateItem(LocalDate day, boolean empty) {
                super.updateItem(day, empty);
                setDisable(empty || day == null || (birth ? day.isAfter(LocalDate.now()) : day.isBefore(LocalDate.now())));
            }
        });
        add(title, picker, id);
        return picker;
    }

    static LocalDate selectedDate(DatePicker picker) {
        String value = picker.getEditor().getText().strip();
        if (value.isEmpty()) throw new IllegalArgumentException("Choose a date from the calendar.");
        return LocalDate.parse(value);
    }

    static LocalDateTime time(DatePicker day, TextField time) {
        LocalDate date = selectedDate(day);
        LocalTime clock = LocalTime.parse(required(time, "Time"),
                DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(java.time.format.ResolverStyle.STRICT));
        return date.atTime(clock);
    }

    static char[] confirmed(PasswordField value, PasswordField repeat) {
        String password = value.getText();
        if (password.length() < 8 || !password.equals(repeat.getText()))
            throw new IllegalArgumentException("Passwords must match and contain at least 8 characters");
        return password.toCharArray();
    }

    void show(Action action) throws IOException {
        show("Save", action);
    }

    void show(String caption, Action action) throws IOException {
        Button submit = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        submit.setId("form-submit");
        submit.setText(caption);
        submit.getStyleClass().add("primary-button");
        IOException[] storageError = new IOException[1];
        submit.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                action.run();
            } catch (IOException e) {
                storageError[0] = e;
            } catch (Exception e) {
                event.consume();
                if (e instanceof NumberFormatException) error.setText("Enter a valid whole number.");
                else if (e instanceof java.time.DateTimeException)
                    error.setText("Use a real date (yyyy-MM-dd) and, for visits, a time (HH:mm).");
                else error.setText(e.getMessage() == null ? "Check the entered information" : e.getMessage());
            }
        });
        dialog.showAndWait();
        if (storageError[0] != null) throw storageError[0];
    }
}
