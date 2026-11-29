import { BoardView } from './board-view.js';
import { bindClueFit } from './clue-fit.js';
import { Game, Phase } from './game.js';
import { HintsDialog } from './hints.js';
import { bindInput } from './input.js';
import { KeyboardView } from './keyboard-view.js';
import { PanelView } from './panel-view.js';
import { PrintDialog } from './print.js';
import { Puzzle } from './puzzle.js';

const byId = (id) => document.getElementById(id);

const boardEl = byId('board');
const winDialog = byId('win');
const keyboardEl = document.querySelector('.keyboard');

const puzzle = Puzzle.fromBoard(boardEl);
const game = new Game(puzzle);
if (boardEl.dataset.progress) game.restore(boardEl.dataset.progress);

const crosswordId = boardEl.dataset.crosswordId;
if (crosswordId) {
  let timer = 0;
  game.subscribe(() => {
    clearTimeout(timer);
    timer = setTimeout(() => {
      fetch(`/crosswords/${crosswordId}/progress`, {
        method: 'POST',
        headers: { 'Content-Type': 'text/plain;charset=UTF-8' },
        body: game.filledText(),
      });
    }, 400);
  });
}

const board = new BoardView(boardEl, puzzle, (row, col) => game.selectCell(row, col));
const panel = new PanelView(
  {
    clueCount: byId('clue-count'),
    clueText: byId('clue-text'),
    prev: byId('prev'),
    next: byId('next'),
    answer: byId('answer'),
  },
  (delta) => game.step(delta),
  (index) => game.clearSlot(index),
);
const keyboard = new KeyboardView(keyboardEl);
new PrintDialog({
  dialog: byId('print-sheet'),
  openButton: byId('print-open'),
  closeButton: byId('print-close'),
  form: byId('print-form'),
  preview: byId('print-preview'),
  download: byId('print-download'),
});

const hints = new HintsDialog(game, {
  dialog: byId('hints'),
  openButton: byId('hints-open'),
  closeButton: byId('hints-close'),
  clueText: byId('hints-clue'),
  answer: byId('hints-answer'),
  reveal: byId('hint-reveal'),
  trim: byId('hint-trim'),
  solve: byId('hint-solve'),
});

const renderAll = (state) => {
  board.render(state);
  panel.render(state);
  keyboard.render(state);
  hints.render(state);
};

game.subscribe((state) => {
  renderAll(state);
  if (state.phase === Phase.COMPLETE && !winDialog.open) winDialog.showModal();
});

bindInput(game, keyboardEl);
bindClueFit(boardEl);

renderAll(game);
