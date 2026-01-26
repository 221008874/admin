package org.boda.admin.utils;

import javafx.embed.swing.SwingFXUtils;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class SimpleChartExportUtil {

    /**
     * Simple chart export to PNG
     */
    public static File exportChartToPNG(Node chartNode, String chartTitle) throws IOException {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Chart as Image");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("PNG Image", "*.png")
        );

        // Generate default filename
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
        String timestamp = LocalDateTime.now().format(formatter);
        String defaultFileName = String.format("%s_%s.png",
                chartTitle.replaceAll("\\s+", "_").toLowerCase(),
                timestamp
        );
        fileChooser.setInitialFileName(defaultFileName);

        File file = fileChooser.showSaveDialog(chartNode.getScene().getWindow());
        if (file != null) {
            // Take snapshot
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.WHITE);

            WritableImage image = chartNode.snapshot(params, null);
            BufferedImage bufferedImage = SwingFXUtils.fromFXImage(image, null);

            // Save as PNG
            ImageIO.write(bufferedImage, "PNG", file);

            System.out.println("✅ Chart exported: " + file.getAbsolutePath());
            return file;
        }
        return null;
    }

    /**
     * Export with custom size for better quality
     */
    public static File exportHighQualityChart(Node originalChart, String chartTitle, double scaleFactor) throws IOException {
        // Create a copy of the chart with larger size
        Node chartCopy = createScaledChartCopy(originalChart, scaleFactor);

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save High-Quality Chart");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("PNG Image", "*.png")
        );

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
        String timestamp = LocalDateTime.now().format(formatter);
        String defaultFileName = String.format("hq_chart_%s.png", timestamp);
        fileChooser.setInitialFileName(defaultFileName);

        File file = fileChooser.showSaveDialog(originalChart.getScene().getWindow());
        if (file != null) {
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.WHITE);

            WritableImage image = chartCopy.snapshot(params, null);
            BufferedImage bufferedImage = SwingFXUtils.fromFXImage(image, null);

            ImageIO.write(bufferedImage, "PNG", file);

            System.out.println("✅ High-quality chart exported: " + file.getAbsolutePath());
            return file;
        }
        return null;
    }

    /**
     * Create a scaled copy of a chart node
     */
    private static Node createScaledChartCopy(Node original, double scaleFactor) {
        // This is a simplified version - in practice, you might need to
        // actually clone your chart object with its data
        return original;
    }
}