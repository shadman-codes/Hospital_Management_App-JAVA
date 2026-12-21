package org.example.demo;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

final class TablePage<T> {
    final VBox view = new VBox(14);
    final TableView<T> table = new TableView<>();
    final FlowPane actions = new FlowPane(9, 9);
    private final List<Function<T, String>> fields = new ArrayList<>();
    private final FilteredList<T> filtered;

    TablePage(String id, List<T> items, String searchPrompt) {
        view.getStyleClass().add("surface");
        table.setId(id + "-table");
        filtered = new FilteredList<>(FXCollections.observableArrayList(items));
        table.setItems(filtered);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No records to display"));
        table.setPrefHeight(330);
        table.setMinHeight(220);
        VBox.setVgrow(table, Priority.ALWAYS);

        TextField search = new TextField();
        search.setId(id + "-search");
        search.setPromptText(searchPrompt);
        search.setPrefWidth(255);
        Label total = new Label(items.size() + " records");
        total.getStyleClass().add("muted");
        search.textProperty().addListener((obs, old, value) -> {
            String query = value.strip().toLowerCase(Locale.ROOT);
            filtered.setPredicate(item -> fields.stream().anyMatch(f -> {
                String key = f.apply(item);
                return key != null && key.toLowerCase(Locale.ROOT).contains(query);
            }));
            total.setText(filtered.size() + " records");
        });
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox tools = new HBox(10, search, gap, total);
        tools.setAlignment(Pos.CENTER_LEFT);
        actions.setAlignment(Pos.CENTER_LEFT);
        view.getChildren().addAll(tools, table, actions);
    }

    TablePage<T> column(String name, Function<T, String> field) {
        fields.add(field);
        TableColumn<T, String> column = new TableColumn<>(name);
        column.setCellValueFactory(data -> new ReadOnlyStringWrapper(field.apply(data.getValue())));
        column.setMinWidth(80);
        table.getColumns().add(column);
        return this;
    }

    T selected() {
        T item = table.getSelectionModel().getSelectedItem();
        if (item == null) throw new IllegalStateException("Select a row first");
        return item;
    }

    void add(Button... buttons) {
        actions.getChildren().addAll(buttons);
    }
}
