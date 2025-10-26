package org.boda.admin.LoginAndReg;

import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.MouseEvent;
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
import java.util.ArrayList;
import java.util.List;

public class Reg {
    private boolean setupCompleted = false;

    // UI Components
    @FXML private ImageView fullScreen;
    @FXML private TextField fullNameField;
    @FXML private TextField emailField;
    @FXML private TextField passwordField1;
    @FXML private TextField phoneField;
    @FXML private Label errorLabel;

    // Remote API service
    private boolean isFullscreen = false;
    private final DropShadow buttonShadow = new DropShadow();
    private boolean connectionTestPassed = false;

    @FXML
    private void initialize() {
        Platform.runLater(this::checkServerAndSetup);
        setupUI();
    }

    private void checkServerAndSetup() {
        String host = ServerConfig.getServerHost();
        String port = ServerConfig.getServerPort();
        System.out.println("🔍 Checking server: http://" + host + ":" + port + "/api/employee/health");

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
                Stage stage = (Stage) phoneField.getScene().getWindow();
                if (stage != null) stage.close();
            }
        } else {
            System.out.println("✅ Server is reachable — checking if admin exists");
            checkIfAdminExists();
        }
    }

    private void checkIfAdminExists() {
        new Thread(() -> {
            try {
                RemoteAdminAPI adminAPI = new AdminAPIImpl();
                boolean adminExists = adminAPI.isAdminExists();

                Platform.runLater(() -> {
                    if (adminExists) {
                        System.out.println("✅ Admin already exists - redirecting to login");
                        try {
                            showLoginScreen();
                        } catch (IOException e) {
                            showError("Failed to redirect to login: " + e.getMessage());
                        }
                    } else {
                        System.out.println("👤 No admin found - proceeding with registration");
                        setFormEnabled(true);
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    System.err.println("❌ Error checking admin existence: " + e.getMessage());
                    showError("Failed to check admin status: " + e.getMessage());
                    setFormEnabled(true); // Enable form even if check fails
                });
            }
        }).start();
    }

    private void setupUI() {
        errorLabel.setVisible(false);
        setupFullscreenButton();
        setupFieldValidations();
        setFormEnabled(false); // Disable form until we check admin existence
    }

    @FXML
    private void handleRegister() {
        String name = fullNameField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField1.getText();
        String phone = phoneField.getText().trim();

        // Clear previous errors
        errorLabel.setVisible(false);

        // Validate all fields
        String validationError = validateForm(name, email, password, phone);
        if (validationError != null) {
            showError(validationError);
            return;
        }

        // Show loading state
        setFormDisabled(true);

        new Thread(() -> {
            try {
                System.out.println("🚀 Starting registration process...");
                RemoteAdminAPI adminAPI = new AdminAPIImpl();
                AdminDataModel admin = new AdminDataModel(name, email, password, phone);

                System.out.println("📝 Registration data:");
                System.out.println("Name: " + name);
                System.out.println("Email: " + email);
                System.out.println("Password length: " + password.length());
                System.out.println("Phone: " + phone);

                AdminDataModel registeredAdmin = adminAPI.registerFirstAdmin(admin);

                Platform.runLater(() -> {
                    showSuccess("✅ Admin registered successfully! Redirecting to login...");

                    // Add a small delay before redirecting
                    new Thread(() -> {
                        try {
                            Thread.sleep(1500); // 1.5 second delay
                            Platform.runLater(() -> {
                                try {
                                    showLoginScreen();
                                } catch (IOException e) {
                                    showError("Failed to navigate to login: " + e.getMessage());
                                }
                            });
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    }).start();
                });

            } catch (Exception e) {
                Platform.runLater(() -> {
                    System.err.println("❌ REGISTRATION ERROR: " + e.getMessage());
                    e.printStackTrace();

                    String errorMessage = getFriendlyErrorMessage(e.getMessage());
                    showError(errorMessage);
                    setFormEnabled(true);
                });
            }
        }).start();
    }

    private String validateForm(String name, String email, String password, String phone) {
        // Check for empty fields
        if (name.isEmpty() || email.isEmpty() || password.isEmpty() || phone.isEmpty()) {
            return "❌ All fields are required";
        }

        // Name validation
        if (name.length() < 2) {
            return "❌ Name must be at least 2 characters long";
        }

        if (!name.matches("^[a-zA-Z\\s]+$")) {
            return "❌ Name can only contain letters and spaces";
        }

        // Email validation
        String emailError = validateEmail(email);
        if (emailError != null) {
            return emailError;
        }

        // Password validation
        String passwordError = validatePassword(password);
        if (passwordError != null) {
            return passwordError;
        }

        // Phone validation
        String phoneError = validatePhone(phone);
        if (phoneError != null) {
            return phoneError;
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

        // Optional: Add more password strength checks
        if (!password.matches(".*[A-Z].*")) {
            return "❌ Password should contain at least one uppercase letter";
        }

        if (!password.matches(".*[a-z].*")) {
            return "❌ Password should contain at least one lowercase letter";
        }

        if (!password.matches(".*\\d.*")) {
            return "❌ Password should contain at least one number";
        }

        return null; // Password is valid
    }

    private String validatePhone(String phone) {
        if (phone.length() < 10) {
            return "❌ Phone number must be at least 10 digits";
        }

        if (phone.length() > 15) {
            return "❌ Phone number is too long";
        }

        if (!phone.matches("\\d+")) {
            return "❌ Phone number can only contain digits";
        }

        return null; // Phone is valid
    }

    private String getFriendlyErrorMessage(String technicalError) {
        if (technicalError == null) {
            return "❌ An unknown error occurred";
        }

        // Map technical errors to user-friendly messages
        if (technicalError.contains("Email already exists")) {
            return "❌ This email is already registered. Please use a different email.";
        } else if (technicalError.contains("Invalid credentials") || technicalError.contains("401")) {
            return "❌ Invalid email or password";
        } else if (technicalError.contains("Connection refused") || technicalError.contains("connect")) {
            return "❌ Cannot connect to server. Please check if the server is running and try again.";
        } else if (technicalError.contains("must be a well-formed email address")) {
            return "❌ Please enter a valid email address (e.g., user@example.com)";
        } else if (technicalError.contains("timeout") || technicalError.contains("Timeout")) {
            return "❌ Request timed out. Please check your internet connection and try again.";
        } else if (technicalError.contains("Validation failed")) {
            return "❌ Please check your information and try again.";
        } else {
            // Return a generic but friendly message for unknown errors
            return "❌ Registration failed: " + technicalError;
        }
    }

    private void setFormEnabled(boolean enabled) {
        fullNameField.setDisable(!enabled);
        emailField.setDisable(!enabled);
        passwordField1.setDisable(!enabled);
        phoneField.setDisable(!enabled);
    }

    private void setFormDisabled(boolean disabled) {
        setFormEnabled(!disabled);

        if (disabled) {
            showInfo("🔄 Registering... Please wait.");
        } else {
            errorLabel.setVisible(false);
        }
    }

    private void showLoginScreen() throws IOException {
        HelloApplication.setRoot("LoginAndReg/Login");
    }

    private void setupFullscreenButton() {
        fullScreen.setOnMousePressed(this::handleButtonPress);
        fullScreen.setOnMouseReleased(this::handleButtonRelease);
        fullScreen.setOnMouseEntered(e -> fullScreen.setEffect(buttonShadow));
        fullScreen.setOnMouseExited(e -> fullScreen.setEffect(null));
    }

    private void setupFieldValidations() {
        errorLabel.setVisible(false);

        // Email field validation
        emailField.textProperty().addListener((obs, oldVal, newVal) -> {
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
        passwordField1.textProperty().addListener((obs, oldVal, newVal) -> {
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

        // Phone field validation
        phoneField.textProperty().addListener((obs, oldVal, newVal) -> {
            // Only allow digits
            if (!newVal.matches("\\d*")) {
                phoneField.setText(newVal.replaceAll("[^\\d]", ""));
            }

            if (!newVal.isEmpty()) {
                String phoneError = validatePhone(newVal);
                if (phoneError != null) {
                    showFieldError(phoneError);
                } else {
                    clearFieldError();
                }
            } else {
                clearFieldError();
            }
        });

        // Name field validation
        fullNameField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal.isEmpty() && newVal.length() < 2) {
                showFieldError("❌ Name must be at least 2 characters");
            } else if (!newVal.isEmpty() && !newVal.matches("^[a-zA-Z\\s]*$")) {
                showFieldError("❌ Name can only contain letters and spaces");
            } else {
                clearFieldError();
            }
        });
    }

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

    private void showSuccess(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setStyle("-fx-text-fill: #388e3c; -fx-font-weight: bold;");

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

    @FXML
    private void toggleFullscreen(MouseEvent event) {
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

    private void handleButtonPress(MouseEvent event) {
        ImageView source = (ImageView) event.getSource();
        source.setScaleX(0.95);
        source.setScaleY(0.95);
    }

    private void handleButtonRelease(MouseEvent event) {
        ImageView source = (ImageView) event.getSource();
        source.setScaleX(1.0);
        source.setScaleY(1.0);
    }

    private void clearForm() {
        fullNameField.clear();
        emailField.clear();
        passwordField1.clear();
        phoneField.clear();
        errorLabel.setVisible(false);
    }

    // Server setup dialog
    private boolean showServerSetupDialog() {
        Stage dialog = new Stage();
        dialog.initOwner(fullScreen.getScene().getWindow());
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Configure Server");
        dialog.setResizable(false);

        VBox vbox = new VBox(15);
        vbox.setPadding(new Insets(20));
        vbox.setStyle("-fx-font-size: 14px;");

        TextField hostField = new TextField(ServerConfig.getServerHost());
        hostField.setPromptText("e.g., 192.168.1.100 or localhost");
        hostField.setPrefWidth(250);

        TextField portField = new TextField(ServerConfig.getServerPort());
        portField.setPromptText("Default: 8080");

        Button testBtn = new Button("Test Connection");
        testBtn.setOnAction(e -> {
            String host = hostField.getText().trim();
            String port = portField.getText().trim();
            if (port.isEmpty()) port = "8080";

            testBtn.setDisable(true);

            String finalPort = port;
            new Thread(() -> {
                try {
                    URL url = new URL("http://" + host + ":" + finalPort + "/api/employee/health");
                    HttpURLConnection con = (HttpURLConnection) url.openConnection();
                    con.setConnectTimeout(3000);
                    con.setReadTimeout(3000);
                    int code = con.getResponseCode();

                    Platform.runLater(() -> {
                        if (code == 200) {
                            new Alert(Alert.AlertType.INFORMATION, "✅ Connected successfully!").show();
                            connectionTestPassed = true;
                        } else {
                            new Alert(Alert.AlertType.WARNING, "⚠️ Server responded with: " + code).show();
                            connectionTestPassed = false;
                        }
                        testBtn.setDisable(false);
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        new Alert(Alert.AlertType.ERROR, "❌ Failed to connect: " + ex.getMessage()).show();
                        connectionTestPassed = false;
                        testBtn.setDisable(false);
                    });
                }
            }).start();
        });

        Button saveBtn = new Button("Save & Restart");
        saveBtn.setStyle("-fx-font-weight: bold;");
        saveBtn.setOnAction(e -> {
            String host = hostField.getText().trim();
            String port = portField.getText().trim();
            port = port.isEmpty() ? "8080" : port;

            if (host.isEmpty()) {
                new Alert(Alert.AlertType.ERROR, "❌ Server address is required!").show();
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
                new Label("Server Host:"),
                hostField,
                new Label("Port:"),
                portField,
                buttons
        );

        Scene scene = new Scene(vbox, 400, 250);
        dialog.setScene(scene);
        dialog.showAndWait();
        return connectionTestPassed;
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