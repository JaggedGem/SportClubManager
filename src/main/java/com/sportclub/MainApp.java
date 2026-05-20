package com.sportclub;

import com.sportclub.config.Database;
import com.sportclub.util.AlertUtil;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) {
        try {
            Database.initialize();
            Parent root = FXMLLoader.load(getClass().getResource("/com/sportclub/main-view.fxml"));
            Scene scene = new Scene(root, 1200, 750);
            scene.getStylesheets().add(getClass().getResource("/com/sportclub/style.css").toExternalForm());

            stage.setTitle("Sport Club Manager");
            stage.setMinWidth(1000);
            stage.setMinHeight(650);
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            AlertUtil.showError("Startup Error", "Could not load UI resources.\n" + e.getMessage());
        } catch (Exception e) {
            AlertUtil.showError("Database Error", "Application startup failed.\n" + e.getMessage());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
