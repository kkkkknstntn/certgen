package ru.certgen.repository;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.certgen.model.*;

import java.time.LocalDateTime;
import java.util.*;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findByStatusOrderByCreatedAtDesc(Event.EventStatus status);
    Optional<Event> findBySlug(String slug);
}