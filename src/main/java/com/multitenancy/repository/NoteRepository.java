package com.multitenancy.repository;

import com.multitenancy.model.Note;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * JPA repository for {@link Note} entities in the current tenant database.
 */
public interface NoteRepository extends JpaRepository<Note, Long> {
}
