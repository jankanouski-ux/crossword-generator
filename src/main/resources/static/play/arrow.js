const SVG_NS = 'http://www.w3.org/2000/svg';

const STROKE = 0.022;
const HEAD = 0.11;
const STRAIGHT_REACH = 0.27;
const SHIFT = 0.2;
const STUB = 0.15;
const RUN = 0.32;

const DIAGONAL_STEP = 0.2;
const DIAGONAL_RUN_FORWARD = 0.3;
const DIAGONAL_RUN_BACK = 0.2;

const point = (x, y) => ({ x, y });
const move = (p, v, k) => point(p.x + v.x * k, p.y + v.y * k);

function diagonalPoints(toStart, along, dot) {
  const corner = point((1 + toStart.x) / 2, (1 + toStart.y) / 2);
  const bend = move(move(corner, point(toStart.x, 0), DIAGONAL_STEP), point(0, toStart.y), DIAGONAL_STEP);
  const run = dot > 0 ? DIAGONAL_RUN_FORWARD : DIAGONAL_RUN_BACK;
  return [corner, bend, move(bend, along, run)];
}

export function arrowPoints(toStart, along) {
  const orthogonal = toStart.x === 0 || toStart.y === 0;
  const dot = toStart.x * along.x + toStart.y * along.y;

  if (!orthogonal) return diagonalPoints(toStart, along, dot);

  const edge = move(point(0.5, 0.5), toStart, 0.5);

  if (dot === 0) {
    const base = move(edge, along, -SHIFT);
    const turn = move(base, toStart, STUB);
    return [base, turn, move(turn, along, RUN)];
  }

  return [edge, move(edge, toStart, STRAIGHT_REACH)];
}

function svg(name, attributes) {
  const el = document.createElementNS(SVG_NS, name);
  for (const [key, value] of Object.entries(attributes)) el.setAttribute(key, value);
  return el;
}

function arrowShapes(points) {
  const tip = points.at(-1);
  const prev = points.at(-2);
  const length = Math.hypot(tip.x - prev.x, tip.y - prev.y);
  const dir = point((tip.x - prev.x) / length, (tip.y - prev.y) / length);
  const normal = point(-dir.y, dir.x);

  const headBase = move(tip, dir, -HEAD);
  const wingA = move(headBase, normal, HEAD * 0.5);
  const wingB = move(headBase, normal, -HEAD * 0.5);

  const line = [...points.slice(0, -1), move(tip, dir, -HEAD * 0.5)];
  const format = (p) => `${p.x.toFixed(3)},${p.y.toFixed(3)}`;

  return [
    svg('polyline', {
      points: line.map(format).join(' '),
      fill: 'none',
      stroke: 'currentColor',
      'stroke-width': STROKE,
      'stroke-linecap': 'round',
      'stroke-linejoin': 'round',
    }),
    svg('polygon', {
      points: [tip, wingA, wingB].map(format).join(' '),
      fill: 'currentColor',
    }),
  ];
}

const sign = (value) => Math.sign(value);

export function buildArrow(entry) {
  const [first] = entry.cells;
  const toStart = point(sign(first.col - entry.clueCol), sign(first.row - entry.clueRow));
  const along = point(entry.step.col, entry.step.row);

  const root = svg('svg', {
    viewBox: '-1 -1 3 3',
    preserveAspectRatio: 'none',
    'aria-hidden': 'true',
    class: 'board__arrow',
  });
  root.append(...arrowShapes(arrowPoints(toStart, along)));
  return root;
}
