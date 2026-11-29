package com.tenantflow.billing.controller;

import com.tenantflow.billing.dto.ApiResponse;
import com.tenantflow.billing.dto.CreateNoteRequest;
import com.tenantflow.billing.dto.NoteResponse;
import com.tenantflow.billing.service.NoteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Notes API endpoint.
 * All operations scoped to the current tenant's schema.
 */
@RestController
@RequestMapping("/api/billing/notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<NoteResponse>> createNote(
            @Valid @RequestBody CreateNoteRequest request) {
        NoteResponse note = noteService.createNote(request);
        ApiResponse<NoteResponse> response = new ApiResponse<>(
                HttpStatus.CREATED.value(),
                "Note created successfully",
                note
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<NoteResponse>>> getAllNotes() {
        List<NoteResponse> notes = noteService.getAllNotes();
        ApiResponse<List<NoteResponse>> response = new ApiResponse<>(
                HttpStatus.OK.value(),
                "Notes fetched successfully",
                notes
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<NoteResponse>> getNoteById(@PathVariable UUID id) {
        NoteResponse note = noteService.getNoteById(id);
        ApiResponse<NoteResponse> response = new ApiResponse<>(
                HttpStatus.OK.value(),
                "Note fetched successfully",
                note
        );
        return ResponseEntity.ok(response);
    }
}
