package ru.certgen.ui;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.stage.FileChooser;
import org.springframework.stereotype.Component;
import ru.certgen.model.Event;
import ru.certgen.model.Participant;
import ru.certgen.model.Template;
import ru.certgen.repository.EventRepository;
import ru.certgen.repository.TemplateRepository;
import ru.certgen.service.BatchGenerationService;

import java.io.File;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

@Component
public class MainController {

    private final BatchGenerationService batchService;
    private final EventRepository eventRepository;
    private final TemplateRepository templateRepository;

    public MainController(
            BatchGenerationService batchService,
            EventRepository eventRepository,
            TemplateRepository templateRepository
    ) {
        this.batchService = batchService;
        this.eventRepository = eventRepository;
        this.templateRepository = templateRepository;
    }

    // UI

    @FXML private TextField eventField;

    @FXML private ComboBox<Event> eventBox;
    @FXML private ComboBox<Template> templateBox;

    @FXML private ComboBox<Template.DocType> docTypeBox;

    @FXML private CheckBox usePlaceholdersBox;

    @FXML private ProgressBar progressBar;

    @FXML private Label progressLabel;
    @FXML private Label statusLabel;

    @FXML private Label templateNameLabel;
    @FXML private Label templateTypeLabel;
    @FXML private Label templateFormatLabel;

    // participants

    @FXML private TableView<Participant> participantTable;

    @FXML private TableColumn<Participant, String> fullNameCol;
    @FXML private TableColumn<Participant, String> universityCol;
    @FXML private TableColumn<Participant, String> cityCol;
    @FXML private TableColumn<Participant, String> facultyCol;

    // results

    @FXML private TableView<UiGenerationRow> table;

    @FXML private TableColumn<UiGenerationRow, String> fileNameCol;
    @FXML private TableColumn<UiGenerationRow, String> statusCol;
    @FXML private TableColumn<UiGenerationRow, String> pathCol;

    // data

    private final ObservableList<Participant> participantData =
            FXCollections.observableArrayList();

    private final ObservableList<UiGenerationRow> resultData =
            FXCollections.observableArrayList();

    // INIT

    @FXML
    public void initialize() {

        initDocTypes();

        initEventBox();
        initTemplateBox();

        initParticipantTable();
        initResultTable();

        loadEvents();
        loadTemplates();

        progressBar.setProgress(0);

        progressLabel.setText("0 / 0");
        statusLabel.setText("Готово");
    }

    // INIT HELPERS

    private void initDocTypes() {

        docTypeBox.setItems(
                FXCollections.observableArrayList(Template.DocType.values())
        );

        docTypeBox.getSelectionModel().selectFirst();
    }

    private void initEventBox() {

        eventBox.setCellFactory(cb -> new ListCell<>() {
            @Override
            protected void updateItem(Event item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.getName());
            }
        });

        eventBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Event item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.getName());
            }
        });
    }

    private void initTemplateBox() {

        templateBox.setCellFactory(cb -> new ListCell<>() {
            @Override
            protected void updateItem(Template item, boolean empty) {
                super.updateItem(item, empty);

                setText(empty || item == null
                        ? ""
                        : item.getName());
            }
        });

        templateBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Template item, boolean empty) {
                super.updateItem(item, empty);

                setText(empty || item == null
                        ? ""
                        : item.getName());
            }
        });

        templateBox.setOnAction(e -> updateTemplateInfo());
    }

    private void initParticipantTable() {

        participantTable.setEditable(true);

        fullNameCol.setEditable(true);
        universityCol.setEditable(true);
        cityCol.setEditable(true);
        facultyCol.setEditable(true);

        // =====================================================
        // ФИО
        // =====================================================

        fullNameCol.setCellValueFactory(cellData -> {

            Participant p = cellData.getValue();

            return new SimpleStringProperty(
                    p.getFullName()
            );
        });

        fullNameCol.setCellFactory(
                TextFieldTableCell.forTableColumn()
        );

        fullNameCol.setOnEditCommit(event -> {

            Participant p = event.getRowValue();

            String value = event.getNewValue();

            if (value == null || value.isBlank()) {
                return;
            }

            String[] parts = value.trim().split("\\s+");

            p.setLastName(
                    parts.length > 0 ? parts[0] : ""
            );

            p.setFirstName(
                    parts.length > 1 ? parts[1] : ""
            );

            p.setMiddleName(
                    parts.length > 2 ? parts[2] : ""
            );

            participantTable.getItems().set(
                    event.getTablePosition().getRow(),
                    p
            );
        });

        // =====================================================
        // УНИВЕРСИТЕТ
        // =====================================================

        universityCol.setCellValueFactory(cellData ->
                new SimpleStringProperty(
                        nullSafe(
                                cellData.getValue().getUniversity()
                        )
                )
        );

        universityCol.setCellFactory(
                TextFieldTableCell.forTableColumn()
        );

        universityCol.setOnEditCommit(event -> {

            Participant p = event.getRowValue();

            p.setUniversity(event.getNewValue());

            participantTable.getItems().set(
                    event.getTablePosition().getRow(),
                    p
            );
        });

        // =====================================================
        // ГОРОД
        // =====================================================

        cityCol.setCellValueFactory(cellData ->
                new SimpleStringProperty(
                        nullSafe(
                                cellData.getValue().getCity()
                        )
                )
        );

        cityCol.setCellFactory(
                TextFieldTableCell.forTableColumn()
        );

        cityCol.setOnEditCommit(event -> {

            Participant p = event.getRowValue();

            p.setCity(event.getNewValue());

            participantTable.getItems().set(
                    event.getTablePosition().getRow(),
                    p
            );
        });

        // =====================================================
        // ФАКУЛЬТЕТ
        // =====================================================

        facultyCol.setCellValueFactory(cellData ->
                new SimpleStringProperty(
                        nullSafe(
                                cellData.getValue().getFaculty()
                        )
                )
        );

        facultyCol.setCellFactory(
                TextFieldTableCell.forTableColumn()
        );

        facultyCol.setOnEditCommit(event -> {

            Participant p = event.getRowValue();

            p.setFaculty(event.getNewValue());

            participantTable.getItems().set(
                    event.getTablePosition().getRow(),
                    p
            );
        });

        participantTable.setItems(participantData);
    }

    private void initResultTable() {

        fileNameCol.setCellValueFactory(c ->
                c.getValue().fileNameProperty());

        statusCol.setCellValueFactory(c ->
                c.getValue().statusProperty());

        pathCol.setCellValueFactory(c ->
                c.getValue().pathProperty());

        table.setItems(resultData);
    }

    // LOAD

    @FXML
    public void onReloadEvents() {
        loadEvents();
    }

    private void loadEvents() {

        eventBox.setItems(
                FXCollections.observableArrayList(
                        eventRepository.findAll()
                )
        );

        if (!eventBox.getItems().isEmpty()) {
            eventBox.getSelectionModel().selectFirst();
        }
    }

    private void loadTemplates() {

        templateBox.setItems(
                FXCollections.observableArrayList(
                        templateRepository.findAll()
                )
        );

        if (!templateBox.getItems().isEmpty()) {
            templateBox.getSelectionModel().selectFirst();
            updateTemplateInfo();
        }
    }

    // CREATE EVENT

    @FXML
    public void onCreateEvent() {

        String name = eventField.getText();

        if (name == null || name.isBlank()) {
            showAlert(Alert.AlertType.WARNING,
                    "Ошибка",
                    "Введите название мероприятия");
            return;
        }

        Event event = new Event();

        event.setName(name);

        event.setSlug(
                name.toLowerCase()
                        .replace(" ", "_")
        );

        event = eventRepository.save(event);

        eventBox.getItems().add(event);

        eventBox.getSelectionModel().select(event);

        statusLabel.setText("Мероприятие создано");
    }

    // CREATE TEMPLATE

    @FXML
    public void onCreateTemplate() {

        Event event = eventBox.getValue();

        if (event == null) {

            showAlert(Alert.AlertType.WARNING,
                    "Ошибка",
                    "Выберите мероприятие");

            return;
        }

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Выберите шаблон");

        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter(
                        "Документы",
                        "*.pdf",
                        "*.png",
                        "*.jpg",
                        "*.jpeg",
                        "*.docx"
                )
        );

        File file = chooser.showOpenDialog(null);

        if (file == null) {
            return;
        }

        Template template = new Template();

        template.setEvent(event);

        template.setName(file.getName());

        template.setDocType(docTypeBox.getValue());

        template.setFileFormat(
                detectFormat(file.getName())
        );

        template.setFilePath(file.getAbsolutePath());

        template = templateRepository.save(template);

        templateBox.getItems().add(template);

        templateBox.getSelectionModel().select(template);

        updateTemplateInfo();

        statusLabel.setText("Шаблон добавлен");
    }

    // GENERATE

    @FXML
    public void onStart() {

        if (participantData.isEmpty()) {

            showAlert(Alert.AlertType.WARNING,
                    "Ошибка",
                    "Добавьте участников");

            return;
        }

        Event event = eventBox.getValue();

        Template template = templateBox.getValue();

        if (event == null || template == null) {

            showAlert(Alert.AlertType.WARNING,
                    "Ошибка",
                    "Выберите мероприятие и шаблон");

            return;
        }

        resultData.clear();

        progressBar.setProgress(0);

        progressLabel.setText(
                "0 / " + participantData.size()
        );

        statusLabel.setText("Генерация...");

        CompletableFuture.runAsync(() -> {

            try {

                var report = batchService.generateBatch(
                        event,
                        template,
                        participantData,
                        createProgressCallback(),
                        usePlaceholdersBox.isSelected()
                );

                Platform.runLater(() -> {

                    report.results().forEach(r -> {

                        resultData.add(
                                new UiGenerationRow(
                                        r.participant(),
                                        r.success() ? "OK" : "ERROR",
                                        null,
                                        r.error()
                                )
                        );
                    });

                    statusLabel.setText(
                            "Готово. Успешно: "
                                    + report.successCount()
                                    + ", ошибок: "
                                    + report.errorCount()
                    );
                });

            } catch (Exception e) {

                Platform.runLater(() -> {

                    statusLabel.setText("Ошибка");

                    showAlert(
                            Alert.AlertType.ERROR,
                            "Ошибка генерации",
                            e.getMessage()
                    );
                });
            }
        });
    }

    // PARTICIPANTS

    @FXML
    public void onAddParticipant() {

        Participant p = new Participant();

        p.setLastName("Иванов");
        p.setFirstName("Иван");
        p.setMiddleName("Иванович");

        p.setUniversity("МГУ");
        p.setCity("Москва");
        p.setFaculty("ФИТ");

        participantData.add(p);

        statusLabel.setText("Участник добавлен");
    }

    @FXML
    public void onRemoveParticipant() {

        Participant selected =
                participantTable.getSelectionModel().getSelectedItem();

        if (selected != null) {

            participantData.remove(selected);

            statusLabel.setText("Участник удален");
        }
    }

    @FXML
    public void onClear() {

        participantData.clear();

        resultData.clear();

        progressBar.setProgress(0);

        progressLabel.setText("0 / 0");

        statusLabel.setText("Очищено");
    }

    // HELPERS

    private void updateTemplateInfo() {

        Template t = templateBox.getValue();

        if (t == null) {

            templateNameLabel.setText("Имя: —");
            templateTypeLabel.setText("Тип: —");
            templateFormatLabel.setText("Формат: —");

            return;
        }

        templateNameLabel.setText("Имя: " + t.getName());
        templateTypeLabel.setText("Тип: " + t.getDocType());
        templateFormatLabel.setText("Формат: " + t.getFileFormat());
    }

    private Template.TemplateFormat detectFormat(String fileName) {

        String lower = fileName.toLowerCase();

        if (lower.endsWith(".pdf")) {
            return Template.TemplateFormat.PDF;
        }

        if (lower.endsWith(".png")) {
            return Template.TemplateFormat.PNG;
        }

        if (lower.endsWith(".jpg")
                || lower.endsWith(".jpeg")) {
            return Template.TemplateFormat.JPEG;
        }

        if (lower.endsWith(".docx")) {
            return Template.TemplateFormat.DOCX;
        }

        throw new IllegalArgumentException(
                "Unsupported template format: " + fileName
        );
    }

    private BiConsumer<Integer, Integer> createProgressCallback() {

        return (done, total) -> Platform.runLater(() -> {

            double progress =
                    total == 0
                            ? 0
                            : (double) done / total;

            progressBar.setProgress(progress);

            progressLabel.setText(done + " / " + total);
        });
    }

    private void showAlert(
            Alert.AlertType type,
            String title,
            String text
    ) {

        Alert alert = new Alert(type);

        alert.setTitle(title);

        alert.setHeaderText(null);

        alert.setContentText(text);

        alert.showAndWait();
    }

    private String nullSafe(String s) {
        return s == null ? "" : s;
    }
}