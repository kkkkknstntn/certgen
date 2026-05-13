package ru.certgen.ui;

import ru.certgen.model.*;

import java.util.List;

import static ru.certgen.model.Template.TemplateFormat.DOCX;

public class DemoData {

    public static List<Participant> participants() {
        return List.of(
                Participant.builder().firstName("Ivan").lastName("Ivanov").build(),
                Participant.builder().firstName("Anna").lastName("Smirnova").build(),
                Participant.builder().firstName("Petr").lastName("Petrov").build()
        );
    }

    public static Event event() {
        return Event.builder()
                .name("Java Conference 2026")
                .slug("java-conf-2026")
                .build();
    }

    public static Template template() {
        Template t = new Template();
        t.setFilePath("templates/cert.docx");
        t.setFileFormat(DOCX);
        return t;
    }

    public static User user() {
        return User.builder()
                .fullName("Admin User")
                .build();
    }
}