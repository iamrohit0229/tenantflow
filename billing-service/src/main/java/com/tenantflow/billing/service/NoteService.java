package com.tenantflow.billing.service;

import com.tenantflow.billing.dto.CreateNoteRequest;
import com.tenantflow.billing.dto.NoteResponse;
import com.tenantflow.billing.entity.Note;
import com.tenantflow.billing.exception.NoteNotFoundException;
import com.tenantflow.billing.repository.NoteRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service for Note CRUD operations.
 * All queries automatically use the tenant's schema via Hibernate multi-tenancy.
 */
@Service
public class NoteService {

    private final NoteRepository noteRepository;

    public NoteService(NoteRepository noteRepository) {
        this.noteRepository = noteRepository;
    }

    /**
     * Create a new note in the current tenant's schema.
     */
    public NoteResponse createNote(CreateNoteRequest request) {
        Note note = new Note(
                UUID.randomUUID(),
                request.getText(),
                Instant.now()
        );
        Note saved = noteRepository.save(note);
        return new NoteResponse(saved.getId(), saved.getText(), saved.getCreatedAt());
    }

    /**
     * List all notes in the current tenant's schema.
     */
    public List<NoteResponse> getAllNotes() {
        return noteRepository.findAll()
                .stream()
                .map(note -> new NoteResponse(note.getId(), note.getText(), note.getCreatedAt()))
                .toList();
    }

    /**
     * Get a note by ID from the current tenant's schema.
     */
    public NoteResponse getNoteById(UUID id) {
        Note note = noteRepository.findById(id)
                .orElseThrow(() -> new NoteNotFoundException("Note not found: " + id));
        return new NoteResponse(note.getId(), note.getText(), note.getCreatedAt());
    }
}
