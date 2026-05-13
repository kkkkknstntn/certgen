# CertGen — Генератор грамот и сертификатов

## Быстрый старт

### Предварительные требования

| Инструмент     | Версия   | Назначение                        |
|----------------|----------|-----------------------------------|
| Docker         | 24+      | Запуск контейнеров                |
| Docker Compose | 2.20+    | Оркестрация сервисов              |
| JDK            | 17+      | Только для локальной сборки       |
| Maven          | 3.9+     | Только для локальной сборки       |
| LibreOffice    | 7+       | Конвертация DOCX→PDF (вне Docker) |

---

### 1. Клонирование и настройка

```bash
git clone https://github.com/your-org/certgen.git
cd certgen

# Создать файл с переменными окружения
cp .env.example .env
# Отредактировать .env: изменить пароли и пути
nano .env
```

---

### 2. Запуск через Docker Compose

```bash
# Запустить PostgreSQL + Flyway-миграции + приложение
docker compose up -d

# Проверить статус
docker compose ps

# Просмотр логов приложения
docker compose logs -f certgen-app

# Просмотр логов PostgreSQL
docker compose logs -f postgres
```

**Запуск с pgAdmin (веб-интерфейс БД):**

```bash
docker compose --profile tools up -d
# Открыть: http://localhost:5050
# Email: admin@certgen.local  Password: admin
```

---

### 3. Локальная разработка (без Docker)

```bash
# Запустить только PostgreSQL
docker compose up -d postgres

# Собрать проект
mvn clean package -DskipTests

# Запустить с профилем dev
java -Dspring.profiles.active=dev \
     -jar target/certgen-1.0.0.jar
```

---

### 4. Профили Spring

| Профиль | Назначение                         | Активация                              |
|---------|------------------------------------|----------------------------------------|
| `dev`   | Разработка, SQL-логи включены      | `-Dspring.profiles.active=dev`         |
| `prod`  | Production, минимальные логи        | `-Dspring.profiles.active=prod`        |
| `test`  | Тесты, H2 in-memory                | Автоматически через Maven Surefire     |

---

### 5. Управление контейнерами

```bash
# Остановить без удаления данных
docker compose stop

# Остановить и удалить контейнеры (данные сохраняются в volumes)
docker compose down

# Полный сброс включая данные БД и файлы
docker compose down -v

# Пересобрать образ приложения после изменений кода
docker compose build certgen-app
docker compose up -d certgen-app

# Выполнить Flyway-миграции вручную
docker compose run --rm flyway
```

---

### 6. Структура volumes

| Volume               | Путь внутри контейнера | Содержимое                    |
|----------------------|------------------------|-------------------------------|
| `postgres-data`      | `/var/lib/postgresql`  | Данные PostgreSQL             |
| `certgen-output`     | `/app/output`          | Сгенерированные документы     |
| `certgen-templates`  | `/app/templates`       | Загруженные шаблоны           |
| `certgen-logs`       | `/app/logs`            | Файлы журналов                |

Найти путь volume на хосте:

```bash
docker volume inspect certgen_certgen-output
```

---

### 7. Переменные окружения (`.env`)

| Переменная               | По умолчанию         | Описание                          |
|--------------------------|----------------------|-----------------------------------|
| `POSTGRES_DB`            | `certgen_db`         | Имя базы данных                   |
| `POSTGRES_USER`          | `certgen`            | Пользователь БД                   |
| `POSTGRES_PASSWORD`      | `certgen_secret`     | Пароль БД (**обязательно сменить**) |
| `POSTGRES_PORT`          | `5432`               | Порт PostgreSQL на хосте          |
| `DB_POOL_SIZE`           | `10`                 | Размер пула соединений HikariCP   |
| `BATCH_THREAD_POOL_SIZE` | `4`                  | Потоки для пакетной генерации     |
| `PDF_DPI`                | `150`                | DPI для конвертации PDF→PNG       |
| `LOG_RETENTION_DAYS`     | `90`                 | Хранение лог-файлов (дней)        |
| `LOG_LEVEL_ROOT`         | `INFO`               | Уровень логирования root          |
| `LOG_LEVEL_APP`          | `DEBUG`              | Уровень логирования ru.certgen    |
| `APP_VERSION`            | `1.0.0`              | Версия (тег Docker-образа)        |

---

### 8. Запуск тестов

```bash
# Unit-тесты (H2 in-memory, без Docker)
mvn test

# Тесты с покрытием
mvn verify jacoco:report
open target/site/jacoco/index.html

# Интеграционные тесты (требуют запущенный PostgreSQL)
mvn verify -Pintegration-tests
```

---

### 9. Типовые проблемы

**Ошибка: `LibreOffice not found`**

```bash
# Внутри контейнера LibreOffice установлен автоматически.
# Для локального запуска установите:
# Ubuntu/Debian:
sudo apt install libreoffice-writer

# macOS:
brew install --cask libreoffice

# Или укажите путь явно:
LIBREOFFICE_PATH=/opt/libreoffice7.6/program/soffice
```

**Ошибка: `Connection refused` к PostgreSQL**

```bash
# Убедитесь, что контейнер запущен и прошёл healthcheck
docker compose ps
docker compose logs postgres | tail -20
```

**Ошибка: `Flyway migration failed`**

```bash
# Посмотреть детали
docker compose logs flyway

# Применить миграции заново вручную
docker compose run --rm flyway repair
docker compose run --rm flyway migrate
```

---

### 10. Архитектура сервисов

```
┌─────────────────────────────────────────────┐
│              Docker Network: certgen-net     │
│                                              │
│  ┌──────────────┐    ┌─────────────────────┐│
│  │   postgres   │◄───│    certgen-app      ││
│  │ :5432        │    │  Java 17 + JavaFX   ││
│  └──────────────┘    │  Spring + Hibernate ││
│         ▲            │  LibreOffice        ││
│  ┌──────┴───────┐    └─────────────────────┘│
│  │    flyway    │    (одноразовый контейнер) │
│  │  (миграции)  │                            │
│  └──────────────┘                            │
│                                              │
│  ┌──────────────┐  (профиль tools)           │
│  │   pgadmin    │                            │
│  │ :5050        │                            │
│  └──────────────┘                            │
└─────────────────────────────────────────────┘
```