package ru.certgen.repository;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.certgen.model.*;

import java.time.LocalDateTime;
import java.util.*;

@Repository
public interface ParticipantRepository extends JpaRepository<Participant, Long> {
    Optional<Participant> findByLastNameAndFirstNameAndMiddleNameAndUniversity(
            String lastName, String firstName, String middleName, String university);

    @Query("SELECT p FROM Participant p WHERE " +
            "LOWER(p.lastName) LIKE LOWER(CONCAT('%',:term,'%')) OR " +
            "LOWER(p.firstName) LIKE LOWER(CONCAT('%',:term,'%'))")
    List<Participant> search(@Param("term") String term);
}