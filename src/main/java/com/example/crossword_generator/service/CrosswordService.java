package com.example.crossword_generator.service;

import com.example.crossword_generator.model.Crossword;
import com.example.crossword_generator.model.CrosswordEntry;
import com.example.crossword_generator.model.Difficulty;
import com.example.crossword_generator.model.Entry;
import com.example.crossword_generator.model.Puzzle;
import com.example.crossword_generator.repository.CrosswordRepository;
import com.example.crossword_generator.repository.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class CrosswordService {

    private static final int PROGRESS_LIMIT = 4000;

    private final CrosswordRepository crosswords;
    private final UserRepository users;

    public CrosswordService(CrosswordRepository crosswords, UserRepository users) {
        this.crosswords = crosswords;
        this.users = users;
    }

    public List<Crossword> list(Long userId) {
        return crosswords.findByUserIdOrderByIdDesc(userId);
    }

    @Transactional(readOnly = true)
    public Optional<Crossword> find(Long userId, Long id) {
        Optional<Crossword> found = crosswords.findByIdAndUserId(id, userId);
        found.ifPresent(crossword -> crossword.getEntries().size());
        return found;
    }

    @Transactional
    public Crossword save(Long userId, Difficulty difficulty, Puzzle puzzle) {
        Crossword crossword = new Crossword();
        crossword.setUser(users.getReferenceById(userId));
        crossword.setDifficulty(difficulty);
        crossword.setSize(puzzle.size());
        for (Entry entry : puzzle.entries()) {
            CrosswordEntry row = new CrosswordEntry();
            row.setCrossword(crossword);
            row.setAnswer(entry.answer());
            row.setClue(entry.clue());
            row.setClueRow(entry.clueRow());
            row.setClueCol(entry.clueCol());
            row.setStartRow(entry.startRow());
            row.setStartCol(entry.startCol());
            row.setDirection(entry.direction());
            crossword.getEntries().add(row);
        }
        return crosswords.save(crossword);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        find(userId, id).ifPresent(crosswords::delete);
    }

    @Transactional
    public void clear(Long userId, Long id) {
        find(userId, id).ifPresent(crossword -> crossword.setProgress(null));
    }

    @Transactional
    public void saveProgress(Long userId, Long id, String progress) {
        Crossword crossword = find(userId, id).orElse(null);
        if (crossword == null) {
            return;
        }
        if (progress == null || progress.isBlank()) {
            crossword.setProgress(null);
            return;
        }
        String trimmed = progress.length() > PROGRESS_LIMIT ? progress.substring(0, PROGRESS_LIMIT) : progress;
        crossword.setProgress(trimmed);
    }

    public Puzzle toPuzzle(Crossword crossword) {
        List<Entry> entries = new ArrayList<>();
        for (CrosswordEntry row : crossword.getEntries()) {
            entries.add(new Entry(row.getAnswer(), row.getClue(),
                    row.getClueRow(), row.getClueCol(),
                    row.getStartRow(), row.getStartCol(),
                    row.getDirection()));
        }
        return new Puzzle(crossword.getSize(), entries);
    }
}
