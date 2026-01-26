package org.boda.admin.MainBage.MainBageOperations;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.boda.admin.HelloApplication;
import org.boda.admin.RemoteApiClient.API.RemoteTellerAPI;
import org.boda.admin.RemoteApiClient.API.TellerAPIImpl;

import java.io.IOException;

public class ManageTeller {

    @FXML private ImageView fullScreen;
    @FXML private Button add;
    @FXML private Button delete;
    @FXML private VBox mainVbox;

    private boolean isFullscreen = false;
    private RemoteTellerAPI tellerAPI = new TellerAPIImpl();

    @FXML
    public void initialize() {
        // Set up button actions
        add.setOnAction(event -> showAddTellerForm());
        delete.setOnAction(event -> showDeactivateTellerForm());

        // Show default content
        showDefaultContent();
    }

    @FXML
    public void navToHome() throws IOException {
        HelloApplication.setRoot("MainBage/Dashboard");
    }



    @FXML
    private void toggleFullscreen(MouseEvent event) {
        Stage stage = (Stage) fullScreen.getScene().getWindow();
        isFullscreen = !isFullscreen;
        stage.setFullScreen(isFullscreen);
    }

    private void showDefaultContent() {
        clearMainVBox();

        Label welcomeLabel = new Label("Manage Teller Operations");
        welcomeLabel.getStyleClass().add("label-heading-2");

        Label instructionLabel = new Label("Select an operation from the left menu to get started");
        instructionLabel.getStyleClass().add("label-body");

        mainVbox.getChildren().addAll(welcomeLabel, instructionLabel);
    }

    private void showAddTellerForm() {
        clearMainVBox();

        Label title = new Label("Add New Teller");
        title.getStyleClass().add("label-heading-2");

        TextField nameField = new TextField();
        nameField.setPromptText("Full Name");
        nameField.getStyleClass().add("text-field");

        TextField emailField = new TextField();
        emailField.setPromptText("Email Address");
        emailField.getStyleClass().add("text-field");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");
        passwordField.getStyleClass().add("text-field");

        ComboBox<String> serviceTypeCombo = new ComboBox<>();
        serviceTypeCombo.getItems().addAll("Banking", "Customer Service", "Loan Services", "Account Management");
        serviceTypeCombo.setPromptText("Select Service Type");
        serviceTypeCombo.getStyleClass().add("combo-box");

        ComboBox<String> roleCombo = new ComboBox<>();
        roleCombo.getItems().addAll("TELLER", "SENIOR_TELLER");
        roleCombo.setPromptText("Select Role");
        roleCombo.getStyleClass().add("combo-box");
        roleCombo.setValue("TELLER");

        Button submitBtn = new Button("Add Teller");
        submitBtn.getStyleClass().add("button-primary");
        submitBtn.setOnAction(e -> {
            submitBtn.setText("Adding...");
            submitBtn.setDisable(true);

            handleAddTeller(
                    nameField.getText(),
                    emailField.getText(),
                    passwordField.getText(),
                    serviceTypeCombo.getValue(),
                    roleCombo.getValue(),
                    submitBtn
            );
        });

        VBox formBox = new VBox(15);
        formBox.getChildren().addAll(
                title,
                createFormField("Full Name:", nameField),
                createFormField("Email:", emailField),
                createFormField("Password:", passwordField),
                createFormField("Service Type:", serviceTypeCombo),
                createFormField("Role:", roleCombo),
                submitBtn
        );
        mainVbox.getChildren().add(formBox);
    }

    private void showDeactivateTellerForm() {
        clearMainVBox();

        Label title = new Label("Deactivate Teller");
        title.getStyleClass().add("label-heading-2");

        Label instruction = new Label("Select a teller to deactivate:");
        instruction.getStyleClass().add("label-body");

        ListView<String> tellersList = new ListView<>();
        tellersList.getStyleClass().add("list-view");
        tellersList.setPrefHeight(200);

        loadActiveTellers(tellersList);

        Button deactivateBtn = new Button("Deactivate Selected Teller");
        deactivateBtn.getStyleClass().add("button-primary");
        deactivateBtn.setOnAction(e -> {
            String selected = tellersList.getSelectionModel().getSelectedItem();
            if (selected != null) {
                deactivateBtn.setText("Deactivating...");
                deactivateBtn.setDisable(true);
                handleDeleteTeller(selected, deactivateBtn);
            }
        });

        Button refreshBtn = new Button("Refresh List");
        refreshBtn.getStyleClass().add("button-secondary");
        refreshBtn.setOnAction(e -> loadActiveTellers(tellersList));

        VBox contentBox = new VBox(15);
        contentBox.getChildren().addAll(title, instruction, tellersList, deactivateBtn, refreshBtn);
        mainVbox.getChildren().add(contentBox);
    }

    private void handleAddTeller(String name, String email, String password, String serviceType, String role, Button submitBtn) {
        // Validation
        if (name.isEmpty() || email.isEmpty() || password.isEmpty() || serviceType == null || role == null) {
            showAlert("Error", "Please fill in all fields", Alert.AlertType.ERROR);
            resetButton(submitBtn, "Add Teller");
            return;
        }

        if (!isValidEmail(email)) {
            showAlert("Error", "Please enter a valid email address", Alert.AlertType.ERROR);
            resetButton(submitBtn, "Add Teller");
            return;
        }

        if (password.length() < 6) {
            showAlert("Error", "Password must be at least 6 characters long", Alert.AlertType.ERROR);
            resetButton(submitBtn, "Add Teller");
            return;
        }

        // Run API call in background thread
        new Thread(() -> {
            try {
                boolean success = tellerAPI.addTeller(name, email, password, serviceType, role);

                javafx.application.Platform.runLater(() -> {
                    if (success) {
                        showAlert("Success", "Teller " + name + " has been added successfully!", Alert.AlertType.INFORMATION);
                        showDefaultContent();
                    } else {
                        showAlert("Error", "Failed to add teller. Email might already exist.", Alert.AlertType.ERROR);
                        resetButton(submitBtn, "Add Teller");
                    }
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    showAlert("Error", "Network error: " + e.getMessage(), Alert.AlertType.ERROR);
                    resetButton(submitBtn, "Add Teller");
                });
            }
        }).start();
    }

    private void loadActiveTellers(ListView<String> tellersList) {
        new Thread(() -> {
            try {
                String[] tellers = tellerAPI.getActiveTellers();

                javafx.application.Platform.runLater(() -> {
                    tellersList.getItems().clear();
                    tellersList.getItems().addAll(tellers);
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    showAlert("Error", "Failed to load tellers: " + e.getMessage(), Alert.AlertType.ERROR);
                });
            }
        }).start();
    }

    private void handleDeleteTeller(String selectedTeller, Button deleteBtn) { // Renamed from handleDeactivateTeller
        String email = extractEmail(selectedTeller);

        new Thread(() -> {
            try {
                boolean success = tellerAPI.deleteTeller(email); // Changed API call

                javafx.application.Platform.runLater(() -> {
                    if (success) {
                        showAlert("Success", "Teller has been deleted successfully!", Alert.AlertType.INFORMATION); // Changed success message
                        showDefaultContent();
                    } else {
                        showAlert("Error", "Failed to delete teller", Alert.AlertType.ERROR); // Changed error message
                        resetButton(deleteBtn, "Delete Selected Teller");
                    }
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    showAlert("Error", "Network error: " + e.getMessage(), Alert.AlertType.ERROR);
                    resetButton(deleteBtn, "Delete Selected Teller");
                });
            }
        }).start();
    }

    private HBox createFormField(String label, Control field) {
        Label fieldLabel = new Label(label);
        fieldLabel.getStyleClass().add("form-label");
        fieldLabel.setPrefWidth(120);

        HBox fieldBox = new HBox(10, fieldLabel, field);
        fieldBox.setPrefHeight(40);
        return fieldBox;
    }

    private String extractEmail(String selectedTeller) {
        if (selectedTeller.contains("-")) {
            String[] parts = selectedTeller.split("-");
            if (parts.length >= 3) {
                return parts[2].trim();
            }
        }
        return selectedTeller;
    }

    private boolean isValidEmail(String email) {
        return email.matches("^[A-Za-z0-9+_.-]+@(.+)$");
    }

    private void resetButton(Button button, String originalText) {
        button.setText(originalText);
        button.setDisable(false);
    }

    private void clearMainVBox() {
        mainVbox.getChildren().clear();
    }

    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}