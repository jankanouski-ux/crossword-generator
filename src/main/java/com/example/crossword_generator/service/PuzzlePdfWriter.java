package com.example.crossword_generator.service;

import com.example.crossword_generator.model.Cell;
import com.example.crossword_generator.model.CellType;
import com.example.crossword_generator.model.Direction;
import com.example.crossword_generator.model.Entry;
import com.example.crossword_generator.model.Puzzle;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.PageSize;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.awt.geom.AffineTransform;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Печатная сетка без ответов: белые клетки под буквы, задания и стрелки.
 * Геометрия стрелки совпадает с play/arrow.js.
 */
@Component
public class PuzzlePdfWriter {

    private static final Color CLUE = new Color(242, 196, 66);
    /** Та же медовая линия, что у поля на экране, но сплошная: тонкий зазор между заливками в PDF пропадает. */
    private static final Color LINE = new Color(176, 112, 36);
    private static final Color INK = new Color(74, 52, 36);
    private static final Color HONEY = new Color(184, 122, 32);
    private static final Color BLACK = new Color(20, 20, 20);
    private static final Color WHITE = new Color(255, 255, 255);

    /** Буквы и номера как в шапке: «1С К 2А Н В 3О Р 4Д Ы», «В» залита акцентом. */
    private static final String LOGO = "СКАНВОРДЫ";
    private static final int[] LOGO_NUM = {1, 0, 2, 0, 0, 3, 0, 4, 0};
    private static final float[] LOGO_TILT = {-5, 3, -2, 5, -3, 2, -5, 4, -2};
    private static final int LOGO_ACCENT = 4;

    private static final double STROKE = 0.022;
    private static final double HEAD = 0.11;
    private static final double STRAIGHT_REACH = 0.27;
    private static final double SHIFT = 0.2;
    private static final double STUB = 0.15;
    private static final double RUN = 0.32;
    private static final double DIAGONAL_STEP = 0.2;
    private static final double DIAGONAL_RUN_FORWARD = 0.3;
    private static final double DIAGONAL_RUN_BACK = 0.2;

    /**
     * Нижняя граница как в play/clue-fit.js. Верхняя на экране — 15px,
     * на листе клетка меньше, поэтому потолок задаётся долей клетки.
     */
    private static final float CLUE_MIN = 3f;
    /** Плотнее, чем 1.05 на экране: на листе так влезает более крупный кегль. */
    private static final float CLUE_LEADING = 1.0f;

    private final BaseFont font;
    private final BaseFont clueFont;

    public PuzzlePdfWriter() {
        this.font = loadFont("/fonts/DejaVuSans.ttf", "DejaVuSans.ttf");
        this.clueFont = loadFont("/fonts/DejaVuSans-Bold.ttf", "DejaVuSans-Bold.ttf");
    }

    public byte[] write(Puzzle puzzle) {
        return write(puzzle, false, true, false);
    }

    /**
     * @param landscape книжная, если false
     * @param logo      строка клеток «СКАНВОРДЫ» над сеткой
     * @param mono      чёрно-белая печать
     */
    public byte[] write(Puzzle puzzle, boolean landscape, boolean logo, boolean mono) {
        Cell[][] grid = puzzle.buildGrid();
        int size = puzzle.size();
        Palette colors = mono ? Palette.MONO : Palette.COLOR;

        Rectangle page = new Rectangle(PageSize.A4);
        if (landscape) {
            page = page.rotate();
        }
        float margin = 16f;
        float logoCell = 48f;
        float logoGap = 8f;
        if (logo) {
            float widest = page.getWidth() - 2 * margin;
            float natural = LOGO.length() * logoCell + (LOGO.length() - 1) * logoGap;
            if (natural > widest) {
                float scale = widest / natural;
                logoCell *= scale;
                logoGap *= scale;
            }
        }
        float logoBlock = logo ? logoCell + 16f : 0f;
        float gridSide = Math.min(page.getWidth() - 2 * margin, page.getHeight() - 2 * margin - logoBlock);
        float cell = gridSide / size;
        float originX = (page.getWidth() - gridSide) / 2f;
        float block = gridSide + logoBlock;
        float originY = (page.getHeight() - block) / 2f;

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(page, 0, 0, 0, 0);
            PdfWriter writer = PdfWriter.getInstance(document, out);
            document.open();
            PdfContentByte cb = writer.getDirectContent();

            cb.setColorFill(colors.paper);
            cb.rectangle(0, 0, page.getWidth(), page.getHeight());
            cb.fill();

            if (logo) {
                drawLogo(cb, page.getWidth() / 2f, originY + gridSide + 12f, logoCell, logoGap, colors);
            }

            for (int row = 0; row < size; row++) {
                for (int col = 0; col < size; col++) {
                    Cell item = grid[row][col];
                    float x = originX + col * cell;
                    float y = originY + (size - 1 - row) * cell;
                    cb.setColorFill(colors.fill(item.type()));
                    cb.rectangle(x, y, cell, cell);
                    cb.fill();
                }
            }

            cb.setColorStroke(colors.line);
            cb.setLineWidth(1.15f);
            cb.setLineCap(PdfContentByte.LINE_CAP_BUTT);
            cb.setLineJoin(PdfContentByte.LINE_JOIN_MITER);
            for (int i = 0; i <= size; i++) {
                float x = originX + i * cell;
                cb.moveTo(x, originY);
                cb.lineTo(x, originY + gridSide);
                float y = originY + i * cell;
                cb.moveTo(originX, y);
                cb.lineTo(originX + gridSide, y);
            }
            cb.stroke();

            float textBox = cell - 2f;
            List<String> clues = new ArrayList<>();
            for (Entry entry : puzzle.entries()) {
                if (entry.clue() != null && !entry.clue().isBlank()) {
                    clues.add(entry.clue());
                }
            }
            // Один размер на всю сетку, как --clue-font. Длинное слово переносится
            // с дефисом (hyphens: auto на поле), а не уменьшает кегль всей сетки.
            float clueMax = Math.min(cell * 0.34f, 18f);
            boolean breakWords = !cluesFit(clues, CLUE_MIN, textBox, textBox, false);
            float clueSize = clueFontSize(clues, textBox, textBox, breakWords, clueMax);
            for (int row = 0; row < size; row++) {
                for (int col = 0; col < size; col++) {
                    Cell item = grid[row][col];
                    if (item.isClueCell() && item.entry() != null) {
                        float x = originX + col * cell;
                        float y = originY + (size - 1 - row) * cell;
                        drawClue(cb, item.entry().clue(), x, y, cell, colors.ink, clueSize, breakWords);
                    }
                }
            }

            cb.setColorStroke(colors.ink);
            cb.setColorFill(colors.ink);
            for (Entry entry : puzzle.entries()) {
                drawArrow(cb, entry, originX, originY, cell, size);
            }

            document.close();
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void drawLogo(PdfContentByte cb, float centerX, float bottom, float cell, float gap, Palette colors) {
        float total = LOGO.length() * cell + (LOGO.length() - 1) * gap;
        float x0 = centerX - total / 2f;

        for (int i = 0; i < LOGO.length(); i++) {
            float left = x0 + i * (cell + gap);
            float cx = left + cell / 2f;
            float cy = bottom + cell / 2f;
            cb.saveState();
            AffineTransform tilt = AffineTransform.getRotateInstance(Math.toRadians(LOGO_TILT[i]), cx, cy);
            double[] m = new double[6];
            tilt.getMatrix(m);
            cb.concatCTM((float) m[0], (float) m[1], (float) m[2], (float) m[3], (float) m[4], (float) m[5]);
            cb.roundRectangle(left, bottom, cell, cell, cell * 0.22f);
            cb.setColorFill(i == LOGO_ACCENT ? colors.accent : colors.letter);
            cb.setColorStroke(colors.line);
            cb.setLineWidth(Math.max(0.8f, cell * 0.045f));
            cb.fillStroke();

            cb.beginText();
            cb.setFontAndSize(font, cell * 0.48f);
            cb.setColorFill(colors.ink);
            cb.showTextAligned(Element.ALIGN_CENTER, String.valueOf(LOGO.charAt(i)), cx, cy - cell * 0.16f, 0);
            cb.endText();

            if (LOGO_NUM[i] > 0) {
                cb.beginText();
                cb.setFontAndSize(font, cell * 0.26f);
                cb.setColorFill(colors.number);
                cb.showTextAligned(Element.ALIGN_LEFT, Integer.toString(LOGO_NUM[i]),
                        left + cell * 0.08f, bottom + cell * 0.72f, 0);
                cb.endText();
            }
            cb.restoreState();
        }
    }

    private float clueFontSize(List<String> clues, float width, float height, boolean breakWords, float clueMax) {
        if (cluesFit(clues, clueMax, width, height, breakWords)) {
            return clueMax;
        }
        float low = CLUE_MIN;
        float high = clueMax;
        while (high - low > 0.25f) {
            float mid = (low + high) / 2f;
            if (cluesFit(clues, mid, width, height, breakWords)) {
                low = mid;
            } else {
                high = mid;
            }
        }
        return low;
    }

    private boolean cluesFit(List<String> clues, float fontSize, float width, float height, boolean breakWords) {
        for (String clue : clues) {
            if (!clueFits(clue, fontSize, width, height, breakWords)) {
                return false;
            }
        }
        return true;
    }

    private void drawClue(PdfContentByte cb, String clue, float x, float y, float side, Color ink,
                          float fontSize, boolean breakWords) {
        if (clue == null || clue.isBlank()) {
            return;
        }
        float pad = 1f;
        float width = side - 2 * pad;
        List<String> lines = breakWords
                ? wrapAnywhere(clue, fontSize, width)
                : wrapWords(clue, fontSize, width);
        float leading = fontSize * CLUE_LEADING;
        float block = lines.size() * leading;
        float baseline = y + pad + (side - 2 * pad + block) / 2f - leading;
        float center = x + side / 2f;

        cb.saveState();
        cb.rectangle(x + 0.3f, y + 0.3f, side - 0.6f, side - 0.6f);
        cb.clip();
        cb.newPath();
        cb.beginText();
        cb.setFontAndSize(clueFont, fontSize);
        cb.setColorFill(ink);
        for (String line : lines) {
            cb.showTextAligned(Element.ALIGN_CENTER, line, center, baseline, 0);
            baseline -= leading;
        }
        cb.endText();
        cb.restoreState();
    }

    /** Перенос влезает в клетку: по словам, длинное слово — с дефисом. */
    private boolean clueFits(String text, float fontSize, float width, float height, boolean breakWords) {
        List<String> lines = breakWords
                ? wrapAnywhere(text, fontSize, width)
                : wrapWords(text, fontSize, width);
        for (String line : lines) {
            if (clueFont.getWidthPoint(line, fontSize) > width + 0.2f) {
                return false;
            }
        }
        return lines.size() * fontSize * CLUE_LEADING <= height;
    }

    /** Запасной режим игрового поля: слово режется, только если иначе не влезает ни один общий размер. */
    private List<String> wrapAnywhere(String text, float fontSize, float width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == ' ' && line.isEmpty()) {
                continue;
            }
            String candidate = line.toString() + ch;
            if (line.isEmpty() || clueFont.getWidthPoint(candidate.stripTrailing(), fontSize) <= width) {
                line.append(ch);
            } else {
                lines.add(line.toString().stripTrailing());
                line.setLength(0);
                if (ch != ' ') {
                    line.append(ch);
                }
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString().stripTrailing());
        }
        return lines;
    }

    private List<String> wrapWords(String text, float fontSize, float width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            if (word.isEmpty()) {
                continue;
            }
            for (String piece : hyphenate(word, fontSize, width)) {
                String candidate = line.isEmpty() ? piece : line + " " + piece;
                if (line.isEmpty() || clueFont.getWidthPoint(candidate, fontSize) <= width) {
                    line.setLength(0);
                    line.append(candidate);
                } else {
                    lines.add(line.toString());
                    line.setLength(0);
                    line.append(piece);
                }
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }

    /** Как hyphens: auto: целое слово, если влезает, иначе дефис и не меньше трёх букв с каждой стороны. */
    private List<String> hyphenate(String word, float fontSize, float width) {
        if (clueFont.getWidthPoint(word, fontSize) <= width) {
            return List.of(word);
        }
        List<String> parts = new ArrayList<>();
        String rest = word;
        while (clueFont.getWidthPoint(rest, fontSize) > width) {
            int cut = hyphenCut(rest, fontSize, width);
            if (cut < 2) {
                parts.add(rest);
                return parts;
            }
            parts.add(rest.substring(0, cut) + "-");
            rest = rest.substring(cut);
        }
        if (!rest.isEmpty()) {
            parts.add(rest);
        }
        return parts;
    }

    private int hyphenCut(String word, float fontSize, float width) {
        int cut = 0;
        int last = word.length() - 3;
        for (int i = 2; i <= last; i++) {
            if (clueFont.getWidthPoint(word.substring(0, i) + "-", fontSize) <= width) {
                cut = i;
            } else {
                break;
            }
        }
        return cut;
    }

    private void drawArrow(PdfContentByte cb, Entry entry, float originX, float originY, float cell, int size) {
        int toCol = Integer.signum(entry.startCol() - entry.clueCol());
        int toRow = Integer.signum(entry.startRow() - entry.clueRow());
        Vec toStart = new Vec(toCol, toRow);
        Vec along = entry.direction() == Direction.RIGHT ? new Vec(1, 0) : new Vec(0, 1);
        List<Vec> points = arrowPoints(toStart, along);

        float left = originX + entry.clueCol() * cell;
        float bottom = originY + (size - 1 - entry.clueRow()) * cell;
        float[] xs = new float[points.size()];
        float[] ys = new float[points.size()];
        for (int i = 0; i < points.size(); i++) {
            Vec p = points.get(i);
            xs[i] = left + (float) p.x * cell;
            ys[i] = bottom + cell - (float) p.y * cell;
        }

        int last = points.size() - 1;
        float tipX = xs[last];
        float tipY = ys[last];
        float dx = tipX - xs[last - 1];
        float dy = tipY - ys[last - 1];
        float len = (float) Math.hypot(dx, dy);
        if (len == 0) {
            return;
        }
        float dirX = dx / len;
        float dirY = dy / len;
        float head = (float) HEAD * cell;

        cb.setLineWidth((float) STROKE * cell);
        cb.setLineCap(PdfContentByte.LINE_CAP_ROUND);
        cb.setLineJoin(PdfContentByte.LINE_JOIN_ROUND);
        cb.moveTo(xs[0], ys[0]);
        for (int i = 1; i < last; i++) {
            cb.lineTo(xs[i], ys[i]);
        }
        cb.lineTo(tipX - dirX * head * 0.5f, tipY - dirY * head * 0.5f);
        cb.stroke();

        float baseX = tipX - dirX * head;
        float baseY = tipY - dirY * head;
        float nx = -dirY;
        float ny = dirX;
        cb.moveTo(tipX, tipY);
        cb.lineTo(baseX + nx * head * 0.5f, baseY + ny * head * 0.5f);
        cb.lineTo(baseX - nx * head * 0.5f, baseY - ny * head * 0.5f);
        cb.closePath();
        cb.fill();
    }

    private static List<Vec> arrowPoints(Vec toStart, Vec along) {
        boolean orthogonal = toStart.x == 0 || toStart.y == 0;
        double dot = toStart.x * along.x + toStart.y * along.y;
        if (!orthogonal) {
            Vec corner = new Vec((1 + toStart.x) / 2, (1 + toStart.y) / 2);
            Vec bend = corner.plus(new Vec(toStart.x, 0), DIAGONAL_STEP).plus(new Vec(0, toStart.y), DIAGONAL_STEP);
            double run = dot > 0 ? DIAGONAL_RUN_FORWARD : DIAGONAL_RUN_BACK;
            return List.of(corner, bend, bend.plus(along, run));
        }
        Vec edge = new Vec(0.5, 0.5).plus(toStart, 0.5);
        if (dot == 0) {
            Vec base = edge.plus(along, -SHIFT);
            Vec turn = base.plus(toStart, STUB);
            return List.of(base, turn, turn.plus(along, RUN));
        }
        return List.of(edge, edge.plus(toStart, STRAIGHT_REACH));
    }

    private static BaseFont loadFont(String resource, String name) {
        try (InputStream in = PuzzlePdfWriter.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("Не найден шрифт " + resource);
            }
            byte[] ttf = in.readAllBytes();
            return BaseFont.createFont(name, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, ttf, null);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private record Vec(double x, double y) {
        Vec plus(Vec other, double scale) {
            return new Vec(x + other.x * scale, y + other.y * scale);
        }
    }

    /** Цвета одной страницы. Отдельный файл не нужен: палитра живёт только внутри печати. */
    private record Palette(Color paper, Color letter, Color empty, Color clue, Color accent,
                           Color line, Color ink, Color number) {
        static final Palette COLOR = new Palette(WHITE, WHITE, WHITE, CLUE, CLUE, LINE, INK, HONEY);
        static final Palette MONO = new Palette(WHITE, WHITE, WHITE, new Color(186, 186, 186),
                new Color(186, 186, 186), BLACK, BLACK, BLACK);

        Color fill(CellType type) {
            return switch (type) {
                case LETTER -> letter;
                case CLUE -> clue;
                case EMPTY -> empty;
            };
        }
    }
}
