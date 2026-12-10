package com.example.crossword_generator.controller;

import com.example.crossword_generator.model.Crossword;
import com.example.crossword_generator.model.Puzzle;
import com.example.crossword_generator.service.CrosswordService;
import com.example.crossword_generator.service.PuzzlePdfWriter;
import com.example.crossword_generator.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import java.nio.charset.StandardCharsets;

@Controller
public class CrosswordController {

    static final String CURRENT_CROSSWORD = "currentCrossword";

    private final CrosswordService crosswords;
    private final PuzzlePdfWriter puzzlePdfWriter;
    private final UserService users;

    public CrosswordController(CrosswordService crosswords, PuzzlePdfWriter puzzlePdfWriter, UserService users) {
        this.crosswords = crosswords;
        this.puzzlePdfWriter = puzzlePdfWriter;
        this.users = users;
    }

    @GetMapping("/crosswords")
    public String list(HttpSession session, Model model) {
        model.addAttribute("loginName", loginName(session));
        Long userId = userId(session);
        if (userId == null) {
            return "crosswords";
        }
        model.addAttribute("crosswords", crosswords.list(userId));
        return "crosswords";
    }

    @GetMapping("/crosswords/{id}")
    public String open(@PathVariable Long id, HttpSession session, Model model) {
        Crossword crossword = owned(session, id);
        if (crossword == null) {
            return "redirect:/crosswords";
        }
        Puzzle puzzle = crosswords.toPuzzle(crossword);
        session.setAttribute(HomeController.CURRENT_PUZZLE, puzzle);
        session.setAttribute(CURRENT_CROSSWORD, crossword.getId());
        model.addAttribute("puzzle", puzzle);
        model.addAttribute("grid", puzzle.buildGrid());
        model.addAttribute("crosswordId", crossword.getId());
        model.addAttribute("progress", crossword.getProgress());
        model.addAttribute("loginName", loginName(session));
        return "gameboard";
    }

    @PostMapping("/crosswords/{id}/clear")
    public String clear(@PathVariable Long id, HttpSession session) {
        Long userId = userId(session);
        if (userId != null) {
            crosswords.clear(userId, id);
        }
        return "redirect:/crosswords";
    }

    @PostMapping("/crosswords/{id}/delete")
    public String delete(@PathVariable Long id, HttpSession session) {
        Long userId = userId(session);
        if (userId != null) {
            crosswords.delete(userId, id);
            if (id.equals(session.getAttribute(CURRENT_CROSSWORD))) {
                session.removeAttribute(CURRENT_CROSSWORD);
                session.removeAttribute(HomeController.CURRENT_PUZZLE);
            }
        }
        return "redirect:/crosswords";
    }

    @GetMapping("/crosswords/{id}/export.pdf")
    public ResponseEntity<byte[]> export(@PathVariable Long id, HttpSession session) {
        Crossword crossword = owned(session, id);
        if (crossword == null) {
            return ResponseEntity.notFound().build();
        }
        byte[] pdf = puzzlePdfWriter.write(crosswords.toPuzzle(crossword));
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename("сканворд.pdf", StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping(value = "/crosswords/{id}/progress", consumes = MediaType.TEXT_PLAIN_VALUE)
    @ResponseBody
    public void progress(@PathVariable Long id, @RequestBody(required = false) String body, HttpSession session) {
        Long userId = userId(session);
        if (userId != null) {
            crosswords.saveProgress(userId, id, body);
        }
    }

    private Crossword owned(HttpSession session, Long id) {
        Long userId = userId(session);
        if (userId == null) {
            return null;
        }
        return crosswords.find(userId, id).orElse(null);
    }

    private static Long userId(HttpSession session) {
        Object id = session.getAttribute(AccountController.CURRENT_USER);
        return id instanceof Long userId ? userId : null;
    }

    private String loginName(HttpSession session) {
        Long userId = userId(session);
        if (userId == null) {
            return null;
        }
        var user = users.findById(userId);
        return user == null ? null : user.getLogin();
    }
}
