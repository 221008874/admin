// File: HelloController.java
package org.boda.admin;

import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.RotateTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.boda.admin.RemoteApiClient.API.AdminAPIImpl;
import org.boda.admin.RemoteApiClient.API.RemoteAdminAPI;
import org.boda.admin.RemoteApiClient.API.ServerConfig;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class HelloController {

    @FXML
    private ImageView wellcome_logo;
    private boolean setupCompleted = false;

    @FXML
    public void initialize() {
        // Fade-in Animation
        FadeTransition fadeIn = new FadeTransition(Duration.seconds(1), wellcome_logo);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.setCycleCount(1);
        fadeIn.setAutoReverse(false);

        // Rotation Animation
        RotateTransition rotate = new RotateTransition(Duration.seconds(5), wellcome_logo);
        rotate.setByAngle(360);
        rotate.setCycleCount(Timeline.INDEFINITE);
        rotate.setAutoReverse(true);

        // Start animations
        fadeIn.play();
        rotate.play();


        Platform.runLater(this::checkServerAndSetup);

        // After 5 seconds: stop animation and navigate
        Timeline navigationTimeline = new Timeline(new KeyFrame(Duration.seconds(5), event -> {
            try {
                RemoteAdminAPI adminAPI = new AdminAPIImpl();
                if (adminAPI.isAdminExists()) {
                    HelloApplication.setRoot("Login");
                } else {
                    HelloApplication.setRoot("Reg");
                }
            } catch (IOException e) {
                e.printStackTrace();
                // Fallback to registration
                try {
                    HelloApplication.setRoot("Reg");
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            }
        }));
        navigationTimeline.play();
    }

    private void checkServerAndSetup() {
        String host = ServerConfig.getServerHost();
        String port = ServerConfig.getServerPort();
        System.out.println("🔍 Checking server: http://" + host + ":" + port + "/api/health");

        boolean reachable = ServerConfig.isServerReachable();
        System.out.println("📡 Server reachable? " + reachable);

        if (!reachable) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Server Not Found");
            alert.setHeaderText("Could not connect to the server");
            alert.setContentText(
                    "This might be your first time using the app,\n" +
                            "or the server IP has changed.\n\n" +
                            "You must configure the server IP before proceeding."
            );
            alert.showAndWait();

            if (!showServerSetupDialog()) {
                Stage stage = (Stage) wellcome_logo.getScene().getWindow();
                if (stage != null) stage.close();
            }
        } else {
            System.out.println("✅ Server is reachable — skipping setup dialog");
        }
    }
    private boolean connectionTestPassed = false;
    private boolean showServerSetupDialog() {
        Stage dialog = new Stage();
        dialog.initOwner(wellcome_logo.getScene().getWindow()); // Replace with actual stage
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Configure Server");
        dialog.setResizable(false);

        VBox vbox = new VBox(15);
        vbox.setPadding(new Insets(20));
        vbox.setStyle("-fx-font-size: 14px;");

        TextField hostField = new TextField(ServerConfig.getServerHost());
        hostField.setPromptText("e.g., 192.168.1.100");
        hostField.setPrefWidth(250);

        TextField portField = new TextField(ServerConfig.getServerPort());
        portField.setPromptText("Default: 8080");

        Button testBtn = new Button("Test Connection");
        testBtn.setOnAction(e -> {
            String host = hostField.getText().trim();
            String port = portField.getText().trim();
            if (port.isEmpty()) port = "8080";

            try {
                URL url = new URL("http://" + host + ":" + port + "/api/health");
                HttpURLConnection con = (HttpURLConnection) url.openConnection();
                con.setConnectTimeout(3000);
                int code = con.getResponseCode();
                if (code == 200 || code == 401 || code == 403) {
                    new Alert(Alert.AlertType.INFORMATION, "✅ Connected successfully!").show();
                    connectionTestPassed = true; // ✅ Mark as tested
                } else {
                    new Alert(Alert.AlertType.WARNING, "⚠️ Server responded with: " + code).show();
                    connectionTestPassed = false;
                }
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "❌ Failed to connect: " + ex.getMessage()).show();
                connectionTestPassed = false;
            }
        });

        Button saveBtn = new Button("Save & Restart");
        saveBtn.setStyle("-fx-font-weight: bold;");
        saveBtn.setOnAction(e -> {
            String host = hostField.getText().trim();
            String port = portField.getText().trim();
            port = port.isEmpty() ? "8080" : port;

            if (host.isEmpty()) {
                new Alert(Alert.AlertType.ERROR, "❌ Server IP address is required!").show();
                return;
            }
            if (!connectionTestPassed) {
                new Alert(Alert.AlertType.WARNING, "Please test the connection before saving.").show();
                return;
            }
            // Optional: Only allow save if test was successful
            // Add a boolean flag if needed: testSuccess = true after test

            // Save config
            ServerConfig.saveConfig(host, port);

            // Show confirmation
            Alert confirm = new Alert(Alert.AlertType.INFORMATION);
            confirm.setTitle("Success");
            confirm.setHeaderText("Server configuration saved");
            confirm.setContentText("The app will now restart to apply the new settings...");
            confirm.showAndWait();

            // Restart the app
            launchAppAgain();
        });

        HBox buttons = new HBox(10, testBtn, saveBtn);

        vbox.getChildren().addAll(
                new Label("Please configure the server address:"),
                new Label("Server IP:"),
                hostField,
                new Label("Port:"),
                portField,
                buttons
        );

        Scene scene = new Scene(vbox, 400, 250);
        dialog.setScene(scene);
        dialog.showAndWait();
        return setupCompleted;
    }


    private void launchAppAgain() {
        try {
            // Get project root (where run.bat is located)
            String projectRoot = System.getProperty("user.dir");
            File runScript = new File(projectRoot, "run.bat");

            if (!runScript.exists()) {
                throw new IOException("run.bat not found: " + runScript.getAbsolutePath());
            }

            // Command: cmd /c "D:\proj\doctor\run.bat"
            List<String> command = new ArrayList<>();
            command.add("cmd");
            command.add("/c");
            command.add(runScript.getAbsolutePath());

            System.out.println("🔄 Restarting with: " + String.join(" ", command));

            // Start the script
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.directory(runScript.getParentFile()); // Run from project root
            builder.inheritIO(); // Show output (e.g., server logs)
            builder.start();

            // Exit current app
            Platform.exit();
            System.exit(0);

        } catch (Exception e) {
            e.printStackTrace();
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Restart Failed");
                alert.setHeaderText("Could not restart the app");
                alert.setContentText(
                        "Please close the app manually and run 'run.bat' to restart.\n\n" +
                                "Error: " + e.getMessage()
                );
                alert.showAndWait();
                Platform.exit();
                System.exit(0);
            });
        }
    }
}