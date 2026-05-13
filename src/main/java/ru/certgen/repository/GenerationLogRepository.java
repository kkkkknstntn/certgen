package ru.certgen.repository;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.certgen.model.*;

import java.time.LocalDateTime;
import java.util.*;

@Repository
public interface GenerationLogRepository extends JpaRepository<GenerationLog, Long> {

    List<GenerationLog> findByEventOrderByGeneratedAtDesc(Event event);

    List<GenerationLog> findByParticipantOrderByGeneratedAtDesc(Participant participant);

    @Query("SELECT COUNT(g) FROM GenerationLog g WHERE g.event = :event AND g.participant = :participant")
    int countByEventAndParticipant(@Param("event") Event event, @Param("participant") Participant participant);

    @Query("SELECT g FROM GenerationLog g WHERE g.event = :event " +
            "AND (:status IS NULL OR g.status = :status) " +
            "AND g.generatedAt BETWEEN :from AND :to " +
            "ORDER BY g.generatedAt DESC")
    List<GenerationLog> findFiltered(
            @Param("event") Event event,
            @Param("status") GenerationLog.GenStatus status,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);
}

