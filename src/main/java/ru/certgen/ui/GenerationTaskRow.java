package ru.certgen.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import ru.certgen.model.Participant;

public class GenerationTaskRow {

    private final Participant participant;

    private final StringProperty fullName;
    private final StringProperty university;
    private final StringProperty city;
    private final StringProperty status;

    public GenerationTaskRow(Participant participant) {

        this.participant = participant;

        this.fullName =
                new SimpleStringProperty(participant.getFullName());

        this.university =
                new SimpleStringProperty(participant.getUniversity());

        this.city =
                new SimpleStringProperty(participant.getCity());

        this.status =
                new SimpleStringProperty("WAITING");
    }

    public Participant getParticipant() {
        return participant;
    }

    public StringProperty fullNameProperty() {
        return fullName;
    }

    public StringProperty universityProperty() {
        return university;
    }

    public StringProperty cityProperty() {
        return city;
    }

    public StringProperty statusProperty() {
        return status;
    }

    public void setStatus(String s) {
        status.set(s);
    }
}