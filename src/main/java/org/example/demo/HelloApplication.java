package org.example.demo;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.nio.file.Path;

public class HelloApplication extends Application {
    public HelloApplication() {}

    private HelloController controller;

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("hello-view.fxml"));
        Scene scene = new Scene(loader.load(), 1180, 760);
        scene.getStylesheets().add(getClass().getResource("hospital.css").toExternalForm());
        controller = loader.getController();
        stage.setTitle("Hospital Management System");
        stage.setMinWidth(970);
        stage.setMinHeight(640);
        stage.setScene(scene);
        controller.open(Path.of("data"));
        stage.show();
    }

    @Override
    public void stop() throws Exception {
        if (controller != null) controller.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
