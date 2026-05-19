package com.aircraft.production;

import com.aircraft.production.db.Database;
import com.aircraft.production.db.DatabaseConfig;
import com.aircraft.production.ui.MainWindow;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {
    @Override
    public void start(Stage stage) {
        Database database = new Database(DatabaseConfig.load());
        MainWindow mainWindow = new MainWindow(database);

        Scene scene = new Scene(mainWindow, 1280, 760);
        scene.getStylesheets().add(getClass().getResource("/styles/app.css").toExternalForm());
        stage.setTitle("Авиастроительное предприятие");
        stage.setMinWidth(1060);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
