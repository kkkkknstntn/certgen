package ru.certgen.service;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.certgen.model.*;
import ru.certgen.repository.BatchJobRepository;
import ru.certgen.repository.EventRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;

/**
 * Batch generation service.
 *
 * Логика:
 * - получает шаблон
 * - получает список участников
 * - строит map плейсхолдеров
 * - вызывает UniversalCertificateRenderer
 * - сохраняет документы
 * - обновляет прогресс
 */
@Service
@RequiredArgsConstructor
public class BatchGenerationService {

    private static final Logger log =
            LoggerFactory.getLogger(BatchGenerationService.class);

    private static final int MAX_PARTICIPANTS = 10_000;

    private static final DateTimeFormatter FILE_DATE_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final DateTimeFormatter DOC_DATE_FMT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final UniversalCertificateRenderer renderer;

    private final AppSettingsService settings;

    private final BatchJobRepository batchJobRepo;

    private final CsvImportService csvImportService;

    private final XlsxImportService xlsxImportService;

    private final EventRepository eventRepository;

    // =========================================================
    // MAIN
    // =========================================================

    public BatchReport generateBatch(
            Event event,
            Template template,
            List<Participant> participants,
            BiConsumer<Integer, Integer> progressCallback,
            boolean usePlaceholders
    ) {

        Objects.requireNonNull(event, "event is null");
        Objects.requireNonNull(template, "template is null");
        Objects.requireNonNull(participants, "participants is null");

        if (participants.isEmpty()) {

            throw new IllegalArgumentException(
                    "Participants list is empty"
            );
        }

        if (participants.size() > MAX_PARTICIPANTS) {

            throw new IllegalArgumentException(
                    "Too many participants: " + participants.size()
            );
        }

        UUID batchId = UUID.randomUUID();

        int total = participants.size();

        log.info(
                "Starting batch generation: batchId={}, total={}, template={}",
                batchId,
                total,
                template.getName()
        );

        BatchJob batchJob =
                createBatchJob(batchId, event, template, total);

        int threadCount = Integer.parseInt(
                settings.get("batch.thread.pool.size", "4")
        );

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        AtomicInteger successCount =
                new AtomicInteger();

        AtomicInteger errorCount =
                new AtomicInteger();

        AtomicInteger processed =
                new AtomicInteger();

        List<ResultItem> results =
                Collections.synchronizedList(new ArrayList<>());

        List<Future<?>> futures =
                new ArrayList<>();

        try {

            for (Participant participant : participants) {

                futures.add(

                        executor.submit(() -> {

                            try {

                                Path generatedFile =
                                        generateSingle(
                                                event,
                                                template,
                                                participant,
                                                usePlaceholders
                                        );

                                successCount.incrementAndGet();

                                results.add(
                                        ResultItem.success(
                                                participant.getFullName(),
                                                generatedFile.toString()
                                        )
                                );

                            } catch (Exception e) {

                                errorCount.incrementAndGet();

                                log.error(
                                        "Generation failed for participant={}",
                                        participant.getFullName(),
                                        e
                                );

                                results.add(
                                        ResultItem.error(
                                                participant.getFullName(),
                                                e.getMessage()
                                        )
                                );

                            } finally {

                                int done =
                                        processed.incrementAndGet();

                                if (progressCallback != null) {

                                    progressCallback.accept(
                                            done,
                                            total
                                    );
                                }
                            }
                        })
                );
            }

            for (Future<?> future : futures) {
                future.get();
            }

        } catch (Exception e) {

            throw new RuntimeException(
                    "Batch generation failed",
                    e
            );

        } finally {

            executor.shutdown();
        }

        updateBatchJob(
                batchJob,
                successCount.get(),
                errorCount.get()
        );

        log.info(
                "Batch completed: success={}, errors={}",
                successCount.get(),
                errorCount.get()
        );

        return new BatchReport(
                batchId,
                total,
                successCount.get(),
                errorCount.get(),
                results
        );
    }

    // =========================================================
    // SINGLE GENERATION
    // =========================================================

    private Path generateSingle(
            Event event,
            Template template,
            Participant participant,
            boolean usePlaceholders
    ) throws Exception {

        String ext =
                getExtension(template.getFilePath());

        String fileName =
                buildFileName(
                        participant,
                        ext
                );

        Path outputDir =
                ensureOutputDir(event);

        Path outputFile =
                outputDir.resolve(fileName);

        Map<String, String> data =
                buildData(event, participant);

        renderer.render(
                Path.of(template.getFilePath()),
                outputFile,
                data,
                usePlaceholders
        );

        log.info(
                "Generated: {}",
                outputFile
        );
        return outputFile;
    }

    // =========================================================
    // CSV
    // =========================================================

    public BatchReport generateFromCsv(
            Event event,
            Template template,
            String csvPath,
            BiConsumer<Integer, Integer> progressCallback
    ) {

        List<Participant> participants =
                csvImportService.importParticipants(csvPath);

        return generateBatch(
                event,
                template,
                participants,
                progressCallback,
                false
        );
    }

    // =========================================================
    // XLSX
    // =========================================================

    public BatchReport generateFromXlsx(
            Event event,
            Template template,
            String xlsxPath,
            int sheetIndex,
            BiConsumer<Integer, Integer> progressCallback
    ) {

        List<Participant> participants =
                xlsxImportService.importParticipants(
                        xlsxPath,
                        sheetIndex
                );

        return generateBatch(
                event,
                template,
                participants,
                progressCallback,
                false
        );
    }

    // =========================================================
    // BUILD DATA
    // =========================================================

    /**
     * КРИТИЧЕСКИ ВАЖНО:
     *
     * Здесь строится map плейсхолдеров.
     *
     * Именно эти данные используются:
     * - PDF
     * - PNG
     * - JPEG
     * - DOCX placeholders
     *
     * Формат:
     *
     * {{ФИО}} -> Иванов Иван Иванович
     */
    private Map<String, String> buildData(
            Event event,
            Participant participant
    ) {

        Map<String, String> map =
                new LinkedHashMap<>();

        String fullName =
                safe(participant.getFullName());

        String eventName =
                safe(event.getName());

        String university =
                safe(participant.getUniversity());

        String city =
                safe(participant.getCity());

        String faculty =
                safe(participant.getFaculty());

        String date =
                LocalDate.now().format(DOC_DATE_FMT);

        log.info("=== BUILD DATA ===");

        log.info("FULL NAME = {}", fullName);
        log.info("EVENT = {}", eventName);
        log.info("UNIVERSITY = {}", university);
        log.info("CITY = {}", city);
        log.info("FACULTY = {}", faculty);
        log.info("DATE = {}", date);

        map.put("{{ФИО}}", fullName);

        map.put("{{МЕРОПРИЯТИЕ}}", eventName);

        map.put("{{УНИВЕРСИТЕТ}}", university);

        map.put("{{ГОРОД}}", city);

        map.put("{{ФАКУЛЬТЕТ}}", faculty);

        map.put("{{ДАТА}}", date);

        log.info("PLACEHOLDER MAP = {}", map);

        return map;
    }

    // =========================================================
    // HELPERS
    // =========================================================

    private String safe(String value) {

        return value == null
                ? ""
                : value.trim();
    }

    private String getExtension(String path) {

        if (path == null || path.isBlank()) {
            return "pdf";
        }

        String lower =
                path.toLowerCase();

        int idx =
                lower.lastIndexOf(".");

        if (idx == -1) {
            return "pdf";
        }

        return lower.substring(idx + 1);
    }

    private String buildFileName(
            Participant participant,
            String extension
    ) {

        String fullName =
                safe(participant.getFullName());

        if (fullName.isBlank()) {
            fullName = "participant";
        }

        String normalized =
                fullName.replaceAll(
                        "[^а-яА-Яa-zA-Z0-9]",
                        "_"
                );

        return normalized
                + "_"
                + LocalDate.now().format(FILE_DATE_FMT)
                + "."
                + extension;
    }

    private Path ensureOutputDir(
            Event event
    ) throws Exception {

        String root =
                settings.get(
                        "output.root.path",
                        "./output"
                );

        Path dir =
                Path.of(root)
                        .resolve(event.getSlug());

        Files.createDirectories(dir);

        return dir;
    }

    // =========================================================
    // BATCH JOB
    // =========================================================

    private BatchJob createBatchJob(
            UUID id,
            Event event,
            Template template,
            int total
    ) {

        BatchJob job =
                new BatchJob();

        job.setId(id);

        job.setEvent(
                eventRepository.save(event)
        );

        job.setTemplate(template);

        // формат больше не выбирается вручную
        // используем формат шаблона

        job.setOutputFormat(
                resolveOutputFormat(template)
        );

        job.setTotalCount(total);

        job.setSuccessCount(0);

        job.setErrorCount(0);

        job.setSkippedCount(0);

        job.setStatus("RUNNING");

        job.setStartedAt(LocalDateTime.now());

        return batchJobRepo.save(job);
    }

    private void updateBatchJob(
            BatchJob job,
            int success,
            int errors
    ) {

        job.setSuccessCount(success);

        job.setErrorCount(errors);

        job.setFinishedAt(LocalDateTime.now());

        job.setStatus(
                errors == 0
                        ? "DONE"
                        : "DONE_WITH_ERRORS"
        );

        batchJobRepo.save(job);
    }

    private GenerationLog.OutputFormat resolveOutputFormat(
            Template template
    ) {

        String ext =
                getExtension(template.getFilePath());

        return switch (ext.toLowerCase()) {

            case "pdf" ->
                    GenerationLog.OutputFormat.PDF;

            case "png" ->
                    GenerationLog.OutputFormat.PNG;

            case "jpg", "jpeg" ->
                    GenerationLog.OutputFormat.JPEG;

            case "docx" ->
                    GenerationLog.OutputFormat.DOCX;

            default ->
                    GenerationLog.OutputFormat.PDF;
        };
    }

    // =========================================================
    // DTO
    // =========================================================

    public record BatchReport(

            UUID batchId,

            int total,

            int successCount,

            int errorCount,

            List<ResultItem> results

    ) {}

    public record ResultItem(

            boolean success,

            String participant,

            String path,

            String error

    ) {

        public static ResultItem success(
                String participant,
                String path
        ) {

            return new ResultItem(
                    true,
                    participant,
                    path,
                    null
            );
        }

        public static ResultItem error(
                String participant,
                String error
        ) {

            return new ResultItem(
                    false,
                    participant,
                    null,
                    error
            );
        }
    }
}