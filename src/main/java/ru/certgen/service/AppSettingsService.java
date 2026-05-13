package ru.certgen.service;

import jakarta.persistence.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.certgen.model.AppSetting;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AppSettingsService {

    @PersistenceContext
    private EntityManager em;

    public String get(String key, String defaultValue) {
        try {
            String value = em.createQuery(
                            "SELECT a.value FROM AppSetting a WHERE a.key = :key", String.class)
                    .setParameter("key", key)
                    .getSingleResult();
            return value != null ? value : defaultValue;
        } catch (NoResultException e) {
            return defaultValue;
        }
    }

    @Transactional
    public void set(String key, String value) {
        int updated = em.createQuery(
                        "UPDATE AppSetting a SET a.value = :val WHERE a.key = :key")
                .setParameter("val", value)
                .setParameter("key", key)
                .executeUpdate();
        if (updated == 0) {
            AppSetting setting = new AppSetting();
            setting.setKey(key);
            setting.setValue(value);
            em.persist(setting);
        }
    }
}