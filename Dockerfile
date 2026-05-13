# ============================================================
# CertGen — Dockerfile
# Многоэтапная сборка: build → runtime
# ============================================================

# ── Этап 1: сборка Maven ────────────────────────────────────
FROM maven:3.9.6-eclipse-temurin-17 AS builder

ARG APP_VERSION=1.0.0
WORKDIR /build

# Сначала копируем только pom.xml для кэширования зависимостей
COPY pom.xml .
RUN mvn dependency:go-offline -q

# Теперь копируем исходники и собираем
COPY src ./src
RUN mvn package -DskipTests -q \
    && echo "Build complete: $(ls -lh target/*.jar)"


# ── Этап 2: runtime образ ───────────────────────────────────
FROM eclipse-temurin:17-jre-jammy AS runtime

LABEL maintainer="certgen-team"
LABEL version="${APP_VERSION}"
LABEL description="CertGen — Генератор грамот и сертификатов"

# Системные пакеты: LibreOffice (для конвертации DOCX→PDF) и Poppler (pdftoppm)
RUN apt-get update && apt-get install -y --no-install-recommends \
        libreoffice-writer   \
        libreoffice-calc     \
        poppler-utils        \
        fonts-liberation     \
        fonts-dejavu-core    \
        fontconfig           \
        locales              \
    && locale-gen ru_RU.UTF-8 \
    && update-locale LANG=ru_RU.UTF-8 \
    && apt-get clean \
    && rm -rf /var/lib/apt/lists/*

# Переменные окружения JVM и локали
ENV LANG=ru_RU.UTF-8 \
    LC_ALL=ru_RU.UTF-8 \
    TZ=Europe/Moscow \
    JAVA_OPTS="-Xms256m -Xmx1g -XX:+UseG1GC -Dfile.encoding=UTF-8 -Duser.timezone=Europe/Moscow"

# Создаём непривилегированного пользователя
RUN groupadd --gid 1001 certgen \
    && useradd  --uid 1001 --gid certgen --shell /bin/bash --create-home certgen

# Рабочая директория
WORKDIR /app

# Папки приложения
RUN mkdir -p /app/output /app/templates /app/logs/archive /app/config \
    && chown -R certgen:certgen /app

# Копируем jar из builder-этапа
COPY --from=builder --chown=certgen:certgen /build/target/certgen-*.jar /app/certgen.jar

# Конфигурация (может быть переопределена volume-mount)
COPY --chown=certgen:certgen src/main/resources/application.yaml /app/config/application.yaml
COPY --chown=certgen:certgen src/main/resources/logback.xml       /app/config/logback.xml

USER certgen

# Volumes для персистентных данных
VOLUME ["/app/output", "/app/templates", "/app/logs"]

# Запуск
ENTRYPOINT ["sh", "-c", \
    "java $JAVA_OPTS \
     -Dspring.config.location=file:/app/config/application.yaml \
     -Dlogback.configurationFile=/app/config/logback.xml \
     -jar /app/certgen.jar"]