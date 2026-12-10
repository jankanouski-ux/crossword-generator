export class KeyboardView {
  #keys;

  constructor(keyboardEl) {
    this.#keys = [...keyboardEl.querySelectorAll('.key[data-key]')];
  }

  render(game) {
    for (const key of this.#keys) {
      const available = game.isKeyAvailable(key.dataset.key);
      key.classList.toggle('is-hidden', !available);
      key.disabled = !available;
    }
  }
}
