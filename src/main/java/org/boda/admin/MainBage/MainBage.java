package org.boda.admin.MainBage;

import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.boda.admin.Data.Model.Customer;
import org.boda.admin.HelloApplication;
import org.boda.admin.MainBage.SearchBarUtils.CustomerService;
import org.boda.admin.MainBage.SearchBarUtils.CustomerContext;
import org.boda.admin.MainBage.SearchBarUtils.CustomerListCell;

import java.io.IOException;
import java.util.List;

public class MainBage {

    // UI Elements from FXML
    @FXML private ImageView fullScreen;
    @FXML private TextField searchField;
    @FXML private BorderPane searchResultsContainer;
    @FXML private ListView<Customer> searchResultsList;
    @FXML private Button clearSearchBtn;
    @FXML private Button mainOPButton1;
    @FXML private Button mainOPButton;
    @FXML private Button AddNewZoneButon;
    @FXML private Button UpdateUserDataButton;
    @FXML private Button SettingsButton;

    // Services
    private final CustomerService customerService = new CustomerService();

    // State
    private boolean isFullscreen = false;
    private final DropShadow buttonShadow = new DropShadow();

    @FXML
    public void initialize() {
        setupUI();
        setupSearchBar();
        setupButtons();
    }

    private void setupUI() {
        setupFullscreenButton();
    }

    // =========================
    // Fullscreen Controls
    // =========================

    private void setupFullscreenButton() {
        fullScreen.setOnMousePressed(this::handleButtonPress);
        fullScreen.setOnMouseReleased(this::handleButtonRelease);
        fullScreen.setOnMouseEntered(e -> fullScreen.setEffect(buttonShadow));
        fullScreen.setOnMouseExited(e -> fullScreen.setEffect(null));
    }

    @FXML
    private void toggleFullscreen(MouseEvent event) {
        Stage stage = (Stage) fullScreen.getScene().getWindow();
        isFullscreen = !isFullscreen;
        stage.setFullScreen(isFullscreen);
        stage.setFullScreenExitHint("Press button again to exit full screen");
        stage.setFullScreenExitKeyCombination(javafx.scene.input.KeyCombination.NO_MATCH);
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

    // =========================
    // Search Bar Logic
    // =========================

    private void setupSearchBar() {
        if (searchField == null || searchResultsList == null) {
            System.err.println("❌ UI elements not loaded! Check FXML fx:id");
            return;
        }

        // 1. Initialize ListView
        searchResultsList.setItems(FXCollections.observableArrayList());
        searchResultsList.setCellFactory(lv -> new CustomerListCell());
        searchResultsList.setFocusTraversable(true);
        searchResultsList.setPrefHeight(180);
        searchResultsList.setMaxHeight(180);

        // 2. Initially hide results container
        searchResultsContainer.setVisible(false);
        searchResultsContainer.setManaged(false);

        // 3. Mouse Click: Select and open on double-click
        searchResultsList.setOnMouseClicked(event -> {
            Customer selected = searchResultsList.getSelectionModel().getSelectedItem();
            if (selected == null) return;

            String name = selected.getName();
            if ("🔍 Searching...".equals(name) ||
                    "❌ No customers found".equals(name) ||
                    "⚠️ Search failed".equals(name)) return;

            if (event.getClickCount() == 2) {
                onCustomerSelected(selected);
                clearSearchResults();
                searchField.setText("✅ " + selected.getName());
            }
        });

        // 4. Real-time Search with debouncing
        searchField.textProperty().addListener((obs, oldText, newText) -> {
            System.out.println("[🔍] Searching: '" + newText + "'");

            // Clear previous results
            searchResultsList.getItems().clear();

            // If empty → hide and stop
            if (newText == null || newText.trim().isEmpty() || newText.trim().length() < 2) {
                clearSearchResults();
                clearSearchBtn.setVisible(false);
                return;
            }

            // Show clear button
            clearSearchBtn.setVisible(true);

            // Show "Searching..." placeholder
            searchResultsList.getItems().add(createPlaceholderCustomer("🔍 Searching...", "Please wait..."));

            // Show the container
            searchResultsContainer.setVisible(true);
            searchResultsContainer.setManaged(true);

            // Debounced server search
            new Thread(() -> {
                try {
                    // Debounce delay
                    Thread.sleep(300);

                    List<Customer> results = customerService.searchCustomers(newText.trim());

                    // Update UI with results
                    Platform.runLater(() -> {
                        searchResultsList.getItems().clear();
                        if (results.isEmpty()) {
                            searchResultsList.getItems().add(createPlaceholderCustomer("❌ No customers found", "Try different search terms"));
                        } else {
                            searchResultsList.getItems().setAll(results);
                            System.out.println("✅ Displaying " + results.size() + " customers");
                        }
                    });
                } catch (Exception e) {
                    Platform.runLater(() -> {
                        searchResultsList.getItems().clear();
                        searchResultsList.getItems().add(createPlaceholderCustomer("⚠️ Search failed", "Check connection and try again"));
                        System.err.println("❌ Search error: " + e.getMessage());
                    });
                }
            }).start();
        });

        // 5. Clear button
        clearSearchBtn.setOnAction(event -> {
            clearSearch();
        });
    }

    private Customer createPlaceholderCustomer(String name, String phone) {
        Customer customer = new Customer();
        customer.setName(name);
        customer.setPhone(phone);
        return customer;
    }

    private void onCustomerSelected(Customer customer) {
        try {
            // Set customer in context
            CustomerContext.setSelectedCustomer(customer);
            System.out.println("✅ Selected customer: " + customer.getName());

            // Open customer dashboard or perform action
            openCustomerDashboard(customer);
        } catch (Exception e) {
            System.err.println("❌ Failed to select customer: " + e.getMessage());
            showAlert("Error", "Failed to open customer details", Alert.AlertType.ERROR);
        }
    }

    private void openCustomerDashboard(Customer customer) {
        // Navigate to customer details screen
        try {
            // Uncomment and adjust path when you create the customer dashboard
            // HelloApplication.setRoot("customer-dashboard");

            // For now, show success message
            showAlert("Customer Selected",
                    "Selected: " + customer.getName() + "\n" +
                            "Phone: " + customer.getPhone() + "\n" +
                            "Email: " + customer.getEmail(),
                    Alert.AlertType.INFORMATION);

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Navigation Error", "Failed to open customer dashboard", Alert.AlertType.ERROR);
        }
    }

    private void showSearchResults() {
        searchResultsContainer.setVisible(true);
        searchResultsContainer.setManaged(true);
    }

    @FXML
    private void clearSearch() {
        searchField.clear();
        clearSearchBtn.setVisible(false);
        clearSearchResults();
        searchField.requestFocus();
    }

    private void clearSearchResults() {
        searchResultsList.getItems().clear();
        searchResultsContainer.setVisible(false);
        searchResultsContainer.setManaged(false);
    }

    // =========================
    // Button Actions
    // =========================

    private void setupButtons() {
        // Manage Teller button
        mainOPButton1.setOnAction(event -> {
            try {
                navToManageTeller();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }

        });

        // Add New Counter button
        mainOPButton.setOnAction(event -> {
            showAlert("Add Counter", "Add New Counter functionality coming soon...", Alert.AlertType.INFORMATION);
        });

        // View Queue Status button (already has navigation)
        AddNewZoneButon.setOnAction(event -> {

                showAlert("Navigation Error", "Failed to open queue status", Alert.AlertType.ERROR);

        });

        // Update User Data button
        UpdateUserDataButton.setOnAction(event -> {
            showAlert("Update User", "Update User Data functionality coming soon...", Alert.AlertType.INFORMATION);
        });

        // Settings button
        SettingsButton.setOnAction(event -> {
            showAlert("Settings", "Settings functionality coming soon...", Alert.AlertType.INFORMATION);
        });
    }

    // =========================
    // Navigation Methods
    // =========================

    @FXML
    public void navToManageTeller() throws IOException {
        HelloApplication.setRoot("MainBage/MainBageOperations/manageTeller");
    }




    // =========================
    // Utility Methods
    // =========================

    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // Add these methods if you need to handle window events
    @FXML
    private void handleClose() {
        Stage stage = (Stage) searchField.getScene().getWindow();
        stage.close();
    }

    @FXML
    private void handleMinimize() {
        Stage stage = (Stage) searchField.getScene().getWindow();
        stage.setIconified(true);
    }
}