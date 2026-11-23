/**
 * Один размер шрифта для заданий во всех клетках поля.
 *
 * Подбираем наибольший размер, при котором самое длинное задание всё ещё
 * помещается в свою клетку, и записываем его в --clue-font на поле. Пересчёт
 * идёт при каждом изменении размера поля и после загрузки шрифтов.
 */

const MAX_SIZE = 15;
const MIN_SIZE = 3;
const PRECISION = 0.25;
const TOLERANCE = 0.5;

/** @param {HTMLElement} boardEl */
export function bindClueFit(boardEl) {
  const clues = [...boardEl.querySelectorAll('.board__clue')];
  if (clues.length === 0) return;

  const ranges = clues.map((el) => {
    const range = document.createRange();
    range.selectNodeContents(el);
    return range;
  });

  const setSize = (size) => boardEl.style.setProperty('--clue-font', `${size}px`);

  const fitsAt = (size) => {
    setSize(size);
    return clues.every((el, i) => {
      const style = getComputedStyle(el);
      const width = el.clientWidth - parseFloat(style.paddingLeft) - parseFloat(style.paddingRight);
      const height = el.clientHeight - parseFloat(style.paddingTop) - parseFloat(style.paddingBottom);
      const text = ranges[i].getBoundingClientRect();
      return text.width <= width + TOLERANCE && text.height <= height + TOLERANCE;
    });
  };

  const fit = () => {
    boardEl.classList.remove('is-breaking');

    if (!fitsAt(MIN_SIZE)) {
      // Даже на минимуме длинное слово не влезает целиком: разрешаем переносить где угодно.
      boardEl.classList.add('is-breaking');
      if (!fitsAt(MIN_SIZE)) {
        setSize(MIN_SIZE);
        return;
      }
    }

    let low = MIN_SIZE;
    let high = MAX_SIZE;
    if (fitsAt(high)) {
      setSize(high);
      return;
    }
    while (high - low > PRECISION) {
      const mid = (low + high) / 2;
      if (fitsAt(mid)) low = mid;
      else high = mid;
    }
    setSize(low);
  };

  let frame = 0;
  const schedule = () => {
    cancelAnimationFrame(frame);
    frame = requestAnimationFrame(fit);
  };

  new ResizeObserver(schedule).observe(boardEl);
  document.fonts?.ready.then(schedule);
}
