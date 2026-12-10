export class HintsDialog {
  #game;
  #dialog;
  #openButton;
  #clueText;
  #answer;
  #trimButton;

  constructor(game, elements) {
    this.#game = game;
    this.#dialog = elements.dialog;
    this.#openButton = elements.openButton;
    this.#clueText = elements.clueText;
    this.#answer = elements.answer;
    this.#trimButton = elements.trim;

    this.#openButton.addEventListener('click', () => this.#open());
    elements.closeButton.addEventListener('click', () => this.#dialog.close());
    this.#dialog.addEventListener('click', (event) => {
      if (event.target === this.#dialog) this.#dialog.close();
    });

    this.#bindAction(elements.reveal, () => game.revealLetter());
    this.#bindAction(elements.trim, () => game.trimKeyboard());
    this.#bindAction(elements.solve, () => game.revealAnswer());
  }

  render(game) {
    this.#openButton.disabled = !game.canUseHints;
  }

  #bindAction(button, action) {
    button.addEventListener('click', () => {
      this.#dialog.close();
      action();
    });
  }

  #open() {
    const game = this.#game;
    const entry = game.activeEntry;
    if (!game.canUseHints || entry === null) return;

    this.#clueText.textContent = entry.clue;
    this.#trimButton.disabled = game.isKeyboardTrimmed;
    this.#answer.replaceChildren(
      ...game.slotsOf(entry).map((slot) => {
        const el = document.createElement('span');
        el.className = 'answer__slot';
        el.textContent = slot.char;
        el.classList.toggle('is-locked', slot.locked);
        return el;
      }),
    );

    this.#dialog.showModal();
  }
}
