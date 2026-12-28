/**
 * Draws a small monster for everyone who has no picture. The same id always gets the same monster, so buyers recognize
 * a seller again. It is put together from the parts below, which only hold the left half: the right half mirrors it.
 */
const HORNS = [
  ['.......', '.......'],
  ['..x....', '..xx...'],
  ['.x.....', '.xx....'],
  ['......x', '......x'],
  ['...x...', '...x...'],
  ['xx.....', '.xx....'],
  ['....x..', '...xx..'],
];
const HEADS = [
  ['...xxxx', '..xxxxx', '.xxxxxx', '.xxxxxx', '.xxxxxx', '.xxxxxx', '..xxxxx'],
  ['..xxxxx', '.xxxxxx', '.xxxxxx', '.xxxxxx', '.xxxxxx', '.xxxxxx', '.xxxxxx'],
  ['....xxx', '...xxxx', '..xxxxx', '.xxxxxx', '.xxxxxx', '..xxxxx', '...xxxx'],
  ['..xxxxx', '..xxxxx', '.xxxxxx', 'xxxxxxx', 'xxxxxxx', '.xxxxxx', '..xxxxx'],
];
const ARMS = [
  ['', '', ''],
  ['x', 'x', ''],
  ['', 'x', 'x'],
  ['x', 'x', 'x'],
];
const LEGS = [
  ['...xxxx', '...xx..', '..xx...'],
  ['..xxxxx', '..x.xx.', '..x.xx.'],
  ['.xxxxxx', '.xx.xx.', '.x...x.'],
  ['..xxxxx', '...xxxx', '....xx.'],
  ['...xxxx', '..xx.xx', '.xx...x'],
];
/** Rows and columns of the left eye, seen from the top left corner of the head. */
const EYES = [
  {
    white: [
      [2, 3],
      [2, 4],
      [3, 3],
      [3, 4],
    ],
    black: [[3, 4]],
  },
  {
    white: [
      [2, 4],
      [3, 4],
    ],
    black: [],
  },
  {
    white: [],
    black: [
      [2, 3],
      [2, 4],
      [3, 3],
      [3, 4],
    ],
  },
  {
    white: [
      [2, 3],
      [2, 4],
      [2, 5],
      [3, 3],
      [3, 4],
      [3, 5],
    ],
    black: [[3, 4]],
  },
];
const MOUTHS = [
  [],
  [
    [5, 5],
    [5, 6],
  ],
  [
    [5, 4],
    [5, 5],
    [5, 6],
  ],
  [[5, 6]],
];

/** Spreads similar ids over all numbers (FNV-1a). */
function hash(text: string): number {
  let value = 0x811c9dc5;
  for (const character of text) {
    value = Math.imul(value ^ character.charCodeAt(0), 0x01000193);
  }
  return (value ^ (value >>> 15)) >>> 0;
}

export function creature(id: string): string[] {
  let seed = hash(id);
  const pick = <T>(options: readonly T[]): T => {
    const option = options[seed % options.length];
    seed = Math.imul(seed ^ (seed >>> 13), 0x5bd1e995) >>> 0;
    return option;
  };

  const horns = pick(HORNS);
  const head = pick(HEADS);
  const arms = pick(ARMS);
  const legs = pick(LEGS);
  const eyes = pick(EYES);
  const mouth = pick(MOUTHS);
  const [skin, pattern] = pick(['lG', 'Gl', 'lw', 'GG', 'll']);

  // 16 × 16 with a free border, so that there is room for the outline.
  const pixels = Array.from({ length: 16 }, () => Array<string>(16).fill('.'));
  const paint = (row: number, column: number, tone: string) => {
    pixels[row][column + 1] = tone;
    pixels[row][14 - column] = tone;
  };
  const isBody = (row: number, column: number) => 'Glw'.includes(pixels[row]?.[column] ?? '.');

  [...horns, ...head, ...legs].forEach((half, line) =>
    [...half].forEach((part, column) => {
      if (part === 'x') {
        paint(
          line + 2,
          column,
          line < 2 || line > 8 || (line === 7 && column > 3) ? pattern : skin,
        );
      }
    }),
  );
  arms.forEach((arm, line) => arm && paint(line + 7, 0, pattern));

  const outline: [number, number][] = [];
  for (let row = 0; row < 16; row++) {
    for (let column = 0; column < 16; column++) {
      const touches =
        isBody(row - 1, column) ||
        isBody(row + 1, column) ||
        isBody(row, column - 1) ||
        isBody(row, column + 1);
      if (!isBody(row, column) && touches) {
        outline.push([row, column]);
      }
    }
  }
  outline.forEach(([row, column]) => (pixels[row][column] = '#'));

  eyes.white.forEach(([row, column]) => paint(row + 4, column, 'w'));
  eyes.black.forEach(([row, column]) => paint(row + 4, column, '#'));
  mouth.forEach(([row, column]) => paint(row + 4, column, '#'));
  return pixels.map((row) => row.join(''));
}
