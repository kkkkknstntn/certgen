package ru.certgen.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

// ══════════════════════════════════════════════
// Template
// ══════════════════════════════════════════════
@Entity
@Table(name = "templates", schema = "certgen")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Template {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id")
    private Event event;

    @Column(nullable = false, length = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "doc_type", nullable = false, length = 20)
    private DocType docType;

    @Enumerated(EnumType.STRING)
    @Column(name = "file_format", nullable = false, length = 10)
    private TemplateFormat fileFormat;

    @Column(name = "file_path", nullable = false, columnDefinition = "TEXT")
    private String filePath;

    @Column(name = "file_size_bytes")
    private Long fileSizeBytes;

    @Column(nullable = false)
    private int version = 1;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "has_placeholders", nullable = false)
    private boolean hasPlaceholders = false;

    @Column(name = "placeholder_map", columnDefinition = "TEXT")
    private String placeholderMap;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by")
    private User uploadedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void prePersist() { createdAt = updatedAt = LocalDateTime.now(); }

    @PreUpdate
    void preUpdate() { updatedAt = LocalDateTime.now(); }

    @Getter
    public enum DocType {
        GRAMOTA("Грамота"),
        SERTIFIKAT("Сертификат участника"),
        DIPLOM("Диплом");

        private final String displayName;
        DocType(String displayName) { this.displayName = displayName; }
    }

    public enum TemplateFormat { PDF, PNG, JPEG, DOCX }
}