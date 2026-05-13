package ru.certgen.service;

import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.*;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.layout.Canvas;
import com.itextpdf.layout.properties.TextAlignment;
import lombok.RequiredArgsConstructor;
import org.apache.poi.xwpf.usermodel.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Path;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UniversalCertificateRenderer {

    private static final Logger log =
            LoggerFactory.getLogger(UniversalCertificateRenderer.class);

    private static final String FONT_PATH =
            "src/main/resources/fonts/arial.ttf";

    // =========================================================
    // PUBLIC API
    // =========================================================

    public void render(Path template, Path output, Map<String, String> data, boolean usePlaceholders) throws Exception {

        String ext = getExtension(template);

        switch (ext) {

            case "pdf" -> renderPdf(template, output, data);

            case "png", "jpg", "jpeg" -> renderImage(template, output, data);

            case "docx" -> renderDocx(template, output, data, usePlaceholders);

            default -> throw new IllegalArgumentException("Unsupported format: " + ext);
        }
    }

    // =========================================================
    // PDF (UNCHANGED WORKING VERSION)
    // =========================================================

    private void renderPdf(
            Path templatePdf,
            Path outputPdf,
            Map<String, String> data
    ) throws Exception {

        try (
                PdfReader reader =
                        new PdfReader(templatePdf.toFile());

                PdfWriter writer =
                        new PdfWriter(outputPdf.toFile());

                PdfDocument pdf =
                        new PdfDocument(reader, writer)
        ) {

            PdfPage page = pdf.getFirstPage();

            Rectangle size = page.getPageSize();

            PdfCanvas canvas = new PdfCanvas(
                    page.newContentStreamAfter(),
                    page.getResources(),
                    pdf
            );

            Canvas c = new Canvas(canvas, size);

            PdfFont font = PdfFontFactory.createFont(
                    FONT_PATH,
                    PdfEncodings.IDENTITY_H
            );

            float cx = size.getWidth() / 2f;

            c.setFont(font);
            c.setFontColor(ColorConstants.BLACK);

            // =====================================================
            // ФИО
            // =====================================================

            c.setFontSize(34);

            c.showTextAligned(
                    data.getOrDefault("{{ФИО}}", ""),
                    cx,
                    size.getHeight() * 0.62f,
                    TextAlignment.CENTER
            );

            // =====================================================
            // МЕРОПРИЯТИЕ
            // =====================================================

            c.setFontSize(22);

            c.showTextAligned(
                    data.getOrDefault("{{МЕРОПРИЯТИЕ}}", ""),
                    cx,
                    size.getHeight() * 0.53f,
                    TextAlignment.CENTER
            );

            // =====================================================
            // УНИВЕРСИТЕТ
            // =====================================================

            c.setFontSize(18);

            c.showTextAligned(
                    data.getOrDefault("{{УНИВЕРСИТЕТ}}", ""),
                    cx,
                    size.getHeight() * 0.45f,
                    TextAlignment.CENTER
            );

            // =====================================================
            // ФАКУЛЬТЕТ
            // =====================================================

            c.setFontSize(17);

            c.showTextAligned(
                    data.getOrDefault("{{ФАКУЛЬТЕТ}}", ""),
                    cx,
                    size.getHeight() * 0.39f,
                    TextAlignment.CENTER
            );

            // =====================================================
            // ГОРОД
            // =====================================================

            c.setFontSize(16);

            c.showTextAligned(
                    data.getOrDefault("{{ГОРОД}}", ""),
                    cx,
                    size.getHeight() * 0.33f,
                    TextAlignment.CENTER
            );

            // =====================================================
            // ДАТА
            // =====================================================

            c.setFontSize(14);

            c.showTextAligned(
                    data.getOrDefault("{{ДАТА}}", ""),
                    cx,
                    size.getHeight() * 0.26f,
                    TextAlignment.CENTER
            );

            c.close();
        }
    }

    // =========================================================
    // IMAGE (UNCHANGED WORKING VERSION)
    // =========================================================

    private void renderImage(
            Path template,
            Path output,
            Map<String, String> data
    ) throws Exception {

        BufferedImage image =
                ImageIO.read(template.toFile());

        Graphics2D g = image.createGraphics();

        g.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON
        );

        g.setColor(Color.BLACK);

        int width = image.getWidth();
        int height = image.getHeight();

        // =====================================================
        // ФИО
        // =====================================================

        g.setFont(new Font("Arial", Font.BOLD, 42));

        drawCentered(
                g,
                data.getOrDefault("{{ФИО}}", ""),
                width,
                (int) (height * 0.82)
        );

        // =====================================================
        // МЕРОПРИЯТИЕ
        // =====================================================

        g.setFont(new Font("Arial", Font.PLAIN, 28));

        drawCentered(
                g,
                data.getOrDefault("{{МЕРОПРИЯТИЕ}}", ""),
                width,
                (int) (height * 0.73)
        );

        // =====================================================
        // УНИВЕРСИТЕТ
        // =====================================================

        g.setFont(new Font("Arial", Font.PLAIN, 22));

        drawCentered(
                g,
                data.getOrDefault("{{УНИВЕРСИТЕТ}}", ""),
                width,
                (int) (height * 0.65)
        );

        // =====================================================
        // ФАКУЛЬТЕТ
        // =====================================================

        g.setFont(new Font("Arial", Font.PLAIN, 20));

        drawCentered(
                g,
                data.getOrDefault("{{ФАКУЛЬТЕТ}}", ""),
                width,
                (int) (height * 0.59)
        );

        // =====================================================
        // ГОРОД
        // =====================================================

        g.setFont(new Font("Arial", Font.PLAIN, 18));

        drawCentered(
                g,
                data.getOrDefault("{{ГОРОД}}", ""),
                width,
                (int) (height * 0.53)
        );

        // =====================================================
        // ДАТА
        // =====================================================

        g.setFont(new Font("Arial", Font.PLAIN, 16));

        drawCentered(
                g,
                data.getOrDefault("{{ДАТА}}", ""),
                width,
                (int) (height * 0.46)
        );

        g.dispose();

        String ext = getExtension(output);

        ImageIO.write(
                image,
                ext.equals("jpg") ? "jpeg" : ext,
                output.toFile()
        );

        log.info("Image rendered: {}", output);
    }

    private void drawCentered(Graphics2D g, String text, int width, int y) {
        FontMetrics fm = g.getFontMetrics();
        int x = (width - fm.stringWidth(text)) / 2;
        g.drawString(text, x, y);
    }

    // =========================================================
    // DOCX (🔥 FIXED — MAIN BUG WAS HERE)
    // =========================================================

    private void renderDocx(
            Path template,
            Path output,
            Map<String, String> data,
            boolean usePlaceholders
    ) throws Exception {

        try (
                FileInputStream fis =
                        new FileInputStream(template.toFile());

                XWPFDocument doc =
                        new XWPFDocument(fis)
        ) {

            // =====================================================
            // РЕЖИМ PLACEHOLDERS
            // =====================================================

            if (usePlaceholders) {

                for (XWPFParagraph p : doc.getParagraphs()) {
                    replaceParagraph(p, data);
                }

                for (XWPFTable t : doc.getTables()) {

                    for (XWPFTableRow r : t.getRows()) {

                        for (XWPFTableCell c : r.getTableCells()) {

                            for (XWPFParagraph p : c.getParagraphs()) {

                                replaceParagraph(p, data);
                            }
                        }
                    }
                }

                log.info("DOCX placeholders replaced");
            }

            // =====================================================
            // РЕЖИМ OVERLAY
            // =====================================================

            else {

                log.info("DOCX overlay mode");

                XWPFParagraph p = doc.createParagraph();

                p.setAlignment(ParagraphAlignment.CENTER);

                addRun(
                        p,
                        data.getOrDefault("{{ФИО}}", ""),
                        28,
                        true
                );

                addRun(
                        p,
                        data.getOrDefault("{{МЕРОПРИЯТИЕ}}", ""),
                        20,
                        false
                );

                addRun(
                        p,
                        data.getOrDefault("{{УНИВЕРСИТЕТ}}", ""),
                        16,
                        false
                );

                addRun(
                        p,
                        data.getOrDefault("{{ФАКУЛЬТЕТ}}", ""),
                        16,
                        false
                );

                addRun(
                        p,
                        data.getOrDefault("{{ГОРОД}}", ""),
                        16,
                        false
                );

                addRun(
                        p,
                        data.getOrDefault("{{ДАТА}}", ""),
                        14,
                        false
                );
            }

            // =====================================================
            // SAVE
            // =====================================================

            try (
                    FileOutputStream fos =
                            new FileOutputStream(output.toFile())
            ) {

                doc.write(fos);
            }

            log.info("DOCX rendered: {}", output);
        }
    }

    private void addRun(
            XWPFParagraph paragraph,
            String text,
            int size,
            boolean bold
    ) {

        XWPFRun run = paragraph.createRun();

        run.setText(text);

        run.setBold(bold);

        run.setFontSize(size);

        run.addBreak();
    }

    // =========================================================
    // FIXED REPLACE (CRITICAL FIX)
    // =========================================================

    private void replaceParagraph(XWPFParagraph p, Map<String, String> data) {

        String text = p.getText();

        if (text == null || text.isBlank()) return;

        text = text
                .replace("{{ФИО}}", data.getOrDefault("{{ФИО}}", ""))
                .replace("{{МЕРОПРИЯТИЕ}}", data.getOrDefault("{{МЕРОПРИЯТИЕ}}", ""))
                .replace("{{УНИВЕРСИТЕТ}}", data.getOrDefault("{{УНИВЕРСИТЕТ}}", ""))
                .replace("{{ФАКУЛЬТЕТ}}", data.getOrDefault("{{ФАКУЛЬТЕТ}}", ""))
                .replace("{{ГОРОД}}", data.getOrDefault("{{ГОРОД}}", ""))
                .replace("{{ДАТА}}", data.getOrDefault("{{ДАТА}}", ""));

        for (int i = p.getRuns().size() - 1; i >= 0; i--) {
            p.removeRun(i);
        }

        XWPFRun run = p.createRun();
        run.setText(text);
    }

    // =========================================================
    // HELPERS
    // =========================================================

    private String getExtension(Path path) {
        String name = path.getFileName().toString().toLowerCase();
        int idx = name.lastIndexOf(".");
        return idx == -1 ? "" : name.substring(idx + 1);
    }
}