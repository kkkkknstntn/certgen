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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.certgen.model.GenerationLog.OutputFormat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public class PdfOverlayRenderer {

    private static final Logger log =
            LoggerFactory.getLogger(PdfOverlayRenderer.class);

    public void render(
            Path templatePdf,
            Path outputFile,
            Map<String, String> data,
            OutputFormat outputFormat
    ) throws Exception {

        Path tmpPdf = outputFormat == OutputFormat.PDF
                ? outputFile
                : Files.createTempFile("certgen_", ".pdf");

        renderPdf(templatePdf, tmpPdf, data);

        if (outputFormat == OutputFormat.PNG) {

            convertPdfToPng(tmpPdf, outputFile);

            Files.deleteIfExists(tmpPdf);
        }
    }

    private void renderPdf(
            Path templatePdf,
            Path outputPdf,
            Map<String, String> data
    ) throws Exception {

        try (
                PdfReader reader = new PdfReader(templatePdf.toFile());
                PdfWriter writer = new PdfWriter(outputPdf.toFile());
                PdfDocument pdf = new PdfDocument(reader, writer)
        ) {

            PdfPage page = pdf.getFirstPage();

            Rectangle size = page.getPageSize();

            float width = size.getWidth();
            float height = size.getHeight();

            PdfCanvas pdfCanvas = new PdfCanvas(
                    page.newContentStreamAfter(),
                    page.getResources(),
                    pdf
            );

            Canvas canvas = new Canvas(pdfCanvas, size);

            // =====================================================
            // ШРИФТ С КИРИЛЛИЦЕЙ
            // =====================================================

            PdfFont font = PdfFontFactory.createFont(
                    "src/main/resources/fonts/arial.ttf",
                    PdfEncodings.IDENTITY_H
            );

            canvas.setFont(font);
            canvas.setFontColor(ColorConstants.BLACK);

            float centerX = width / 2f;

            // =====================================================
            // ФИО
            // =====================================================

            String fullName = data.getOrDefault("{{ФИО}}", "");

            canvas.setFontSize(34);

            canvas.showTextAligned(
                    fullName,
                    centerX,
                    height * 0.56f,
                    TextAlignment.CENTER
            );

            // =====================================================
            // МЕРОПРИЯТИЕ
            // =====================================================

            String event = data.getOrDefault("{{МЕРОПРИЯТИЕ}}", "");

            canvas.setFontSize(22);

            canvas.showTextAligned(
                    event,
                    centerX,
                    height * 0.47f,
                    TextAlignment.CENTER
            );

            // =====================================================
            // УНИВЕРСИТЕТ
            // =====================================================

            String university =
                    data.getOrDefault("{{УНИВЕРСИТЕТ}}", "");

            canvas.setFontSize(18);

            canvas.showTextAligned(
                    university,
                    centerX,
                    height * 0.39f,
                    TextAlignment.CENTER
            );

            // =====================================================
            // ГОРОД
            // =====================================================

            String city =
                    data.getOrDefault("{{ГОРОД}}", "");

            canvas.setFontSize(16);

            canvas.showTextAligned(
                    city,
                    centerX,
                    height * 0.30f,
                    TextAlignment.CENTER
            );

            // =====================================================
            // ДАТА
            // =====================================================

            String date =
                    data.getOrDefault("{{ДАТА}}", "");

            canvas.setFontSize(15);

            canvas.showTextAligned(
                    date,
                    centerX,
                    height * 0.20f,
                    TextAlignment.CENTER
            );

            canvas.close();

            log.info("PDF generated successfully: {}", outputPdf);
        }
    }

    private void convertPdfToPng(
            Path pdfPath,
            Path outputPng
    ) throws Exception {

        String out = outputPng.toAbsolutePath()
                .toString()
                .replace(".png", "");

        ProcessBuilder pb = new ProcessBuilder(
                "pdftoppm",
                "-png",
                "-r", "250",
                "-singlefile",
                pdfPath.toAbsolutePath().toString(),
                out
        );

        pb.redirectErrorStream(true);

        Process process = pb.start();

        int code = process.waitFor();

        if (code != 0) {

            String error =
                    new String(process.getInputStream().readAllBytes());

            throw new RuntimeException(error);
        }
    }
}