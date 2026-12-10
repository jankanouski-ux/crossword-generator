package com.example.crossword_generator.service;

import com.example.crossword_generator.generator.GridGenerator;
import com.example.crossword_generator.generator.TemplateGenerator;
import com.example.crossword_generator.model.Difficulty;
import com.example.crossword_generator.model.Entry;
import com.example.crossword_generator.model.Puzzle;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class PuzzleService {

    private final WordDictionary dictionary;
    private final ClueProvider clueProvider;
    private final GridGenerator generator = new GridGenerator();

    public PuzzleService(WordDictionary dictionary, ClueProvider clueProvider) {
        this.dictionary = dictionary;
        this.clueProvider = clueProvider;
    }

    public Puzzle create(Difficulty difficulty, int size) {
        List<String> words = new ArrayList<>();
        for (int len = TemplateGenerator.MIN_LEN; len <= TemplateGenerator.MAX_LEN; len++) {
            words.addAll(dictionary.find(difficulty, len));
        }

        Puzzle puzzle = generator.generate(size, words);

        List<String> answers = new ArrayList<>();
        for (Entry e : puzzle.entries()) {
            answers.add(e.answer());
        }
        Map<String, String> clues = clueProvider.getClues(answers);

        List<Entry> result = new ArrayList<>();
        for (Entry e : puzzle.entries()) {
            result.add(e.withClue(stripTrailingPeriod(clues.get(e.answer()))));
        }
        return new Puzzle(size, result);
    }

    static String stripTrailingPeriod(String clue) {
        if (clue == null) {
            return null;
        }
        String text = clue.trim();
        while (text.endsWith(".")) {
            text = text.substring(0, text.length() - 1).stripTrailing();
        }
        return text;
    }
}