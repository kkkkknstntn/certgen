package ru.certgen.service;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import ru.certgen.model.Participant;

import java.io.FileInputStream;
import java.util.*;

@org.springframework.stereotype.Service
class XlsxImportService {

    private static final org.slf4j.Logger log =
            org.slf4j.LoggerFactory.getLogger(XlsxImportService.class);

    public List<Participant> importParticipants(String xlsxPath, int sheetIndex) {
        log.info("Parsing XLSX: {} sheet={}", xlsxPath, sheetIndex);

        try (FileInputStream fis = new FileInputStream(xlsxPath);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(sheetIndex);
            if (sheet == null) {
                throw new CsvImportService.ImportValidationException(
                        "Лист с индексом " + sheetIndex + " не найден");
            }

            Iterator<Row> rowIter = sheet.iterator();
            if (!rowIter.hasNext()) {
                throw new CsvImportService.ImportValidationException("Лист пустой");
            }

            // Заголовки
            Row headerRow = rowIter.next();
            Map<String, Integer> colIdx = new LinkedHashMap<>();
            for (Cell cell : headerRow) {
                colIdx.put(cell.getStringCellValue().trim().toLowerCase(), cell.getColumnIndex());
            }

            List<Participant> participants = new ArrayList<>();
            int rowNum = 2;

            while (rowIter.hasNext()) {
                Row row = rowIter.next();
                String lastName  = getCellStr(row, colIdx, "last_name");
                String firstName = getCellStr(row, colIdx, "first_name");

                if (lastName.isBlank() && firstName.isBlank()) continue; // пустая строка

                participants.add(Participant.builder()
                        .lastName(lastName.trim())
                        .firstName(firstName.trim())
                        .middleName(getCellStr(row, colIdx, "middle_name"))
                        .university(getCellStr(row, colIdx, "university"))
                        .city(getCellStr(row, colIdx, "city"))
                        .faculty(getCellStr(row, colIdx, "faculty"))
                        .build());
                rowNum++;
            }

            log.info("XLSX imported: {} participants", participants.size());
            return participants;

        } catch (CsvImportService.ImportValidationException e) {
            throw e;
        } catch (Exception e) {
            throw new CsvImportService.ImportValidationException(
                    "Ошибка чтения XLSX: " + e.getMessage());
        }
    }

    private String getCellStr(Row row, Map<String, Integer> idx, String col) {
        Integer i = idx.get(col);
        if (i == null) return "";
        Cell cell = row.getCell(i);
        if (cell == null) return "";
        return switch (cell.getCellType()) {
            case STRING  -> cell.getStringCellValue();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            default      -> "";
        };
    }
}