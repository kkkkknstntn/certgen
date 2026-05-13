package ru.certgen.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class UiGenerationRow {

    private final StringProperty fileName = new SimpleStringProperty();
    private final StringProperty status = new SimpleStringProperty();
    private final StringProperty path = new SimpleStringProperty();

    public UiGenerationRow(String fileName, String status, String path, String errorMessage) {
        this.fileName.set(fileName);
        this.status.set(status);
        this.path.set(path);
    }

    public StringProperty fileNameProperty() { return fileName; }
    public StringProperty statusProperty() { return status; }
    public StringProperty pathProperty() { return path; }
}