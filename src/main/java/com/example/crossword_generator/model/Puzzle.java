package com.example.crossword_generator.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

public record Puzzle(int size, List<Entry> entries) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public Cell[][] buildGrid() {
        Cell[][] grid = new Cell[size][size];

        for (Entry e : entries) {
            if (grid[e.clueRow()][e.clueCol()] != null) {
                throw new IllegalStateException(
                        "Клетка задания уже занята: " + e.clue());
            }
            grid[e.clueRow()][e.clueCol()] = new Cell(CellType.CLUE, null, e);

            for (int i = 0; i < e.answer().length(); i++) {
                int r = e.startRow() + (e.direction() == Direction.DOWN ? i : 0);
                int c = e.startCol() + (e.direction() == Direction.RIGHT ? i : 0);
                char ch = e.answer().charAt(i);

                Cell cur = grid[r][c];
                if (cur != null && (cur.isClueCell() || cur.letter() != ch)) {
                    throw new IllegalStateException(
                            "Конфликт в клетке (" + r + "," + c + ") у слова " + e.answer());
                }
                grid[r][c] = new Cell(CellType.LETTER, ch, null);
            }
        }
        return grid;
    }
}