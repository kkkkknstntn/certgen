package ru.certgen.repository;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.certgen.model.*;

import java.time.LocalDateTime;
import java.util.*;

@Repository
public interface TemplateRepository extends JpaRepository<Template, Long> {
    List<Template> findByEventAndActiveTrue(Event event);
    List<Template> findByEventAndDocTypeAndActiveTrue(Event event, Template.DocType docType);
}