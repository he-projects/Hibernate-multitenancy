package com.multitenancy.controller;

import com.multitenancy.model.Note;
import com.multitenancy.repository.NoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST endpoints for tenant-scoped note CRUD operations.
 */
@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
public class NoteController {

    private final NoteRepository noteRepository;

    /**
     * Returns all notes stored in the current tenant's database.
     *
     * @return list of notes for the resolved tenant
     */
    @GetMapping
    public List<Note> list() {
        return noteRepository.findAll();
    }

    /**
     * Creates a new note in the current tenant's database.
     *
     * @param body JSON payload with optional {@code title} and {@code content} fields
     * @return persisted note entity
     */
    @PostMapping
    public Note create(@RequestBody Map<String, String> body) {
        return noteRepository.save(Note.builder()
                .title(body.getOrDefault("title", "untitled"))
                .content(body.getOrDefault("content", ""))
                .build());
    }
}
