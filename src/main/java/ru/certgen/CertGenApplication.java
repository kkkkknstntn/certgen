package ru.certgen;

import javafx.application.Application;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication(scanBasePackages = "ru.certgen")
public class CertGenApplication {

    public static void main(String[] args) {
        Application.launch(JavaFxApp.class, args);
    }
}