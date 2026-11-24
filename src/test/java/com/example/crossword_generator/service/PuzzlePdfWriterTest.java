package com.example.crossword_generator.service;

import com.example.crossword_generator.model.Direction;
import com.example.crossword_generator.model.Entry;
import com.example.crossword_generator.model.Puzzle;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PuzzlePdfWriterTest {

    @Test
    void writesBlankGridWithClues() throws Exception {
        Puzzle puzzle = new Puzzle(5, List.of(
                new Entry("КОТ", "Испанская закуска, хрустящий продукт", 0, 0, 0, 1, Direction.RIGHT),
                new Entry("КИТ", "Живет в море", 1, 0, 2, 0, Direction.DOWN)
        ));

        byte[] pdf = new PuzzlePdfWriter().write(puzzle);

        assertTrue(pdf.length > 1000);
        assertTrue(new String(pdf, 0, 5).startsWith("%PDF"));

        try (PdfReader reader = new PdfReader(pdf)) {
            String text = new PdfTextExtractor(reader).getTextFromPage(1);
            assertTrue(text.replaceAll("[\\s\\d]+", "").contains("СКАНВОРДЫ"), text);
            String plain = text.replaceAll("\\s+", " ");
            String words = plain.replace("- ", "").replace("-", "");
            assertTrue(words.contains("Испанская"), plain);
            assertTrue(words.contains("хрустящий"), plain);
            assertFalse(plain.contains("Испанска "));
            assertFalse(plain.contains("хрустящи "));
            assertTrue(plain.contains("Живет в море"));
            assertFalse(text.contains("КОТ"));
            assertFalse(text.contains("КИТ"));
        }
    }

    @Test
    void dropsOnlyTheFinalPeriod() {
        assertEquals("Испанская закуска", PuzzleService.stripTrailingPeriod("Испанская закуска."));
        assertEquals("т. е", PuzzleService.stripTrailingPeriod("  т. е. "));
        assertEquals(null, PuzzleService.stripTrailingPeriod(null));
    }
}
