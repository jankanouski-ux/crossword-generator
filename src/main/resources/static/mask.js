const maskInput = document.getElementById('mask-query');
const maskList = document.getElementById('mask-list');

if (maskInput && maskList) {
  let timer = 0;

  const show = (text, empty) => {
    const item = document.createElement('li');
    item.className = empty ? 'mask__empty' : 'mask__word';
    item.textContent = text;
    maskList.appendChild(item);
  };

  const search = () => {
    const mask = maskInput.value.trim();
    maskList.replaceChildren();
    if (!mask) {
      return;
    }
    fetch('/words?mask=' + encodeURIComponent(mask))
      .then((response) => response.json())
      .then((data) => {
        if (maskInput.value.trim() !== mask) {
          return;
        }
        maskList.replaceChildren();
        if (!data.words.length) {
          show('Нет таких слов', true);
          return;
        }
        for (const word of data.words) {
          show(word, false);
        }
        if (data.more) {
          show('Показаны первые ' + data.words.length, true);
        }
      });
  };

  maskInput.addEventListener('input', () => {
    clearTimeout(timer);
    timer = setTimeout(search, 200);
  });
}
