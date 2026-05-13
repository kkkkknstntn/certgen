package ru.certgen.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Настройки приложения в виде key-value пар.
 * Хранятся в таблице certgen.app_settings.
 *
 * Примеры ключей:
 *   output.root.path              → ./output
 *   template.placeholder.fullname → {{ФИО}}
 *   batch.thread.pool.size        → 4
 */
@Entity
@Table(name = "app_settings", schema = "certgen")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class AppSetting {

    @Id
    @Column(name = "key", length = 100, nullable = false, updatable = false)
    private String key;

    @Column(name = "value", nullable = false, columnDefinition = "TEXT")
    private String value;

    @Column(name = "description", length = 300)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private User updatedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void prePersist() {
        createdAt = updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /** Удобный фабричный метод для создания настройки без пользователя */
    public static AppSetting of(String key, String value, String description) {
        return AppSetting.builder()
                .key(key)
                .value(value)
                .description(description)
                .build();
    }
}