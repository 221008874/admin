package org.boda.admin.MainBage.MainBageOperations;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import org.boda.admin.Data.Model.AdminFeedback;
import org.boda.admin.HelloApplication;
import org.boda.admin.MainBage.SearchBarUtils.CustomerService;
import org.boda.admin.utils.PdfExportUtil;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.logging.Logger;

public class ViewFeedBack {
    private static final Logger logger = Logger.getLogger(ViewFeedBack.class.getName());
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final DateTimeFormatter folderDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final CustomerService customerService = new CustomerService();

    // UI Components
    @FXML private TableView<AdminFeedback> feedbackTable;
    @FXML private TableColumn<AdminFeedback, String> emailColumn;
    @FXML private TableColumn<AdminFeedback, String> serviceColumn;
    @FXML private TableColumn<AdminFeedback, String> ratingColumn;
    @FXML private TableColumn<AdminFeedback, String> feedbackColumn;
    @FXML private TableColumn<AdminFeedback, String> dateColumn;
    @FXML private Button refreshButton, exportCsvButton, exportPdfButton;
    @FXML private Button fullScreenBtn, returnButton;
    @FXML private ImageView fullScreenIcon;

    // Statistics labels
    @FXML private Label totalCountLabel, avgRatingLabel, lowRatingCountLabel, highRatingCountLabel;
    @FXML private Label statusLabel, lastUpdatedLabel, generationTimeLabel, tableCountLabel;
    @FXML private Label qualityScoreLabel;

    // New components for enhanced design
    @FXML private ComboBox<String> serviceFilterCombo, ratingFilterCombo;
    @FXML private TextField searchField;
    @FXML private VBox topServicesBox, recentFeedbackBox, exportHistoryBox;
    @FXML private Region qualityProgressBar;

    private boolean isFullscreen = false;
    private List<AdminFeedback> allFeedback = new ArrayList<>();

    @FXML
    public void initialize() {
        // Initialize time labels
        lastUpdatedLabel.setText("Not loaded yet");
        generationTimeLabel.setText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

        // Setup table columns
        setupTableColumns();

        // Setup table styling
        setupTableStyle();

        // Setup filter combo boxes
        setupFilterControls();

        // Load initial data
        loadFeedbackData();
    }

    private void setupTableColumns() {
        // Email column with truncation and tooltip
        emailColumn.setCellValueFactory(cellData -> {
            String email = cellData.getValue().getEmail();
            return new SimpleStringProperty(email != null ? email : "N/A");
        });

        // Service column
        serviceColumn.setCellValueFactory(cellData -> {
            String service = cellData.getValue().getServiceType();
            return new SimpleStringProperty(service != null ? service : "N/A");
        });

        // Rating column with stars
        ratingColumn.setCellValueFactory(cellData -> {
            Integer rating = cellData.getValue().getRating();
            if (rating == null) return new SimpleStringProperty("N/A");

            StringBuilder stars = new StringBuilder();
            for (int i = 0; i < rating; i++) stars.append("★");
            for (int i = rating; i < 5; i++) stars.append("☆");
            return new SimpleStringProperty(stars.toString());
        });

        // Feedback column with truncation
        feedbackColumn.setCellValueFactory(cellData -> {
            String feedback = cellData.getValue().getFeedback();
            if (feedback != null && feedback.length() > 100) {
                feedback = feedback.substring(0, 97) + "...";
            }
            return new SimpleStringProperty(feedback != null ? feedback : "");
        });

        // Date column
        dateColumn.setCellValueFactory(cellData -> {
            LocalDateTime date = cellData.getValue().getSubmittedAt();
            return new SimpleStringProperty(
                    date != null ? date.format(DateTimeFormatter.ofPattern("MM/dd HH:mm")) : "N/A"
            );
        });

        // Add cell tooltips
        emailColumn.setCellFactory(column -> new TableCell<AdminFeedback, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setTooltip(null);
                } else {
                    setText(item);
                    setTooltip(new Tooltip(item));
                }
            }
        });
    }

    private void setupTableStyle() {
        feedbackTable.setRowFactory(tv -> new TableRow<AdminFeedback>() {
            @Override
            protected void updateItem(AdminFeedback feedback, boolean empty) {
                super.updateItem(feedback, empty);
                if (feedback == null || empty) {
                    setStyle("");
                } else {
                    Integer rating = feedback.getRating();
                    if (rating != null) {
                        if (rating <= 2) {
                            setStyle("-fx-background-color: #ffe6e6; -fx-border-color: #ffcccc;");
                        } else if (rating == 3) {
                            setStyle("-fx-background-color: #fff9e6; -fx-border-color: #fff2cc;");
                        } else if (rating >= 4) {
                            setStyle("-fx-background-color: #e6ffe6; -fx-border-color: #ccffcc;");
                        } else {
                            setStyle("");
                        }
                    }
                }
            }
        });
    }

    private void setupFilterControls() {
        // Initialize rating filter options
        ratingFilterCombo.getItems().addAll(
                "All Ratings",
                "5 Stars",
                "4+ Stars",
                "3 Stars",
                "2 Stars",
                "1 Star",
                "Low (≤2)",
                "High (≥4)"
        );
        ratingFilterCombo.setValue("All Ratings");

        // Add listeners
        ratingFilterCombo.setOnAction(e -> applyFilters());
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
    }

    private void loadFeedbackData() {
        statusLabel.setText("Loading feedback data...");
        feedbackTable.setPlaceholder(new Label("Loading feedback..."));
        setLoadingState(true);

        new Thread(() -> {
            try {
                List<AdminFeedback> feedbackList = customerService.getAllFeedbackForAdmin();
                allFeedback = feedbackList;

                javafx.application.Platform.runLater(() -> {
                    if (feedbackList.isEmpty()) {
                        feedbackTable.setPlaceholder(new Label("No feedback data available"));
                        statusLabel.setText("No data available");
                        tableCountLabel.setText("Showing 0 entries");
                    } else {
                        updateServiceFilterOptions(feedbackList);
                        applyFilters(); // This will update the table with filtered data
                        updateStatistics(feedbackList);
                        updateAdditionalStats(feedbackList);
                        statusLabel.setText("Loaded " + feedbackList.size() + " feedback entries");

                        // Enable export buttons
                        exportCsvButton.setDisable(false);
                        exportPdfButton.setDisable(false);
                    }

                    // Update timestamp
                    lastUpdatedLabel.setText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
                    setLoadingState(false);
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    feedbackTable.setPlaceholder(new Label("Error loading feedback data"));
                    statusLabel.setText("Error: " + e.getMessage());
                    tableCountLabel.setText("Error loading data");
                    showErrorAlert("Failed to load feedback", e.getMessage());
                    setLoadingState(false);
                    e.printStackTrace();
                });
            }
        }).start();
    }

    private void updateServiceFilterOptions(List<AdminFeedback> feedbackList) {
        Set<String> services = new TreeSet<>();
        for (AdminFeedback feedback : feedbackList) {
            if (feedback.getServiceType() != null && !feedback.getServiceType().isEmpty()) {
                services.add(feedback.getServiceType());
            }
        }

        serviceFilterCombo.getItems().clear();
        serviceFilterCombo.getItems().add("All Services");
        serviceFilterCombo.getItems().addAll(services);
        serviceFilterCombo.setValue("All Services");

        // Add listener after setting value
        serviceFilterCombo.setOnAction(e -> applyFilters());
    }

    private void applyFilters() {
        if (allFeedback.isEmpty()) return;

        List<AdminFeedback> filtered = new ArrayList<>(allFeedback);

        // Apply service filter
        String selectedService = serviceFilterCombo.getValue();
        if (selectedService != null && !selectedService.equals("All Services")) {
            filtered.removeIf(feedback ->
                    feedback.getServiceType() == null ||
                            !feedback.getServiceType().equals(selectedService)
            );
        }

        // Apply rating filter
        String selectedRating = ratingFilterCombo.getValue();
        if (selectedRating != null && !selectedRating.equals("All Ratings")) {
            switch (selectedRating) {
                case "5 Stars":
                    filtered.removeIf(feedback -> feedback.getRating() == null || feedback.getRating() != 5);
                    break;
                case "4+ Stars":
                    filtered.removeIf(feedback -> feedback.getRating() == null || feedback.getRating() < 4);
                    break;
                case "3 Stars":
                    filtered.removeIf(feedback -> feedback.getRating() == null || feedback.getRating() != 3);
                    break;
                case "2 Stars":
                    filtered.removeIf(feedback -> feedback.getRating() == null || feedback.getRating() != 2);
                    break;
                case "1 Star":
                    filtered.removeIf(feedback -> feedback.getRating() == null || feedback.getRating() != 1);
                    break;
                case "Low (≤2)":
                    filtered.removeIf(feedback -> feedback.getRating() == null || feedback.getRating() > 2);
                    break;
                case "High (≥4)":
                    filtered.removeIf(feedback -> feedback.getRating() == null || feedback.getRating() < 4);
                    break;
            }
        }

        // Apply search filter
        String searchText = searchField.getText().toLowerCase();
        if (searchText != null && !searchText.isEmpty()) {
            filtered.removeIf(feedback ->
                    (feedback.getEmail() == null || !feedback.getEmail().toLowerCase().contains(searchText)) &&
                            (feedback.getFeedback() == null || !feedback.getFeedback().toLowerCase().contains(searchText)) &&
                            (feedback.getServiceType() == null || !feedback.getServiceType().toLowerCase().contains(searchText))
            );
        }

        // Update table
        feedbackTable.setItems(FXCollections.observableArrayList(filtered));
        tableCountLabel.setText("Showing " + filtered.size() + " of " + allFeedback.size() + " entries");
        updateStatistics(filtered);
    }

    private void updateStatistics(List<AdminFeedback> feedbackList) {
        int total = feedbackList.size();
        totalCountLabel.setText(String.valueOf(total));

        if (total > 0) {
            int sum = 0;
            int ratingCount = 0;
            int lowCount = 0;
            int highCount = 0;

            for (AdminFeedback feedback : feedbackList) {
                Integer rating = feedback.getRating();
                if (rating != null) {
                    sum += rating;
                    ratingCount++;
                    if (rating <= 2) lowCount++;
                    if (rating >= 4) highCount++;
                }
            }

            double avgRating = ratingCount > 0 ? (double) sum / ratingCount : 0.0;
            avgRatingLabel.setText(String.format("%.1f", avgRating));
            lowRatingCountLabel.setText(String.valueOf(lowCount));
            highRatingCountLabel.setText(String.valueOf(highCount));
        } else {
            avgRatingLabel.setText("0.0");
            lowRatingCountLabel.setText("0");
            highRatingCountLabel.setText("0");
        }
    }

    private void updateAdditionalStats(List<AdminFeedback> feedbackList) {
        // Update top services
        updateTopServices(feedbackList);

        // Update recent feedback
        updateRecentFeedback(feedbackList);

        // Update quality score
        updateQualityScore(feedbackList);
    }

    private void updateTopServices(List<AdminFeedback> feedbackList) {
        Map<String, Integer> serviceCounts = new HashMap<>();
        for (AdminFeedback feedback : feedbackList) {
            String service = feedback.getServiceType();
            if (service != null && !service.isEmpty()) {
                serviceCounts.put(service, serviceCounts.getOrDefault(service, 0) + 1);
            }
        }

        // Sort by count descending
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(serviceCounts.entrySet());
        sorted.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        topServicesBox.getChildren().clear();
        int limit = Math.min(5, sorted.size());
        for (int i = 0; i < limit; i++) {
            Map.Entry<String, Integer> entry = sorted.get(i);
            HBox serviceRow = createServiceRow(entry.getKey(), entry.getValue(), feedbackList.size());
            topServicesBox.getChildren().add(serviceRow);
        }
    }

    private HBox createServiceRow(String service, int count, int total) {
        HBox row = new HBox(10);
        row.setStyle("-fx-padding: 3 0;");

        Label serviceLabel = new Label(service);
        serviceLabel.setStyle("-fx-text-fill: #2c3e50; -fx-font-size: 12px;");
        serviceLabel.setPrefWidth(80);

        double percentage = total > 0 ? (count * 100.0 / total) : 0;

        Label countLabel = new Label(String.format("%d (%.0f%%)", count, percentage));
        countLabel.setStyle("-fx-text-fill: #7f8c8d; -fx-font-size: 11px; -fx-font-weight: bold;");

        row.getChildren().addAll(serviceLabel, countLabel);
        return row;
    }

    private void updateRecentFeedback(List<AdminFeedback> feedbackList) {
        // Sort by date descending
        List<AdminFeedback> sorted = new ArrayList<>(feedbackList);
        sorted.sort((a, b) -> {
            LocalDateTime dateA = a.getSubmittedAt();
            LocalDateTime dateB = b.getSubmittedAt();
            if (dateA == null && dateB == null) return 0;
            if (dateA == null) return 1;
            if (dateB == null) return -1;
            return dateB.compareTo(dateA);
        });

        recentFeedbackBox.getChildren().clear();
        int limit = Math.min(3, sorted.size());
        for (int i = 0; i < limit; i++) {
            AdminFeedback feedback = sorted.get(i);
            VBox feedbackCard = createRecentFeedbackCard(feedback);
            recentFeedbackBox.getChildren().add(feedbackCard);
        }
    }

    private VBox createRecentFeedbackCard(AdminFeedback feedback) {
        VBox card = new VBox(5);
        card.setStyle("-fx-background-color: #f8f9fa; -fx-background-radius: 5; -fx-padding: 8;");

        HBox header = new HBox(5);
        Label emailLabel = new Label(truncate(feedback.getEmail(), 20));
        emailLabel.setStyle("-fx-text-fill: #3498db; -fx-font-size: 11px; -fx-font-weight: bold;");

        String ratingText = feedback.getRating() != null ? "★".repeat(feedback.getRating()) : "N/A";
        Label ratingLabel = new Label(ratingText);
        ratingLabel.setStyle("-fx-text-fill: #f39c12; -fx-font-size: 11px;");

        header.getChildren().addAll(emailLabel, ratingLabel);

        Label feedbackLabel = new Label(truncate(feedback.getFeedback(), 30));
        feedbackLabel.setStyle("-fx-text-fill: #2c3e50; -fx-font-size: 10px;");
        feedbackLabel.setWrapText(true);

        card.getChildren().addAll(header, feedbackLabel);
        return card;
    }

    private void updateQualityScore(List<AdminFeedback> feedbackList) {
        if (feedbackList.isEmpty()) {
            qualityScoreLabel.setText("0/5");
            qualityProgressBar.setStyle("-fx-background-color: linear-gradient(to right, #27ae60 0%, #e0e0e0 0%);");
            return;
        }

        int totalRating = 0;
        int ratingCount = 0;
        for (AdminFeedback feedback : feedbackList) {
            if (feedback.getRating() != null) {
                totalRating += feedback.getRating();
                ratingCount++;
            }
        }

        if (ratingCount > 0) {
            double avgRating = (double) totalRating / ratingCount;
            qualityScoreLabel.setText(String.format("%.1f/5", avgRating));

            // Calculate percentage for progress bar
            double percentage = (avgRating / 5.0) * 100;
            qualityProgressBar.setStyle(String.format(
                    "-fx-background-color: linear-gradient(to right, #27ae60 %.0f%%, #e0e0e0 %.0f%%);",
                    percentage, percentage
            ));
        }
    }

    private String truncate(String text, int length) {
        if (text == null) return "";
        if (text.length() <= length) return text;
        return text.substring(0, length - 3) + "...";
    }

    private void setLoadingState(boolean isLoading) {
        refreshButton.setDisable(isLoading);
        if (isLoading) {
            refreshButton.setText("Loading...");
            refreshButton.setStyle("-fx-background-color: #95a5a6;");
        } else {
            refreshButton.setText("Refresh Data");
            refreshButton.setStyle("");
        }
    }

    @FXML
    private void handleRefresh() {
        loadFeedbackData();
    }

    @FXML
    private void handleExportCSV() {
        List<AdminFeedback> itemsToExport = feedbackTable.getItems();
        if (itemsToExport.isEmpty()) {
            showErrorAlert("No Data", "No feedback data to export.");
            return;
        }

        DirectoryChooser directoryChooser = new DirectoryChooser();
        directoryChooser.setTitle("Select Export Location");
        directoryChooser.setInitialDirectory(new File(System.getProperty("user.home")));

        File selectedDirectory = directoryChooser.showDialog(feedbackTable.getScene().getWindow());
        if (selectedDirectory != null) {
            try {
                String exportPath = exportToCSV(selectedDirectory.getAbsolutePath());
                updateExportHistory("CSV", exportPath);
                showNotification("Export Successful",
                        "CSV file saved to:\n" + exportPath,
                        Alert.AlertType.INFORMATION);
            } catch (IOException e) {
                showErrorAlert("Export Failed", "Failed to export CSV: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void handleExportPDF() {
        List<AdminFeedback> itemsToExport = feedbackTable.getItems();
        if (itemsToExport.isEmpty()) {
            showErrorAlert("No Data", "No feedback data to export.");
            return;
        }

        DirectoryChooser directoryChooser = new DirectoryChooser();
        directoryChooser.setTitle("Select Export Location");
        directoryChooser.setInitialDirectory(new File(System.getProperty("user.home")));

        File selectedDirectory = directoryChooser.showDialog(feedbackTable.getScene().getWindow());
        if (selectedDirectory != null) {
            try {
                String exportPath = exportToPDFEnhanced(selectedDirectory.getAbsolutePath());
                updateExportHistory("PDF", exportPath);
                showNotification("Export Successful",
                        "PDF report saved to:\n" + exportPath,
                        Alert.AlertType.INFORMATION);
            } catch (IOException e) {
                showErrorAlert("Export Failed", "Failed to export PDF: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    private void updateExportHistory(String type, String filePath) {
        // Simple export history display
        Label historyLabel = new Label(String.format("%s: %s",
                type,
                new File(filePath).getName()
        ));
        historyLabel.setStyle("-fx-text-fill: #7f8c8d; -fx-font-size: 11px;");

        exportHistoryBox.getChildren().add(0, historyLabel);

        // Keep only last 5 entries
        if (exportHistoryBox.getChildren().size() > 5) {
            exportHistoryBox.getChildren().remove(5);
        }
    }

    @FXML
    private void toggleFullscreen() {
        Stage stage = (Stage) feedbackTable.getScene().getWindow();
        isFullscreen = !isFullscreen;
        stage.setFullScreen(isFullscreen);

        // Update icon (you'll need to add the icon images to your assets folder)
        try {
            if (isFullscreen) {
                fullScreenIcon.setImage(new Image(getClass().getResourceAsStream("/org/boda/admin/assets/fullscreen-exit.png")));
            } else {
                fullScreenIcon.setImage(new Image(getClass().getResourceAsStream("/org/boda/admin/assets/fullscreen-icon.png")));
            }
        } catch (Exception e) {
            // If icons aren't available, just toggle the text
            if (isFullscreen) {
                fullScreenBtn.setText("Exit FS");
            } else {
                fullScreenBtn.setText("Fullscreen");
            }
        }
    }

    @FXML
    public void navToHome() throws IOException {
        HelloApplication.setRoot("MainBage/Dashboard");
    }

    // Additional quick action methods
    @FXML
    private void exportSelected() {
        // Export currently selected rows
        showNotification("Export Selected",
                "Export selected rows functionality will be implemented soon.",
                Alert.AlertType.INFORMATION);
    }

    @FXML
    private void viewCharts() {
        // Show feedback charts
        showNotification("View Charts",
                "Feedback charts view will be implemented soon.",
                Alert.AlertType.INFORMATION);
    }

    @FXML
    private void clearFilters() {
        serviceFilterCombo.setValue("All Services");
        ratingFilterCombo.setValue("All Ratings");
        searchField.clear();
        applyFilters();
    }

    private String exportToCSV(String baseDirectory) throws IOException {
        LocalDate today = LocalDate.now();
        String folderName = "feedBack_" + today.format(folderDateFormatter);
        String folderPath = baseDirectory + File.separator + folderName;

        // Create folder if it doesn't exist
        Path folder = Paths.get(folderPath);
        if (!Files.exists(folder)) {
            Files.createDirectories(folder);
        }

        // Create filename with timestamp
        DateTimeFormatter timestampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
        String timestamp = LocalDateTime.now().format(timestampFormatter);
        String fileName = "feedback_report_" + timestamp + ".csv";
        String filePath = folderPath + File.separator + fileName;

        List<AdminFeedback> itemsToExport = feedbackTable.getItems();

        try (FileWriter writer = new FileWriter(filePath)) {
            // Write CSV header
            writer.append("ID,Email,Service Type,Rating,Feedback,Submitted At\n");

            // Write data rows
            for (AdminFeedback feedback : itemsToExport) {
                writer.append(String.valueOf(feedback.getId())).append(",");
                writer.append(escapeCsv(feedback.getEmail())).append(",");
                writer.append(escapeCsv(feedback.getServiceType())).append(",");
                writer.append(feedback.getRating() != null ?
                        String.valueOf(feedback.getRating()) : "N/A").append(",");
                writer.append(escapeCsv(feedback.getFeedback())).append(",");
                writer.append(feedback.getSubmittedAt() != null ?
                        escapeCsv(feedback.getSubmittedAt().format(dateFormatter)) : "N/A");
                writer.append("\n");
            }

            // Write summary section
            writer.append("\n\n--- SUMMARY ---\n");
            writer.append("Total Feedback,").append(String.valueOf(itemsToExport.size())).append("\n");
            writer.append("Average Rating,").append(avgRatingLabel.getText()).append("\n");
            writer.append("Low Ratings (<=2),").append(lowRatingCountLabel.getText()).append("\n");
            writer.append("High Ratings (>=4),").append(highRatingCountLabel.getText()).append("\n");
            writer.append("Generated,").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }

        System.out.println("✅ CSV exported to: " + filePath);
        return filePath;
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private String exportToPDFEnhanced(String baseDirectory) throws IOException {
        LocalDate today = LocalDate.now();
        String folderName = "feedBack_" + today.format(folderDateFormatter);
        String folderPath = baseDirectory + File.separator + folderName;

        // Create folder if it doesn't exist
        Path folder = Paths.get(folderPath);
        if (!Files.exists(folder)) {
            Files.createDirectories(folder);
        }

        // Create filename with timestamp
        DateTimeFormatter timestampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
        String timestamp = LocalDateTime.now().format(timestampFormatter);
        String fileName = "feedback_report_" + timestamp + ".pdf";
        String filePath = folderPath + File.separator + fileName;

        // Prepare statistics string
        String statistics = String.format(
                "Total Feedback: %s\nAverage Rating: %s\nLow Ratings (<=2): %s\nHigh Ratings (>=4): %s",
                totalCountLabel.getText(),
                avgRatingLabel.getText(),
                lowRatingCountLabel.getText(),
                highRatingCountLabel.getText()
        );

        // Export using utility class
        List<AdminFeedback> itemsToExport = feedbackTable.getItems();
        PdfExportUtil.exportFeedbackReport(
                itemsToExport,
                statistics,
                filePath
        );

        System.out.println("✅ PDF exported to: " + filePath);
        return filePath;
    }

    private void showNotification(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        // Style the alert
        DialogPane dialogPane = alert.getDialogPane();
        dialogPane.setStyle("-fx-background-color: white; -fx-border-color: #3498db; -fx-border-width: 2;");

        alert.showAndWait();
    }

    private void showErrorAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText("An error occurred");
        alert.setContentText(message);

        // Style the alert
        DialogPane dialogPane = alert.getDialogPane();
        dialogPane.setStyle("-fx-background-color: white; -fx-border-color: #e74c3c; -fx-border-width: 2;");

        alert.showAndWait();
    }
}