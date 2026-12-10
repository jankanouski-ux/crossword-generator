package com.example.crossword_generator.controller;

import com.example.crossword_generator.generator.TemplateGenerator;
import com.example.crossword_generator.model.Difficulty;
import com.example.crossword_generator.model.Crossword;
import com.example.crossword_generator.model.Puzzle;
import com.example.crossword_generator.service.CrosswordService;
import com.example.crossword_generator.service.PuzzlePdfWriter;
import com.example.crossword_generator.service.PuzzleService;
import com.example.crossword_generator.service.UserService;
import com.example.crossword_generator.service.WordDictionary;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.nio.charset.StandardCharsets;

@Controller
public class HomeController {

    static final String CURRENT_PUZZLE = "currentPuzzle";

    private final PuzzleService puzzleService;
    private final PuzzlePdfWriter puzzlePdfWriter;
    private final CrosswordService crosswords;
    private final UserService users;
    private final WordDictionary dictionary;

    public HomeController(PuzzleService puzzleService, PuzzlePdfWriter puzzlePdfWriter,
                          CrosswordService crosswords, UserService users, WordDictionary dictionary) {
        this.puzzleService = puzzleService;
        this.puzzlePdfWriter = puzzlePdfWriter;
        this.crosswords = crosswords;
        this.users = users;
        this.dictionary = dictionary;
    }

    @GetMapping("/words")
    @ResponseBody
    public WordDictionary.MaskHits words(@RequestParam(defaultValue = "") String mask) {
        return dictionary.findByMask(mask);
    }

    @GetMapping("/")
    public String index(HttpSession session, Model model) {
        model.addAttribute("loginName", loginName(session));
        return "index";
    }

    @PostMapping("/generate")
    public String generate(@RequestParam Difficulty difficulty,
                           @RequestParam int size,
                           Model model,
                           HttpSession session) {
        Puzzle puzzle = puzzleService.create(difficulty, size);
        session.setAttribute(CURRENT_PUZZLE, puzzle);
        model.addAttribute("puzzle", puzzle);
        model.addAttribute("grid", puzzle.buildGrid());
        Object userId = session.getAttribute(AccountController.CURRENT_USER);
        if (userId instanceof Long id) {
            Crossword saved = crosswords.save(id, difficulty, puzzle);
            session.setAttribute(CrosswordController.CURRENT_CROSSWORD, saved.getId());
            model.addAttribute("crosswordId", saved.getId());
        } else {
            session.removeAttribute(CrosswordController.CURRENT_CROSSWORD);
        }
        model.addAttribute("loginName", loginName(session));
        return "gameboard";
    }

    private String loginName(HttpSession session) {
        Object id = session.getAttribute(AccountController.CURRENT_USER);
        if (!(id instanceof Long userId)) {
            return null;
        }
        var user = users.findById(userId);
        return user == null ? null : user.getLogin();
    }

    @GetMapping("/gameboard/export.pdf")
    public ResponseEntity<byte[]> exportPdf(HttpSession session,
                                            @RequestParam(defaultValue = "portrait") String orientation,
                                            @RequestParam(defaultValue = "true") boolean logo,
                                            @RequestParam(defaultValue = "false") boolean mono,
                                            @RequestParam(defaultValue = "false") boolean download) {
        Object stored = session.getAttribute(CURRENT_PUZZLE);
        if (!(stored instanceof Puzzle puzzle)) {
            return ResponseEntity.notFound().build();
        }
        byte[] pdf = puzzlePdfWriter.write(puzzle, "landscape".equals(orientation), logo, mono);
        ContentDisposition disposition = (download ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename("сканворд.pdf", StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }




    @GetMapping(value = "/template", produces = "text/html;charset=UTF-8")
    @ResponseBody
    public String template(@RequestParam(defaultValue = "9") int size) {
        TemplateGenerator.Template t = new TemplateGenerator().generate(size);

        int[][] h = new int[size][size];   // номер горизонтального слова в клетке
        int[][] v = new int[size][size];   // номер вертикального слова в клетке
        int[][] clueOf = new int[size][size]; // какому слову принадлежит задание
        String[][] arrows = {{"↖", "↑", "↗"}, {"←", "·", "→"}, {"↙", "↓", "↘"}};
        String[][] arrowText = new String[size][size];

        for (int i = 0; i < t.slots.size(); i++) {
            TemplateGenerator.Slot s = t.slots.get(i);
            for (int k = 0; k < s.length; k++) {
                if (s.horizontal) {
                    h[s.rowAt(k)][s.colAt(k)] = i + 1;
                } else {
                    v[s.rowAt(k)][s.colAt(k)] = i + 1;
                }
            }
            if (s.clueRow >= 0) {
                clueOf[s.clueRow][s.clueCol] = i + 1;
                arrowText[s.clueRow][s.clueCol] =
                        arrows[Integer.signum(s.row - s.clueRow) + 1]
                                [Integer.signum(s.col - s.clueCol) + 1]
                                + (s.horizontal ? "→" : "↓");
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("<p>Слов: ").append(t.slots.size())
                .append(", заданий: ").append(t.clues)
                .append(", ошибок: ").append(t.cost).append("</p>");
        sb.append("<table style='border-collapse:collapse;font:14px sans-serif'>");
        for (int r = 0; r < size; r++) {
            sb.append("<tr>");
            for (int c = 0; c < size; c++) {
                String style = "width:48px;height:48px;text-align:center;border:1px solid #999;";
                sb.append("<td style='").append(style);
                if (t.clue[r][c]) {
                    sb.append("background:#f5c542'>");
                    if (clueOf[r][c] > 0) {
                        sb.append("№").append(clueOf[r][c]).append("<br>").append(arrowText[r][c]);
                    }
                } else {
                    sb.append("'>");
                    if (h[r][c] > 0 && v[r][c] > 0) {
                        sb.append(h[r][c]).append("/").append(v[r][c]);
                    } else {
                        sb.append(Math.max(h[r][c], v[r][c]));
                    }
                }
                sb.append("</td>");
            }
            sb.append("</tr>");
        }
        sb.append("</table>");
        return sb.toString();
    }
}