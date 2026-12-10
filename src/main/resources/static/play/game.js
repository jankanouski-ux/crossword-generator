import { cellKey, normalizeLetter } from './puzzle.js';

export const FLASH_MS = 1000;

export const Phase = Object.freeze({
  PLAYING: 'playing',
  CELEBRATING: 'celebrating',
  COMPLETE: 'complete',
});

export const EntryStatus = Object.freeze({
  EDITING: 'editing',
  WRONG: 'wrong',
  CORRECT: 'correct',
  SOLVED: 'solved',
});

export class Game {
  #puzzle;
  #flashMs;
  #letters = new Map();
  #solved = new Set();
  #trimmed = new Map();
  #listeners = new Set();
  #flashId = null;

  phase = Phase.PLAYING;
  activeId;

  constructor(puzzle, { flashMs = FLASH_MS } = {}) {
    this.#puzzle = puzzle;
    this.#flashMs = flashMs;
    this.activeId = puzzle.entries[0]?.id ?? null;
  }

  restore(text) {
    if (!text) return;
    for (const part of text.split(';')) {
      const [row, col, char] = part.split(',');
      if (!char) continue;
      const key = cellKey(Number(row), Number(col));
      this.#letters.set(key, { char: normalizeLetter(char), locked: false });
    }
    for (const entry of this.#puzzle.entries) {
      if (!this.#isFull(entry) || !this.#matchesAnswer(entry)) continue;
      this.#solved.add(entry.id);
      for (const cell of entry.cells) this.#letters.get(cell.key).locked = true;
    }
    if (this.solvedCount === this.totalCount && this.totalCount > 0) {
      this.phase = Phase.COMPLETE;
    } else {
      const next = this.#puzzle.entries.find((entry) => !this.isSolved(entry.id));
      if (next) this.activeId = next.id;
    }
    this.#emit();
  }

  filledText() {
    return [...this.#letters].map(([key, letter]) => `${key},${letter.char}`).join(';');
  }

  subscribe(listener) {
    this.#listeners.add(listener);
    return () => this.#listeners.delete(listener);
  }

  get puzzle() {
    return this.#puzzle;
  }

  get activeEntry() {
    return this.activeId === null ? null : this.#puzzle.entries[this.activeId];
  }

  get solvedCount() {
    return this.#solved.size;
  }

  get totalCount() {
    return this.#puzzle.size;
  }

  isSolved(id) {
    return this.#solved.has(id);
  }

  letterAt(key) {
    return this.#letters.get(key);
  }

  slotsOf(entry) {
    return entry.cells.map(({ key }) => {
      const letter = this.#letters.get(key);
      return { key, char: letter?.char ?? '', locked: letter?.locked ?? false };
    });
  }

  statusOf(entry) {
    if (this.#flashId === entry.id) return EntryStatus.CORRECT;
    if (this.isSolved(entry.id)) return EntryStatus.SOLVED;
    return this.#isFull(entry) ? EntryStatus.WRONG : EntryStatus.EDITING;
  }

  get canStep() {
    return this.phase === Phase.PLAYING && this.totalCount - this.solvedCount > 1;
  }

  get canUseHints() {
    return this.#canEdit();
  }

  get isKeyboardTrimmed() {
    return this.activeId !== null && this.#trimmed.has(this.activeId);
  }

  isKeyAvailable(char) {
    if (!this.isKeyboardTrimmed) return true;
    return this.#trimmed.get(this.activeId).has(normalizeLetter(char));
  }

  step(delta) {
    if (!this.canStep) return;
    this.#activate(this.#nextUnsolved(this.activeId, delta));
  }

  selectCell(row, col) {
    if (this.phase !== Phase.PLAYING) return;

    const clueEntry = this.#puzzle.entryAtClue(row, col);
    if (clueEntry) {
      if (!this.isSolved(clueEntry.id)) this.#activate(clueEntry.id);
      return;
    }

    const candidates = this.#puzzle
      .entriesThrough(cellKey(row, col))
      .filter((entry) => !this.isSolved(entry.id));
    if (candidates.length === 0) return;

    const current = candidates.findIndex((entry) => entry.id === this.activeId);
    this.#activate(candidates[(current + 1) % candidates.length].id);
  }

  typeLetter(char) {
    if (!this.#canEdit() || !this.isKeyAvailable(char)) return;

    const slot = this.activeEntry.cells.find(({ key }) => !this.#letters.has(key));
    if (!slot) return;

    this.#letters.set(slot.key, { char: normalizeLetter(char), locked: false });
    this.#settle([slot.key]);
  }

  erase() {
    if (!this.#canEdit()) return;

    const slot = this.activeEntry.cells.findLast(({ key }) => {
      const letter = this.#letters.get(key);
      return letter && !letter.locked;
    });
    if (!slot) return;

    this.#letters.delete(slot.key);
    this.#emit();
  }

  clearSlot(index) {
    if (!this.#canEdit()) return;

    const cell = this.activeEntry.cells[index];
    const letter = cell && this.#letters.get(cell.key);
    if (!letter || letter.locked) return;

    this.#letters.delete(cell.key);
    this.#emit();
  }

  revealLetter() {
    if (!this.#canEdit()) return;

    const entry = this.activeEntry;
    const index = entry.cells.findIndex(({ key }, i) => this.#letters.get(key)?.char !== entry.answer[i]);
    if (index === -1) return;

    const { key } = entry.cells[index];
    this.#letters.set(key, { char: entry.answer[index], locked: true });
    this.#settle([key]);
  }

  trimKeyboard() {
    if (!this.#canEdit()) return;

    const entry = this.activeEntry;
    const letters = new Set();
    entry.cells.forEach(({ key }, i) => {
      if (this.#letters.get(key)?.char !== entry.answer[i]) letters.add(entry.answer[i]);
    });
    this.#trimmed.set(entry.id, letters);
    this.#emit();
  }

  revealAnswer() {
    if (!this.#canEdit()) return;

    const entry = this.activeEntry;
    entry.cells.forEach(({ key }, i) => {
      this.#letters.set(key, { char: entry.answer[i], locked: true });
    });
    this.#settle(entry.cells.map(({ key }) => key));
  }

  #canEdit() {
    return this.phase === Phase.PLAYING && this.activeEntry !== null;
  }

  #isFull(entry) {
    return entry.cells.every(({ key }) => this.#letters.has(key));
  }

  #matchesAnswer(entry) {
    return entry.cells.every(({ key }, i) => this.#letters.get(key)?.char === entry.answer[i]);
  }

  #settle(keys) {
    let activeSolved = false;
    const touched = new Set(keys.flatMap((key) => this.#puzzle.entriesThrough(key)));

    for (const entry of touched) {
      if (this.isSolved(entry.id) || !this.#isFull(entry) || !this.#matchesAnswer(entry)) continue;

      this.#solved.add(entry.id);
      for (const cell of entry.cells) {
        this.#letters.get(cell.key).locked = true;
      }
      if (entry.id === this.activeId) activeSolved = true;
    }

    if (activeSolved) {
      this.phase = Phase.CELEBRATING;
      this.#flashId = this.activeId;
      setTimeout(() => this.#finishFlash(), this.#flashMs);
    }
    this.#emit();
  }

  #finishFlash() {
    this.#flashId = null;

    if (this.solvedCount === this.totalCount) {
      this.phase = Phase.COMPLETE;
    } else {
      this.phase = Phase.PLAYING;
      this.activeId = this.#nextUnsolved(this.activeId, 1);
    }
    this.#emit();
  }

  #nextUnsolved(fromId, delta) {
    const total = this.totalCount;
    for (let offset = 1; offset <= total; offset++) {
      const id = (((fromId + delta * offset) % total) + total) % total;
      if (!this.isSolved(id)) return id;
    }
    return null;
  }

  #activate(id) {
    if (id === null || id === this.activeId) return;
    this.activeId = id;
    this.#emit();
  }

  #emit() {
    for (const listener of this.#listeners) listener(this);
  }
}
