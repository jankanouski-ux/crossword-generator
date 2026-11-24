/**
 * Окно печати. Предпросмотр — тот же адрес, что и скачивание, без заголовка
 * «сохранить файл». По «Скачать PDF» закрываются и окно, и боковое меню.
 */

export class PrintDialog {
  #dialog;
  #form;
  #preview;
  #download;

  /**
   * @param {{dialog: HTMLDialogElement, openButton: HTMLButtonElement, closeButton: HTMLButtonElement,
   *          form: HTMLFormElement, preview: HTMLIFrameElement, download: HTMLAnchorElement}} elements
   */
  constructor(elements) {
    this.#dialog = elements.dialog;
    this.#form = elements.form;
    this.#preview = elements.preview;
    this.#download = elements.download;

    elements.openButton.addEventListener('click', () => this.#open());
    elements.closeButton.addEventListener('click', () => this.#dialog.close());
    this.#dialog.addEventListener('click', (event) => {
      if (event.target === this.#dialog) this.#dialog.close();
    });
    this.#form.addEventListener('change', () => this.#refresh());
    this.#form.addEventListener('submit', (event) => event.preventDefault());
    this.#download.addEventListener('click', () => this.#closeAll());
  }

  #closeAll() {
    this.#dialog.close();
    const menu = document.getElementById('menu-toggle');
    if (menu instanceof HTMLInputElement) menu.checked = false;
  }

  #open() {
    this.#dialog.showModal();
    this.#refresh();
  }

  #refresh() {
    const data = new FormData(this.#form);
    const query = new URLSearchParams();
    query.set('orientation', data.get('orientation') === 'landscape' ? 'landscape' : 'portrait');
    query.set('logo', data.get('hideLogo') ? 'false' : 'true');
    query.set('mono', data.get('mono') ? 'true' : 'false');

    this.#download.href = `/gameboard/export.pdf?${query}&download=true`;
    query.set('t', String(Date.now()));
    this.#preview.src = `/gameboard/export.pdf?${query}`;
  }
}
