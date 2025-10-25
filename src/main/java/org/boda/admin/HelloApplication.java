// File: HelloApplication.java
package org.boda.admin;


//mvn clean compile
//mvn package

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;


import java.io.FileNotFoundException;
import java.io.IOException;

import java.sql.SQLException;
import java.time.LocalDate;



public class HelloApplication extends Application {

    private static Scene scene;
    private static String currentUserRole;
    private static String currentUserName;
    @Override
    public void start(Stage primaryStage) {


        try {

            // Load the initial view
            scene = new Scene(loadFXML("hello-view"), 1300, 750);
            primaryStage.setScene(scene);
            primaryStage.setTitle("Dr. Mostafa Clinic Management System");
            primaryStage.setResizable(true);
            primaryStage.setMaximized(true); // Better than full screen

            primaryStage.show();



        } catch (IOException e) {
            showStartupError(primaryStage, e);
        }

        //Process serverProcess = ServerStarter.startServer();
        // ✅ Stop server when app closes



// Start auto-sync

        // Optional: Stop server when app closes

    }

    /**
     * Dynamically changes the root of the current scene to a new FXML file.
     *
     * @param fxml The name of the FXML file (without .fxml extension)
     * @throws IOException If the FXML file cannot be loaded
     */
    public static void setRoot(String fxml) throws IOException {
        scene.setRoot(loadFXML(fxml));
    }

    /**
     * Loads an FXML file and returns its root node.
     *
     * @param fxml The name of the FXML file (without .fxml extension)
     * @return The root node of the loaded FXML file
     * @throws IOException If the FXML file cannot be found or loaded
     */
    private static Parent loadFXML(String fxml) throws IOException {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("/org/boda/admin/" + fxml + ".fxml"));
            if (fxmlLoader.getLocation() == null) {
                throw new FileNotFoundException("FXML file not found: " + fxml + ".fxml");
            }
            return fxmlLoader.load();
        } catch (FileNotFoundException e) {
            throw new IOException("Resource not found: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new IOException("Failed to load FXML: " + fxml, e);
        }
    }

    /**
     * Sets the current logged-in user.
     *
     * @param role Role of the user (e.g., "Doctor", "Secretary")
     * @param name Name of the user
     */
    public static void setCurrentUser(String role, String name) {
        currentUserRole = role;
        currentUserName = name;
    }

    public static String getCurrentUserRole() { return currentUserRole; }
    public static String getCurrentUserName() { return currentUserName; }

    /**
     * Shows a startup error dialog if the app fails to launch.
     */
    private void showStartupError(Stage owner, Exception e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Application Error");
        alert.setHeaderText("Failed to start the application");
        alert.setContentText("An error occurred during startup. Please check logs or reinstall the app.");
        alert.initOwner(owner);
        alert.showAndWait();
        System.exit(1);
    }


    private void showInfo(String title, String message, Stage owner) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.initOwner(owner);
        alert.showAndWait();
    }

    private void showError(String title, String message, Stage owner) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.initOwner(owner);
        alert.showAndWait();
    }

    public static void main(String[] args) throws SQLException {


        launch(args);
    }
}