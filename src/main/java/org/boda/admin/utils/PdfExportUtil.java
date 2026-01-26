package org.boda.admin.utils;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.boda.admin.Data.Model.AdminFeedback;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class PdfExportUtil {

    public static void exportFeedbackReport(List<AdminFeedback> feedbackList,
                                            String statistics,
                                            String filePath) throws IOException {

        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDPageContentStream contentStream = new PDPageContentStream(document, page);

            // Page margins
            float margin = 50;
            float yPosition = page.getMediaBox().getHeight() - margin;
            float width = page.getMediaBox().getWidth() - 2 * margin;

            // Add header
            addHeader(contentStream, margin, yPosition, width);
            yPosition -= 100;

            // Add statistics - Use ASCII characters instead of Unicode
            addStatistics(contentStream, margin, yPosition, statistics);
            yPosition -= 80;

            // Add feedback table
            addFeedbackTable(contentStream, margin, yPosition, width, feedbackList);

            // Add footer
            addFooter(contentStream, page, margin);

            contentStream.close();
            document.save(filePath);
        }
    }

    private static void addHeader(PDPageContentStream contentStream,
                                  float margin, float yPosition, float width) throws IOException {
        // Use the new constructor for PDFBox 3.x
        PDType1Font helveticaBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        PDType1Font helvetica = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        PDType1Font helveticaOblique = new PDType1Font(Standard14Fonts.FontName.HELVETICA_OBLIQUE);

        // Title
        contentStream.setFont(helveticaBold, 24);
        contentStream.beginText();
        contentStream.newLineAtOffset(margin, yPosition);
        contentStream.showText("Customer Feedback Report");
        contentStream.endText();

        // Subtitle
        contentStream.setFont(helveticaOblique, 12);
        contentStream.beginText();
        contentStream.newLineAtOffset(margin, yPosition - 25);
        contentStream.showText("Detailed feedback analysis report");
        contentStream.endText();

        // Date
        String currentDate = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        contentStream.setFont(helvetica, 10);
        contentStream.beginText();
        contentStream.newLineAtOffset(margin + width - 150, yPosition - 25);
        contentStream.showText("Generated: " + currentDate);
        contentStream.endText();

        // Separator line
        contentStream.moveTo(margin, yPosition - 40);
        contentStream.lineTo(margin + width, yPosition - 40);
        contentStream.stroke();
    }

    private static void addStatistics(PDPageContentStream contentStream,
                                      float margin, float yPosition,
                                      String statistics) throws IOException {
        PDType1Font helveticaBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        PDType1Font helvetica = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

        contentStream.setFont(helveticaBold, 14);
        contentStream.beginText();
        contentStream.newLineAtOffset(margin, yPosition);
        contentStream.showText("Summary Statistics");
        contentStream.endText();

        contentStream.setFont(helvetica, 10);
        String[] stats = statistics.split("\n");
        for (String stat : stats) {
            yPosition -= 15;
            contentStream.beginText();
            contentStream.newLineAtOffset(margin + 10, yPosition);
            contentStream.showText(stat);
            contentStream.endText();
        }
    }

    private static void addFeedbackTable(PDPageContentStream contentStream,
                                         float margin, float yPosition,
                                         float width, List<AdminFeedback> feedbackList) throws IOException {

        PDType1Font helveticaBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        PDType1Font helvetica = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

        contentStream.setFont(helveticaBold, 12);
        contentStream.beginText();
        contentStream.newLineAtOffset(margin, yPosition);
        contentStream.showText("Feedback Details");
        contentStream.endText();
        yPosition -= 20;

        // Draw table header
        float[] columnWidths = {100, 80, 60, 200, 100};
        String[] headers = {"Email", "Service", "Rating", "Feedback", "Date"};

        contentStream.setFont(helveticaBold, 10);
        contentStream.beginText();
        contentStream.newLineAtOffset(margin, yPosition);
        for (int i = 0; i < headers.length; i++) {
            contentStream.showText(headers[i]);
            contentStream.newLineAtOffset(columnWidths[i], 0);
        }
        contentStream.endText();

        // Draw header line
        contentStream.moveTo(margin, yPosition - 5);
        contentStream.lineTo(margin + width, yPosition - 5);
        contentStream.stroke();
        yPosition -= 15;

        // Add table rows
        contentStream.setFont(helvetica, 9);
        int maxRowsPerPage = 30;
        int rowsAdded = 0;

        for (AdminFeedback feedback : feedbackList) {
            if (rowsAdded >= maxRowsPerPage) {
                // Start new page logic would go here
                break;
            }

            // Use simple text for rating instead of star emoji
            String ratingText = feedback.getRating() != null ?
                    String.valueOf(feedback.getRating()) : "N/A";

            String[] rowData = {
                    truncate(feedback.getEmail(), 25),
                    feedback.getServiceType(),
                    ratingText,
                    truncate(feedback.getFeedback(), 40),
                    feedback.getSubmittedAt() != null ?
                            feedback.getSubmittedAt().format(DateTimeFormatter.ofPattern("MM/dd HH:mm")) : "N/A"
            };

            contentStream.beginText();
            contentStream.newLineAtOffset(margin, yPosition);
            for (int i = 0; i < rowData.length; i++) {
                contentStream.showText(rowData[i]);
                contentStream.newLineAtOffset(columnWidths[i], 0);
            }
            contentStream.endText();

            yPosition -= 12;
            rowsAdded++;

            // Draw row separator
            if (rowsAdded < maxRowsPerPage && rowsAdded < feedbackList.size()) {
                contentStream.moveTo(margin, yPosition + 6);
                contentStream.lineTo(margin + width, yPosition + 6);
                contentStream.setLineWidth(0.1f);
                contentStream.stroke();
            }
        }
    }

    private static void addFooter(PDPageContentStream contentStream, PDPage page, float margin) throws IOException {
        PDType1Font helvetica = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

        float footerY = margin - 10;
        contentStream.setFont(helvetica, 8);
        contentStream.beginText();
        contentStream.newLineAtOffset(margin, footerY);
        contentStream.showText("Page 1 of 1 • Generated by Customer Feedback System");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(page.getMediaBox().getWidth() - margin - 100, footerY);
        contentStream.showText("Confidential");
        contentStream.endText();
    }

    private static String truncate(String text, int maxLength) {
        if (text == null) return "";
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength - 3) + "...";
    }
}