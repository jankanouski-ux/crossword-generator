package com.example.crossword_generator.repository;

import com.example.crossword_generator.model.Crossword;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CrosswordRepository extends JpaRepository<Crossword, Long> {

    List<Crossword> findByUserIdOrderByIdDesc(Long userId);

    Optional<Crossword> findByIdAndUserId(Long id, Long userId);
}
