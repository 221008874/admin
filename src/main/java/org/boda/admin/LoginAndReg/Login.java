package org.boda.admin.LoginAndReg;

import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.RotateTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.boda.admin.Data.Model.AdminDataModel;
import org.boda.admin.HelloApplication;
import org.boda.admin.RemoteApiClient.API.AdminAPIImpl;
import org.boda.admin.RemoteApiClient.API.RemoteAdminAPI;
import org.boda.admin.RemoteApiClient.API.ServerConfig;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class Login {

    @FXML private ImageView fullScreen;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;
    @FXML private ImageView wellcome_logo;

    private boolean isFullscreen = false;
    private final DropShadow buttonShadow = new DropShadow();
    private boolean setupCompleted = false;
    private boolean connectionTestPassed = false;

    @FXML
    public void initialize() {
        Platform.runLater(this::checkServerAndSetup);
        setupUI();
    }

    private void setupUI() {
        errorLabel.setVisible(false);
        setupFullscreenButton();
        setupLoginButton();
        setupFieldValidations(); // ADDED: Real-time validation
        usernameField.requestFocus();
    }

    private void setupFullscreenButton() {
        fullScreen.setOnMousePressed(this::handleButtonPress);
        fullScreen.setOnMouseReleased(this::handleButtonRelease);
        fullScreen.setOnMouseEntered(e -> fullScreen.setEffect(buttonShadow));
        fullScreen.setOnMouseExited(e -> fullScreen.setEffect(null));
    }

    private void setupLoginButton() {
        loginButton.setOnMouseEntered(e -> loginButton.setEffect(buttonShadow));
        loginButton.setOnMouseExited(e -> loginButton.setEffect(null));
    }

    // ADDED: Real-time field validations like in Reg
    private void setupFieldValidations() {
        errorLabel.setVisible(false);

        // Email field validation
        usernameField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal.isEmpty()) {
                String emailError = validateEmail(newVal.trim());
                if (emailError != null) {
                    showFieldError(emailError);
                } else {
                    clearFieldError();
                }
            } else {
                clearFieldError();
            }
        });

        // Password field validation
        passwordField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal.isEmpty()) {
                String passwordError = validatePassword(newVal);
                if (passwordError != null) {
                    showFieldError(passwordError);
                } else {
                    clearFieldError();
                }
            } else {
                clearFieldError();
            }
        });
    }

    @FXML
    private void toggleFullscreen(javafx.scene.input.MouseEvent event) {
        Stage stage = (Stage) fullScreen.getScene().getWindow();
        isFullscreen = !isFullscreen;
        stage.setFullScreen(isFullscreen);
        stage.setFullScreenExitHint("Press button again to exit full screen");
        stage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
        animateButtonClick(fullScreen);
    }

    private void animateButtonClick(ImageView button) {
        FadeTransition ft = new FadeTransition(Duration.millis(150), button);
        ft.setFromValue(1.0);
        ft.setToValue(0.7);
        ft.setCycleCount(2);
        ft.setAutoReverse(true);
        ft.play();
    }

    private void handleButtonPress(javafx.scene.input.MouseEvent event) {
        ImageView source = (ImageView) event.getSource();
        source.setScaleX(0.95);
        source.setScaleY(0.95);
    }

    private void handleButtonRelease(javafx.scene.input.MouseEvent event) {
        ImageView source = (ImageView) event.getSource();
        source.setScaleX(1.0);
        source.setScaleY(1.0);
    }

    @FXML
    private void onKeyPressed(KeyEvent event) {
        if (event.getCode() == javafx.scene.input.KeyCode.ENTER) {
            handleLogin();
        }
    }

    private void navigateToDashboard(String screen) throws IOException {
        HelloApplication.setRoot(screen);
    }

    @FXML
    private void handleLogin() {
        String email = usernameField.getText().trim();
        String password = passwordField.getText();

        // Clear previous errors
        errorLabel.setVisible(false);

        // Validate all fields
        String validationError = validateLoginForm(email, password);
        if (validationError != null) {
            showError(validationError);
            return;
        }

        // Show loading state
        setLoginButtonLoading(true);

        new Thread(() -> {
            try {
                System.out.println("🚀 Starting login process...");

                RemoteAdminAPI adminAPI = new AdminAPIImpl();
                AdminDataModel admin = adminAPI.login(email, password);

                System.out.println("✅ Login successful for: " + admin.getEmail());
                System.out.println("🔄 Preparing to navigate...");

                Platform.runLater(() -> {
                    try {
                        System.out.println("📍 Platform.runLater executed");
                        System.out.println("🎯 Attempting HelloApplication.setRoot...");

                        // Simple direct navigation
                        HelloApplication.setRoot("MainBage/Dashboard");

                        System.out.println("🎉 setRoot completed - navigation should have happened");

                    } catch (Exception e) {
                        System.err.println("❌ Navigation exception: " + e.getMessage());
                        e.printStackTrace();
                        showError("Navigation failed: " + e.getMessage());
                        setLoginButtonLoading(false);
                    }
                });

            } catch (Exception e) {
                Platform.runLater(() -> {
                    System.err.println("❌ Login error: " + e.getMessage());
                    String friendlyError = getFriendlyLoginErrorMessage(e.getMessage());
                    showError(friendlyError);
                    setLoginButtonLoading(false);
                });
            }
        }).start();
    }

    // ADDED: Validation methods exactly like in Reg
    private String validateLoginForm(String email, String password) {
        if (email.isEmpty() || password.isEmpty()) {
            return "❌ Email and password are required";
        }

        // Email validation - EXACTLY LIKE IN REG
        String emailError = validateEmail(email);
        if (emailError != null) {
            return emailError;
        }

        // Password validation - EXACTLY LIKE IN REG
        String passwordError = validatePassword(password);
        if (passwordError != null) {
            return passwordError;
        }

        return null; // No errors
    }

    private String validateEmail(String email) {
        if (email.length() < 5) {
            return "❌ Email is too short";
        }

        if (!email.contains("@")) {
            return "❌ Email must contain @ symbol";
        }

        if (!email.contains(".")) {
            return "❌ Email must contain a domain (e.g., .com)";
        }

        // Basic email format validation
        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            return "❌ Please enter a valid email address (e.g., user@example.com)";
        }

        // Check for common mistakes
        if (email.startsWith("@")) {
            return "❌ Email cannot start with @ symbol";
        }

        if (email.endsWith("@")) {
            return "❌ Email cannot end with @ symbol";
        }

        if (email.contains(" ")) {
            return "❌ Email cannot contain spaces";
        }

        return null; // Email is valid
    }

    private String validatePassword(String password) {
        if (password.length() < 6) {
            return "❌ Password must be at least 6 characters long";
        }

        if (password.length() > 50) {
            return "❌ Password is too long (max 50 characters)";
        }

        if (password.contains(" ")) {
            return "❌ Password cannot contain spaces";
        }

        return null; // Password is valid
    }

    private String getFriendlyLoginErrorMessage(String technicalError) {
        if (technicalError == null) return "❌ Login failed";

        if (technicalError.contains("Invalid credentials") || technicalError.contains("401")) {
            return "❌ Invalid email or password";
        } else if (technicalError.contains("Connection refused") || technicalError.contains("connect")) {
            return "❌ Cannot connect to server. Please check if the server is running and try again.";
        } else if (technicalError.contains("Employee not found")) {
            return "❌ No account found with this email";
        } else if (technicalError.contains("timeout") || technicalError.contains("Timeout")) {
            return "❌ Request timed out. Please check your internet connection and try again.";
        } else {
            return "❌ Login failed: " + technicalError;
        }
    }

    private void setLoginButtonLoading(boolean loading) {
        loginButton.setDisable(loading);
        if (loading) {
            loginButton.setText("Logging in...");
            showInfo("🔄 Logging in... Please wait.");
        } else {
            loginButton.setText("Login");
            errorLabel.setVisible(false);
        }
    }

    // ADDED: Visual feedback methods exactly like in Reg
    private void showFieldError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setStyle("-fx-text-fill: #d32f2f; -fx-font-weight: bold;");
    }

    private void clearFieldError() {
        errorLabel.setVisible(false);
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setStyle("-fx-text-fill: #d32f2f; -fx-font-weight: bold;");

        FadeTransition ft = new FadeTransition(Duration.millis(300), errorLabel);
        ft.setFromValue(0.0);
        ft.setToValue(1.0);
        ft.play();
    }

    private void showInfo(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setStyle("-fx-text-fill: #1976d2; -fx-font-weight: bold;");

        FadeTransition ft = new FadeTransition(Duration.millis(300), errorLabel);
        ft.setFromValue(0.0);
        ft.setToValue(1.0);
        ft.play();
    }

    private void clearForm() {
        usernameField.clear();
        passwordField.clear();
        errorLabel.setVisible(false);
    }

    // REST OF YOUR EXISTING CODE (unchanged)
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

    private boolean showServerSetupDialog() {
        Stage dialog = new Stage();
        dialog.initOwner(wellcome_logo.getScene().getWindow());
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
                    connectionTestPassed = true;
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

            ServerConfig.saveConfig(host, port);

            Alert confirm = new Alert(Alert.AlertType.INFORMATION);
            confirm.setTitle("Success");
            confirm.setHeaderText("Server configuration saved");
            confirm.setContentText("The app will now restart to apply the new settings...");
            confirm.showAndWait();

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
            String projectRoot = System.getProperty("user.dir");
            File runScript = new File(projectRoot, "run.bat");

            if (!runScript.exists()) {
                throw new IOException("run.bat not found: " + runScript.getAbsolutePath());
            }

            List<String> command = new ArrayList<>();
            command.add("cmd");
            command.add("/c");
            command.add(runScript.getAbsolutePath());

            System.out.println("🔄 Restarting with: " + String.join(" ", command));

            ProcessBuilder builder = new ProcessBuilder(command);
            builder.directory(runScript.getParentFile());
            builder.inheritIO();
            builder.start();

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