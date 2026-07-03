package com.multitenancy.controller;

import com.multitenancy.model.Note;
import com.multitenancy.repository.NoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
public class NoteController {

    private final NoteRepository noteRepository;

    @GetMapping
    public List<Note> list() {
        return noteRepository.findAll();
    }

    @PostMapping
    public Note create(@RequestBody Map<String, String> body) {
        return noteRepository.save(Note.builder()
                .title(body.getOrDefault("title", "untitled"))
                .content(body.getOrDefault("content", ""))
                .build());
    }
}
