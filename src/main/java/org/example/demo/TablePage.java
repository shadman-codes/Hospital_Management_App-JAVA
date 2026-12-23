package org.example.demo;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

final class TablePage<T> {
    final VBox view = new VBox(14);
    final TableView<T> table = new TableView<>();
    final FlowPane actions = new FlowPane(9, 9);
    private final List<Function<T, String>> fields = new ArrayList<>();
    private final javafx.collections.ObservableList<T> rows;
    private final FilteredList<T> filtered;

    TablePage(String id, List<T> items, String searchPrompt) {
        view.getStyleClass().add("surface");
        table.setId(id + "-table");
        rows = FXCollections.observableArrayList(items);
        filtered = new FilteredList<>(rows);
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
        total.setId(id + "-count");
        total.textProperty().bind(javafx.beans.binding.Bindings.size(filtered).asString("%d records"));
        search.textProperty().addListener((obs, old, value) -> {
            String query = value.strip().toLowerCase();
            filtered.setPredicate(item -> {
                for (Function<T, String> field : fields) {
                    String key = field.apply(item);
                    if (key != null && key.toLowerCase().contains(query)) return true;
                }
                return false;
            });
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

    void setItems(List<T> items) {
        table.getSelectionModel().clearSelection();
        rows.setAll(items);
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
