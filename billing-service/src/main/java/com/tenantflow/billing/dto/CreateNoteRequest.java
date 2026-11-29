package com.tenantflow.billing.dto;

import jakarta.validation.constraints.NotBlank;

public class CreateNoteRequest {
    @NotBlank(message = "text cannot be blank")
    private String text;

    public CreateNoteRequest() {}

    public CreateNoteRequest(String text) {
        this.text = text;
    }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
}
