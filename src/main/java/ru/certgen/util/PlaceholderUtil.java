package ru.certgen.util;

import ru.certgen.model.Participant;

import java.text.Normalizer;
import java.util.Map;
import java.util.regex.Pattern;

public class PlaceholderUtil {

    public static void replacePlaceholders(
            org.apache.poi.xwpf.usermodel.XWPFDocument doc,
            Map<String, String> placeholders) {

        // В абзацах
        for (org.apache.poi.xwpf.usermodel.XWPFParagraph para : doc.getParagraphs()) {
            replaceParagraph(para, placeholders);
        }

        // В таблицах
        for (org.apache.poi.xwpf.usermodel.XWPFTable table : doc.getTables()) {
            for (org.apache.poi.xwpf.usermodel.XWPFTableRow row : table.getRows()) {
                for (org.apache.poi.xwpf.usermodel.XWPFTableCell cell : row.getTableCells()) {
                    for (org.apache.poi.xwpf.usermodel.XWPFParagraph para : cell.getParagraphs()) {
                        replaceParagraph(para, placeholders);
                    }
                }
            }
        }
    }

    private static void replaceParagraph(
            org.apache.poi.xwpf.usermodel.XWPFParagraph para,
            Map<String, String> placeholders) {

        // Объединяем текст всех ранов параграфа
        String fullText = para.getRuns().stream()
                .map(r -> r.getText(0) != null ? r.getText(0) : "")
                .reduce("", String::concat);

        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            if (fullText.contains(entry.getKey())) {
                fullText = fullText.replace(entry.getKey(), entry.getValue());
            }
        }

        // Записываем обратно в первый ран, остальные очищаем
        if (!para.getRuns().isEmpty()) {
            para.getRuns().get(0).setText(fullText, 0);
            for (int i = 1; i < para.getRuns().size(); i++) {
                para.getRuns().get(i).setText("", 0);
            }
        }
    }
}
