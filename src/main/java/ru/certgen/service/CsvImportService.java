package ru.certgen.service;

import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReaderBuilder;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import ru.certgen.model.Participant;
import ru.certgen.model.Template.DocType;

import java.io.*;
import java.util.*;

/**
 * Импорт участников из CSV-файла.
 * Обязательные колонки: last_name, first_name, doc_type
 * Необязательные: middle_name, university, city, faculty
 */
@Service
@Slf4j
public class CsvImportService {

    private static final Set<String> REQUIRED_HEADERS =
            Set.of("last_name", "first_name", "doc_type");

    /**
     * Парсит CSV и возвращает список участников.
     * Разделитель определяется автоматически (';' или ',').
     *
     * @throws ImportValidationException если данные некорректны
     */
    public List<Participant> importParticipants(String csvPath) {
        log.info("Parsing CSV: {}", csvPath);

        // Определяем разделитель по первой строке
        char separator = detectSeparator(csvPath);
        log.debug("Detected CSV separator: '{}'", separator);

        List<ValidationError> errors = new ArrayList<>();
        List<Participant> participants = new ArrayList<>();
        int lineNumber = 0;

        try (var reader = new CSVReaderBuilder(new FileReader(csvPath))
                .withCSVParser(new CSVParserBuilder().withSeparator(separator).build())
                .build()) {

            String[] headers = reader.readNext();
            lineNumber++;

            if (headers == null) throw new ImportValidationException("CSV файл пустой");

            Map<String, Integer> colIndex = buildHeaderIndex(headers);
            validateHeaders(colIndex);

            String[] row;
            while ((row = reader.readNext()) != null) {
                lineNumber++;
                try {
                    Participant p = parseRow(row, colIndex, lineNumber);
                    participants.add(p);
                } catch (RowValidationException e) {
                    errors.add(new ValidationError(lineNumber, e.getMessage()));
                }
            }

        } catch (ImportValidationException e) {
            throw e;
        } catch (Exception e) {
            throw new ImportValidationException("Ошибка чтения CSV: " + e.getMessage());
        }

        if (!errors.isEmpty()) {
            throw new ImportValidationException(buildErrorMessage(errors));
        }

        log.info("CSV imported: {} participants", participants.size());
        return participants;
    }

    private Participant parseRow(String[] row, Map<String, Integer> idx, int line) {
        String lastName  = getCell(row, idx, "last_name");
        String firstName = getCell(row, idx, "first_name");
        String docTypeRaw = getCell(row, idx, "doc_type");

        if (lastName.isBlank())
            throw new RowValidationException("Строка " + line + ": поле 'last_name' обязательно");
        if (firstName.isBlank())
            throw new RowValidationException("Строка " + line + ": поле 'first_name' обязательно");

        return Participant.builder()
                .lastName(lastName.trim())
                .firstName(firstName.trim())
                .middleName(getCell(row, idx, "middle_name"))
                .university(getCell(row, idx, "university"))
                .city(getCell(row, idx, "city"))
                .faculty(getCell(row, idx, "faculty"))
                .build();
    }

    private String getCell(String[] row, Map<String, Integer> idx, String col) {
        Integer i = idx.get(col);
        if (i == null || i >= row.length) return "";
        return row[i] == null ? "" : row[i].trim();
    }

    private Map<String, Integer> buildHeaderIndex(String[] headers) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < headers.length; i++) {
            map.put(headers[i].trim().toLowerCase(), i);
        }
        return map;
    }

    private void validateHeaders(Map<String, Integer> idx) {
        List<String> missing = REQUIRED_HEADERS.stream()
                .filter(h -> !idx.containsKey(h)).toList();
        if (!missing.isEmpty()) {
            throw new ImportValidationException(
                    "В CSV отсутствуют обязательные заголовки: " + missing);
        }
    }

    private char detectSeparator(String path) {
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String line = br.readLine();
            if (line == null) return ';';
            long semicolons = line.chars().filter(c -> c == ';').count();
            long commas     = line.chars().filter(c -> c == ',').count();
            return semicolons >= commas ? ';' : ',';
        } catch (IOException e) {
            return ';';
        }
    }

    private String buildErrorMessage(List<ValidationError> errors) {
        StringBuilder sb = new StringBuilder("Обнаружены ошибки в CSV:\n");
        errors.forEach(e -> sb.append("  Строка ").append(e.line()).append(": ").append(e.msg()).append('\n'));
        return sb.toString();
    }

    record ValidationError(int line, String msg) {}
    public static class ImportValidationException extends RuntimeException {
        public ImportValidationException(String msg) { super(msg); }
    }
    static class RowValidationException extends RuntimeException {
        RowValidationException(String msg) { super(msg); }
    }
}