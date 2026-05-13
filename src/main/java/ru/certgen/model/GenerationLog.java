package ru.certgen.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

// ══════════════════════════════════════════════
// GenerationLog
// ══════════════════════════════════════════════
@Entity
@Table(name = "generation_log", schema = "certgen")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class GenerationLog {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id")
    private Template template;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "participant_id")
    private Participant participant;

    @Enumerated(EnumType.STRING)
    @Column(name = "doc_type", nullable = false, length = 20)
    private Template.DocType docType;

    @Enumerated(EnumType.STRING)
    @Column(name = "output_format", nullable = false, length = 5)
    private OutputFormat outputFormat;

    @Column(name = "output_path", columnDefinition = "TEXT")
    private String outputPath;

    @Column(name = "file_name", length = 300)
    private String fileName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private GenStatus status;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(nullable = false)
    private int version = 1;

    @Column(name = "batch_id")
    private UUID batchId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "generated_by")
    private User generatedBy;

    @Column(name = "generated_at", nullable = false, updatable = false)
    private LocalDateTime generatedAt;

    @PrePersist
    void prePersist() { if (generatedAt == null) generatedAt = LocalDateTime.now(); }

    public enum OutputFormat { PDF, JPEG, DOCX, PNG }
    public enum GenStatus { SUCCESS, ERROR, SKIPPED }
}