package com.example.crossword_generator.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "entries")
public class CrosswordEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "crossword_id", nullable = false)
    private Crossword crossword;

    @Column(nullable = false, length = 10)
    private String answer;

    @Column(length = 255)
    private String clue;

    @Column(name = "clue_row", nullable = false)
    private int clueRow;

    @Column(name = "clue_col", nullable = false)
    private int clueCol;

    @Column(name = "start_row", nullable = false)
    private int startRow;

    @Column(name = "start_col", nullable = false)
    private int startCol;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Direction direction;
}
