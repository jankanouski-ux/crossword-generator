/**
 * Экранная клавиатура: после подсказки прячет все буквы, кроме тех, которых слову ещё не хватает.
 * Место спрятанной клавиши остаётся, поэтому раскладка не прыгает.
 */

export class KeyboardView {
  #keys;

  /** @param {HTMLElement} keyboardEl */
  constructor(keyboardEl) {
    this.#keys = [...keyboardEl.querySelectorAll('.key[data-key]')];
  }

  render(game) {
    for (const key of this.#keys) {
      key.classList.toggle('is-hidden', !game.isKeyAvailable(key.dataset.key));
    }
  }
}
