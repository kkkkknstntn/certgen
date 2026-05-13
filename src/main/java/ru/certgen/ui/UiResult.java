package ru.certgen.ui;

public class UiResult {
    private String participant;
    private String status;
    private String file;

    public UiResult(String participant, String status, String file) {
        this.participant = participant;
        this.status = status;
        this.file = file;
    }

    public String getParticipant() { return participant; }
    public String getStatus() { return status; }
    public String getFile() { return file; }
}