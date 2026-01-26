// File: org.boda.admin.MainBage.MainBageOperations.ReportController.java
package org.boda.admin.MainBage.MainBageOperations;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.boda.admin.Data.Model.HourlyTicketData;
import org.boda.admin.Data.Model.TicketReport;
import org.boda.admin.Data.reporting.ReportService;
import org.boda.admin.HelloApplication;
import org.boda.admin.utils.SimpleChartExportUtil;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.logging.Logger;

public class ReportController {
    private static final Logger logger = Logger.getLogger(ReportController.class.getName());
    private final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // UI Components from enhanced FXML
    @FXML private DatePicker reportDate;
    @FXML private ToggleButton allButton, activeButton, completedButton, cancelledButton, activeCompletedButton;
    @FXML private Label totalTicketsLabel, activeCountLabel, completedCountLabel, cancelledCountLabel;
    @FXML private Label completionRateLabel, currentDateLabel, generationTimeLabel, chartSubtitle;
    @FXML private Label peakHourLabel, avgTicketsLabel, totalHoursLabel;
    @FXML private Label top1HourLabel, top2HourLabel, top3HourLabel;
    @FXML private Label avgResolutionLabel, cancellationRateLabel;
    @FXML private BarChart<String, Number> hourlyChart;
    @FXML private CategoryAxis hourAxis;
    @FXML private NumberAxis countAxis;
    @FXML private VBox serviceDistributionBox;
    @FXML private Button refreshButton, exportButton, toggleChartTypeBtn;
    @FXML private ImageView fullScreenIcon;

    // Create the ToggleGroup in the controller
    @FXML
    private final ToggleGroup statusGroup = new ToggleGroup();

    private final ReportService reportService = new ReportService();
    private String currentReportType = "ALL";
    private boolean isFullscreen = false;
    private boolean isBarChart = true;
    private TicketReport currentReport;
    private final Map<String, Integer> serviceDistribution = new HashMap<>();

    @FXML
    public void initialize() {
        // Set initial date
        LocalDate today = LocalDate.now();
        reportDate.setValue(today);
        currentDateLabel.setText(today.format(dateFormatter));
        generationTimeLabel.setText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

        // Setup toggle groups
        setupToggleGroups();

        // Setup date change listener
        reportDate.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                currentDateLabel.setText(newVal.format(dateFormatter));
                generateReport();
            }
        });

        // Setup chart properties
        setupChart();

        // Initialize with today's data
        generateReport();
    }

    private void setupToggleGroups() {
        allButton.setToggleGroup(statusGroup);
        activeButton.setToggleGroup(statusGroup);
        completedButton.setToggleGroup(statusGroup);
        cancelledButton.setToggleGroup(statusGroup);
        activeCompletedButton.setToggleGroup(null); // Independent button

        // Set initial selection
        allButton.setSelected(true);

        // Add style classes based on status
        allButton.getStyleClass().add("all");
        activeButton.getStyleClass().add("active");
        completedButton.getStyleClass().add("completed");
        cancelledButton.getStyleClass().add("cancelled");
        activeCompletedButton.getStyleClass().add("active-completed");
    }

    private void setupChart() {
        hourlyChart.setMinHeight(400);
        hourlyChart.setHorizontalGridLinesVisible(true);
        hourlyChart.setVerticalGridLinesVisible(true);
        hourlyChart.setLegendVisible(false);
        hourlyChart.setAnimated(true);

        // Style axes
        hourAxis.setTickLabelRotation(0);
        hourAxis.setTickLabelFont(javafx.scene.text.Font.font(11));

        countAxis.setTickUnit(1);
        countAxis.setMinorTickCount(1);
        countAxis.setTickLabelFont(javafx.scene.text.Font.font(11));

        // Set chart title
        chartSubtitle.setText("Hourly distribution of ticket creation");
    }

    @FXML
    private void toggleFullscreen() {
        Stage stage = (Stage) reportDate.getScene().getWindow();
        isFullscreen = !isFullscreen;
        stage.setFullScreen(isFullscreen);

        // Update icon
        if (isFullscreen) {
            fullScreenIcon.setImage(new Image(getClass().getResourceAsStream("/org/boda/admin/assets/fullscreen-exit.png")));
        } else {
            fullScreenIcon.setImage(new Image(getClass().getResourceAsStream("/org/boda/admin/assets/fullscreen-icon.png")));
        }
    }

    @FXML
    public void navToHome() throws IOException {
        HelloApplication.setRoot("MainBage/Dashboard");
    }

    @FXML
    private void onStatusChanged() {
        if (allButton.isSelected()) currentReportType = "ALL";
        else if (activeButton.isSelected()) currentReportType = "ACTIVE";
        else if (completedButton.isSelected()) currentReportType = "COMPLETED";
        else if (cancelledButton.isSelected()) currentReportType = "CANCELLED";
        else if (activeCompletedButton.isSelected()) currentReportType = "ACTIVE_COMPLETED";

        generateReport();
    }

    @FXML
    private void generateReport() {
        LocalDate selectedDate = reportDate.getValue();
        if (selectedDate == null) {
            showAlert("Error", "Please select a date", Alert.AlertType.ERROR);
            return;
        }

        try {
            // Show loading state
            setLoadingState(true);

            TicketReport report = reportService.generateTicketReport(selectedDate, currentReportType);
            currentReport = report;
            displayReport(report);

            // Update timestamp
            generationTimeLabel.setText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

        } catch (Exception e) {
            logger.severe("Failed to generate report: " + e.getMessage());
            showAlert("Error", "Failed to generate report: " + e.getMessage(), Alert.AlertType.ERROR);
        } finally {
            setLoadingState(false);
        }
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

    private void displayReport(TicketReport report) {
        if (report == null) {
            logger.warning("Received null report");
            return;
        }

        // Update main statistics
        totalTicketsLabel.setText(String.valueOf(report.getTotalTickets()));
        activeCountLabel.setText(String.valueOf(report.getActiveCount()));
        completedCountLabel.setText(String.valueOf(report.getCompletedCount()));
        cancelledCountLabel.setText(String.valueOf(report.getCancelledCount()));

        // Calculate and display derived metrics
        updateDerivedMetrics(report);

        // Update hourly chart
        updateHourlyChart(report.getHourlyData());

        // Update peak hours
        updatePeakHours(report.getHourlyData());

        // Update service distribution (you'll need to get this data from your service)
        updateServiceDistribution();

        // Update efficiency metrics
        updateEfficiencyMetrics(report);
    }

    private void updateDerivedMetrics(TicketReport report) {
        int total = report.getTotalTickets();
        int completed = report.getCompletedCount();
        int cancelled = report.getCancelledCount();

        // Calculate completion rate
        double completionRate = total > 0 ? (completed * 100.0 / total) : 0;
        completionRateLabel.setText(String.format("%.1f%%", completionRate));

        // Calculate cancellation rate
        double cancellationRate = total > 0 ? (cancelled * 100.0 / total) : 0;
        cancellationRateLabel.setText(String.format("%.1f%%", cancellationRate));
    }

    private void updateHourlyChart(List<HourlyTicketData> hourlyData) {
        logger.info("Updating chart with " + (hourlyData != null ? hourlyData.size() : 0) + " data points");

        // Clear existing data
        hourlyChart.getData().clear();

        if (hourlyData == null || hourlyData.isEmpty()) {
            logger.warning("No hourly data to display");
            return;
        }

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Tickets");

        // Sort data by hour
        hourlyData.sort(Comparator.comparingInt(HourlyTicketData::getHour));

        int totalTickets = 0;
        int maxTickets = 0;
        int peakHour = 0;

        for (HourlyTicketData data : hourlyData) {
            String hourLabel = String.format("%02d:00", data.getHour());
            int count = data.getCount();
            totalTickets += count;

            if (count > maxTickets) {
                maxTickets = count;
                peakHour = data.getHour();
            }

            series.getData().add(new XYChart.Data<>(hourLabel, count));
        }

        hourlyChart.getData().add(series);

        // Update chart statistics
        updateChartStatistics(hourlyData, totalTickets, peakHour, maxTickets);

        // Style the chart bars
        styleChartBars(series);
    }

    private void updateChartStatistics(List<HourlyTicketData> hourlyData, int totalTickets, int peakHour, int maxTickets) {
        // Update peak hour
        peakHourLabel.setText(String.format("Peak: %02d:00 (%d)", peakHour, maxTickets));

        // Update average tickets per hour
        double avgTickets = hourlyData.size() > 0 ? (double) totalTickets / hourlyData.size() : 0;
        avgTicketsLabel.setText(String.format("Avg: %.1f", avgTickets));

        // Update total hours
        totalHoursLabel.setText(String.format("Hours: %d", hourlyData.size()));
    }

    private void styleChartBars(XYChart.Series<String, Number> series) {
        javafx.application.Platform.runLater(() -> {
            try {
                // Style all bars
                for (XYChart.Data<String, Number> dataPoint : series.getData()) {
                    if (dataPoint.getNode() != null) {
                        // Set bar color based on value
                        int value = dataPoint.getYValue().intValue();
                        String color = getBarColor(value);

                        dataPoint.getNode().setStyle(String.format(
                                "-fx-bar-fill: %s; -fx-background-radius: 2 2 0 0;",
                                color
                        ));

                        // Add tooltip
                        Tooltip tooltip = new Tooltip(
                                String.format("Time: %s\nTickets: %d",
                                        dataPoint.getXValue(),
                                        dataPoint.getYValue().intValue())
                        );
                        tooltip.setStyle("-fx-font-size: 12px;");
                        Tooltip.install(dataPoint.getNode(), tooltip);

                        // Add hover effect
                        dataPoint.getNode().setOnMouseEntered(e -> {
                            dataPoint.getNode().setStyle(String.format(
                                    "-fx-bar-fill: %s; -fx-background-radius: 2 2 0 0; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.3), 5, 0, 0, 2);",
                                    getHoverColor(color)
                            ));
                        });

                        dataPoint.getNode().setOnMouseExited(e -> {
                            dataPoint.getNode().setStyle(String.format(
                                    "-fx-bar-fill: %s; -fx-background-radius: 2 2 0 0;",
                                    color
                            ));
                        });
                    }
                }

                // Force chart refresh
                hourlyChart.layout();

            } catch (Exception e) {
                logger.severe("Error styling chart: " + e.getMessage());
            }
        });
    }

    private String getBarColor(int value) {
        if (value >= 10) return "#e74c3c"; // High - Red
        if (value >= 5) return "#f39c12";  // Medium - Orange
        return "#2ecc71";                  // Low - Green
    }

    private String getHoverColor(String baseColor) {
        // Lighten the color on hover
        return baseColor.replace(")", ", 0.8)").replace("rgb", "rgba");
    }

    private void updatePeakHours(List<HourlyTicketData> hourlyData) {
        if (hourlyData == null || hourlyData.isEmpty()) {
            top1HourLabel.setText("1. --:-- (0)");
            top2HourLabel.setText("2. --:-- (0)");
            top3HourLabel.setText("3. --:-- (0)");
            return;
        }

        // Sort by count descending
        List<HourlyTicketData> sorted = new ArrayList<>(hourlyData);
        sorted.sort((a, b) -> Integer.compare(b.getCount(), a.getCount()));

        // Update top 3 hours
        if (sorted.size() > 0) {
            HourlyTicketData top1 = sorted.get(0);
            top1HourLabel.setText(String.format("1. %02d:00 (%d)", top1.getHour(), top1.getCount()));
        }

        if (sorted.size() > 1) {
            HourlyTicketData top2 = sorted.get(1);
            top2HourLabel.setText(String.format("2. %02d:00 (%d)", top2.getHour(), top2.getCount()));
        }

        if (sorted.size() > 2) {
            HourlyTicketData top3 = sorted.get(2);
            top3HourLabel.setText(String.format("3. %02d:00 (%d)", top3.getHour(), top3.getCount()));
        }
    }

    private void updateServiceDistribution() {
        // Clear existing service distribution
        serviceDistributionBox.getChildren().clear();

        // This is sample data - replace with actual service distribution from your service
        Map<String, Integer> sampleDistribution = new HashMap<>();
        sampleDistribution.put("Banking", 45);
        sampleDistribution.put("Insurance", 30);
        sampleDistribution.put("Loans", 15);
        sampleDistribution.put("Other", 10);

        int total = sampleDistribution.values().stream().mapToInt(Integer::intValue).sum();

        for (Map.Entry<String, Integer> entry : sampleDistribution.entrySet()) {
            String service = entry.getKey();
            int count = entry.getValue();
            double percentage = total > 0 ? (count * 100.0 / total) : 0;

            HBox serviceRow = createServiceDistributionRow(service, count, percentage);
            serviceDistributionBox.getChildren().add(serviceRow);
        }
    }

    private HBox createServiceDistributionRow(String service, int count, double percentage) {
        HBox row = new HBox(10);
        row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        row.setStyle("-fx-padding: 5 0;");

        // Service name
        Label nameLabel = new Label(service);
        nameLabel.setStyle("-fx-text-fill: #2c3e50; -fx-font-size: 12px;");
        nameLabel.setPrefWidth(80);

        // Progress bar
        Region progressBar = new Region();
        progressBar.setPrefHeight(6);
        progressBar.setPrefWidth(percentage * 2); // Scale for visibility
        progressBar.setStyle(String.format(
                "-fx-background-color: linear-gradient(to right, #3498db, #2980b9); -fx-background-radius: 3;"
        ));

        // Count and percentage
        Label statsLabel = new Label(String.format("%d (%.1f%%)", count, percentage));
        statsLabel.setStyle("-fx-text-fill: #7f8c8d; -fx-font-size: 11px; -fx-font-weight: bold;");

        row.getChildren().addAll(nameLabel, progressBar, statsLabel);
        HBox.setHgrow(progressBar, javafx.scene.layout.Priority.ALWAYS);

        return row;
    }

    private void updateEfficiencyMetrics(TicketReport report) {
        // Sample data - replace with actual calculations from your service
        avgResolutionLabel.setText("45 min");

        // Calculate cancellation rate
        int total = report.getTotalTickets();
        int cancelled = report.getCancelledCount();
        double cancellationRate = total > 0 ? (cancelled * 100.0 / total) : 0;
        cancellationRateLabel.setText(String.format("%.1f%%", cancellationRate));
    }

    @FXML
    private void exportReport() {
        if (currentReport == null) {
            showAlert("Export", "No report data to export. Please generate a report first.", Alert.AlertType.WARNING);
            return;
        }

        // Create directory chooser
        javafx.stage.DirectoryChooser directoryChooser = new javafx.stage.DirectoryChooser();
        directoryChooser.setTitle("Select Export Location");
        directoryChooser.setInitialDirectory(new java.io.File(System.getProperty("user.home")));

        java.io.File selectedDirectory = directoryChooser.showDialog(reportDate.getScene().getWindow());
        if (selectedDirectory != null) {
            try {
                String exportPath = exportReportToCSV(selectedDirectory.getAbsolutePath());
                showAlert("Export Successful",
                        String.format("Report exported to:\n%s", exportPath),
                        Alert.AlertType.INFORMATION);
            } catch (IOException e) {
                logger.severe("Failed to export report: " + e.getMessage());
                showAlert("Export Failed", "Failed to export report: " + e.getMessage(), Alert.AlertType.ERROR);
            }
        }
    }

    private String exportReportToCSV(String baseDirectory) throws IOException {
        LocalDate today = LocalDate.now();
        String folderName = "ticket_reports_" + today.format(dateFormatter);
        String folderPath = baseDirectory + java.io.File.separator + folderName;

        // Create folder if it doesn't exist
        java.nio.file.Path folder = java.nio.file.Paths.get(folderPath);
        if (!java.nio.file.Files.exists(folder)) {
            java.nio.file.Files.createDirectories(folder);
        }

        // Create filename with timestamp
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String fileName = String.format("ticket_report_%s_%s.csv",
                reportDate.getValue().format(dateFormatter),
                currentReportType.toLowerCase());
        String filePath = folderPath + java.io.File.separator + fileName;

        try (java.io.FileWriter writer = new java.io.FileWriter(filePath)) {
            // Write header
            writer.append("Ticket Report - ").append(reportDate.getValue().format(dateFormatter)).append("\n");
            writer.append("Report Type: ").append(currentReportType).append("\n");
            writer.append("Generated: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n\n");

            // Write summary
            writer.append("SUMMARY\n");
            writer.append("Total Tickets,").append(String.valueOf(currentReport.getTotalTickets())).append("\n");
            writer.append("Active Tickets,").append(String.valueOf(currentReport.getActiveCount())).append("\n");
            writer.append("Completed Tickets,").append(String.valueOf(currentReport.getCompletedCount())).append("\n");
            writer.append("Cancelled Tickets,").append(String.valueOf(currentReport.getCancelledCount())).append("\n");

            // Write hourly data
            writer.append("\nHOURLY DISTRIBUTION\n");
            writer.append("Hour,Ticket Count\n");

            if (currentReport.getHourlyData() != null) {
                List<HourlyTicketData> sortedData = new ArrayList<>(currentReport.getHourlyData());
                sortedData.sort(Comparator.comparingInt(HourlyTicketData::getHour));

                for (HourlyTicketData data : sortedData) {
                    writer.append(String.format("%02d:00", data.getHour())).append(",");
                    writer.append(String.valueOf(data.getCount())).append("\n");
                }
            }

            logger.info("✅ Report exported to: " + filePath);
            return filePath;
        }
    }

    @FXML
    private void exportChart() {
        if (hourlyChart == null || hourlyChart.getData().isEmpty()) {
            showAlert("Export Chart", "No chart data to export. Please generate a report first.", Alert.AlertType.WARNING);
            return;
        }

        try {
            // Simple PNG export
            File exportedFile = SimpleChartExportUtil.exportChartToPNG(
                    hourlyChart,
                    "Ticket_Generation_Chart"
            );

            if (exportedFile != null) {
                // Show success message
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Export Successful");
                alert.setHeaderText("Chart exported successfully!");
                alert.setContentText("File saved to:\n" + exportedFile.getAbsolutePath());

                // Add open file option
                ButtonType openButton = new ButtonType("Open File", ButtonBar.ButtonData.YES);
                alert.getButtonTypes().add(openButton);

                Optional<ButtonType> result = alert.showAndWait();
                if (result.isPresent() && result.get() == openButton) {
                    openFile(exportedFile);
                }
            }

        } catch (Exception e) {
            logger.severe("Failed to export chart: " + e.getMessage());
            showAlert("Export Failed", "Failed to export chart: " + e.getMessage(), Alert.AlertType.ERROR);
            e.printStackTrace();
        }
    }



    private List<XYChart.Data<String, Number>> getCurrentChartData() {
        List<XYChart.Data<String, Number>> dataPoints = new ArrayList<>();

        if (hourlyChart.getData() != null && !hourlyChart.getData().isEmpty()) {
            XYChart.Series<String, Number> series = hourlyChart.getData().get(0);
            dataPoints.addAll(series.getData());
        }

        return dataPoints;
    }

    private String prepareChartStatistics() {
        return String.format(
                "Date: %s\nReport Type: %s\nTotal Tickets: %s\nActive: %s\nCompleted: %s\nCancelled: %s",
                reportDate.getValue() != null ? reportDate.getValue().format(dateFormatter) : "N/A",
                currentReportType,
                totalTicketsLabel.getText(),
                activeCountLabel.getText(),
                completedCountLabel.getText(),
                cancelledCountLabel.getText()
        );
    }

    private String generateDefaultFileName(String extension) {
        DateTimeFormatter timestampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
        String timestamp = LocalDateTime.now().format(timestampFormatter);
        String dateStr = reportDate.getValue() != null ?
                reportDate.getValue().format(dateFormatter) : "report";

        return String.format("chart_%s_%s.%s",
                dateStr.replace("-", ""),
                timestamp,
                extension.toLowerCase());
    }

    private void showExportSuccessAlert(File file, String format) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Export Successful");
        alert.setHeaderText("Chart exported successfully!");
        alert.setContentText(String.format(
                "Format: %s\nFile: %s\nSize: %.2f KB\nLocation: %s",
                format,
                file.getName(),
                file.length() / 1024.0,
                file.getParent()
        ));

        // Add open file button
        ButtonType openButton = new ButtonType("Open File", ButtonBar.ButtonData.YES);
        ButtonType folderButton = new ButtonType("Open Folder", ButtonBar.ButtonData.OTHER);
        alert.getButtonTypes().setAll(openButton, folderButton, ButtonType.CLOSE);

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent()) {
            if (result.get() == openButton) {
                openFile(file);
            } else if (result.get() == folderButton) {
                openContainingFolder(file);
            }
        }
    }

    private void openFile(File file) {
        try {
            if (java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().open(file);
            }
        } catch (IOException e) {
            logger.warning("Failed to open file: " + e.getMessage());
        }
    }

    private void openContainingFolder(File file) {
        try {
            if (java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().open(file.getParentFile());
            }
        } catch (IOException e) {
            logger.warning("Failed to open folder: " + e.getMessage());
        }
    }

    @FXML
    private void toggleChartType() {
        isBarChart = !isBarChart;

        if (isBarChart) {
            toggleChartTypeBtn.setText("View as Line");
            hourlyChart.getData().clear();
            if (currentReport != null && currentReport.getHourlyData() != null) {
                updateHourlyChart(currentReport.getHourlyData());
            }
        } else {
            toggleChartTypeBtn.setText("View as Bar");
            // Convert to line chart - in a real implementation, you might use a different chart type
            showAlert("Chart Type", "Line chart view will be implemented in the next update.", Alert.AlertType.INFORMATION);
        }
    }

    @FXML
    private void useToday() {
        LocalDate today = LocalDate.now();
        reportDate.setValue(today);
        currentDateLabel.setText(today.format(dateFormatter));
        generateReport();
    }

    @FXML
    private void useYesterday() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        reportDate.setValue(yesterday);
        currentDateLabel.setText(yesterday.format(dateFormatter));
        generateReport();
    }

    @FXML
    private void useLast7Days() {
        showAlert("Date Range", "Last 7 days view will be implemented soon.", Alert.AlertType.INFORMATION);
        // For now, just set to today
        useToday();
    }

    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        // Style the alert
        DialogPane dialogPane = alert.getDialogPane();
        dialogPane.setStyle("-fx-background-color: white; -fx-border-color: #3498db; -fx-border-width: 2;");

        alert.showAndWait();
    }



}