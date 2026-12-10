package com.example.crossword_generator.service;

import com.example.crossword_generator.model.Difficulty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class WordDictionary {

    private static final int MASK_LIMIT = 80;

    private final Map<Difficulty, List<String>> words = new HashMap<>();
    private final List<String> all;

    public WordDictionary() throws IOException {
        words.put(Difficulty.EASY, readFile("dictionaries/easy.txt"));
        words.put(Difficulty.MEDIUM, readFile("dictionaries/medium.txt"));
        words.put(Difficulty.HARD, readFile("dictionaries/hard.txt"));
        Set<String> unique = new LinkedHashSet<>();
        unique.addAll(words.get(Difficulty.EASY));
        unique.addAll(words.get(Difficulty.MEDIUM));
        unique.addAll(words.get(Difficulty.HARD));
        all = List.copyOf(unique);
    }

    public record MaskHits(List<String> words, boolean more) {}

    /** Подчёркивание — одна буква, звёздочка — сколько угодно, в том числе ноль. */
    public MaskHits findByMask(String raw) {
        if (raw == null || raw.isBlank()) {
            return new MaskHits(List.of(), false);
        }
        String mask = raw.trim().toUpperCase().replace('Ё', 'Е');
        if (mask.length() > 15) {
            return new MaskHits(List.of(), false);
        }
        StringBuilder regex = new StringBuilder(mask.length() * 2);
        for (int i = 0; i < mask.length(); i++) {
            char ch = mask.charAt(i);
            if (ch == '_') {
                regex.append('.');
            } else if (ch == '*') {
                regex.append(".*");
            } else if (ch == '-' || (ch >= 'А' && ch <= 'Я')) {
                regex.append(ch);
            } else {
                return new MaskHits(List.of(), false);
            }
        }
        Pattern pattern = Pattern.compile(regex.toString());
        List<String> found = new ArrayList<>();
        boolean more = false;
        for (String word : all) {
            if (!pattern.matcher(word).matches()) {
                continue;
            }
            if (found.size() == MASK_LIMIT) {
                more = true;
                break;
            }
            found.add(word);
        }
        return new MaskHits(found, more);
    }

    private List<String> readFile(String path) throws IOException {
        List<String> result = new ArrayList<>();
        ClassPathResource resource = new ClassPathResource(path);
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8));

        String line;
        while ((line = reader.readLine()) != null) {
            String word = line.trim().toUpperCase().replace('Ё', 'Е');
            if (!word.isEmpty() && !result.contains(word)) {
                result.add(word);
            }
        }
        reader.close();
        return result;
    }

    public List<String> find(Difficulty difficulty, int length) {
        List<String> result = new ArrayList<>();
        for (String word : words.get(difficulty)) {
            if (word.length() == length) {
                result.add(word);
            }
        }
        return result;
    }
}