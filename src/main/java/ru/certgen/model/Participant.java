package ru.certgen.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "participants", schema = "certgen",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_participant_name",
                columnNames = {"last_name", "first_name", "middle_name", "university"}
        )
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Participant {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "last_name", nullable = false, length = 60)
    private String lastName;

    @Column(name = "first_name", nullable = false, length = 60)
    private String firstName;

    @Column(name = "middle_name", length = 60)
    private String middleName;

    @Column(length = 200)
    private String university;

    @Column(length = 100)
    private String city;

    @Column(length = 200)
    private String faculty;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void prePersist() { createdAt = updatedAt = LocalDateTime.now(); }

    @PreUpdate
    void preUpdate() { updatedAt = LocalDateTime.now(); }

    /** Полное имя для отображения */
    public String getFullName() {
        StringBuilder sb = new StringBuilder(lastName).append(' ').append(firstName);
        if (middleName != null && !middleName.isBlank()) sb.append(' ').append(middleName);
        return sb.toString();
    }

    /** Фамилия + Имя для маски имени файла */
    public String getShortName() {
        return lastName + "_" + firstName;
    }
}