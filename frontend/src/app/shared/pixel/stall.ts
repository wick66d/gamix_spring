import { MarketType } from '../../core/models/catalog.model';
import { Shades, Tone, VoxelModel } from './voxels';

// The scene on the home page: a market stall on a small floating island.
// In-game goods are sold by a player, digital goods by the robot, just like the two ways to deliver.

const shades = (front: string, side: string, top: string): Shades => ({ front, side, top });

/** From dark to light. Fixed colors, because the stall always stands on the green. */
export const STALL_SHADES: Record<Tone, Shades> = {
  '#': shades('#0b3b1d', '#072a14', '#12522a'),
  d: shades('#0f6b2c', '#0b5222', '#17803a'),
  G: shades('#2fa653', '#1f8a40', '#4cbd68'),
  g: shades('#5cc777', '#45ad60', '#74d68b'),
  l: shades('#8fdda0', '#6fc685', '#b4efbb'),
  m: shades('#c3f0ca', '#a2dcad', '#dcf8df'),
  w: shades('#ffffff', '#d3efd8', '#ffffff'),
};

/** Looks random, but is the same on every visit. */
const noise = (x: number, z: number) => Math.abs(Math.sin(x * 127.1 + z * 311.7) * 43758.5453) % 1;

/** An oval with straightened sides. */
const inside = (x: number, z: number, shrink: number) =>
  Math.abs((x + 0.5) / (18 - shrink)) ** 3 + Math.abs((z + 0.5) / (14 - shrink)) ** 3 < 1;

export function island(): VoxelModel {
  const model = new VoxelModel();
  // The ground gets narrower towards the bottom.
  for (let depth = 1; depth <= 9; depth++) {
    const tone = depth < 2 ? 'G' : depth < 5 ? 'd' : '#';
    model.box([-18, -depth, -14], [36, 1, 28], (x, _, z) =>
      inside(x, z, depth * 1.1 + noise(x >> 1, z >> 1) * depth * 0.6) ? tone : null,
    );
  }
  // Grass with darker spots, and a path to the counter.
  model.box([-18, 0, -14], [36, 1, 28], (x, _, z) => {
    if (!inside(x, z, 0)) {
      return null;
    }
    if (z > 4 && Math.abs(x + 0.5 + (z > 9 ? 1 : 0)) < 4) {
      return (x + z) % 2 ? 'w' : 'm';
    }
    return noise(x, z) > 0.86 ? 'g' : 'l';
  });
  const tufts = [
    [-16, 1],
    [-6, 10],
    [13, 7],
    [15, 1],
    [-15, -5],
    [9, 11],
    [14, -7],
  ];
  for (const [x, z] of tufts) {
    model.box([x, 1, z], [1, 2, 1], 'g').set(x + 1, 1, z, 'g');
  }
  return model.box([12, 1, 9], [1, 1, 1], 'g').box([12, 2, 9], [1, 1, 1], 'w');
}

export function stall(): VoxelModel {
  const model = new VoxelModel();
  for (const x of [-11, 10]) {
    model.box([x, 1, 4], [1, 23, 1], 'w').box([x, 1, -7], [1, 27, 1], 'w');
  }
  // Back wall with two shelves full of small things.
  model.box([-10, 1, -7], [20, 23, 1], 'd');
  for (const y of [7, 13, 19]) {
    model.box([-10, y, -6], [20, 1, 2], '#');
    model.box([-10, y + 1, -6], [20, 3, 1], (x, j) =>
      noise(x >> 1, y) > 0.35 && j - y <= 1 + 2 * noise(x >> 1, y + 1)
        ? 'lGmg'[(x >> 1) & 3]
        : null,
    );
  }
  // Counter
  model.box([-11, 1, 3], [22, 5, 2], (x) => ((x + 11) % 4 === 3 ? 'l' : 'w'));
  model.box([-12, 6, 1], [24, 1, 5], 'l');
  // Striped roof that slopes to the front, with a scalloped edge.
  const stripe = (x: number): Tone => (Math.floor((x + 12) / 3) % 2 ? 'w' : 'd');
  for (let z = -8; z <= 7; z++) {
    model.box([-12, 28 - Math.round(((z + 8) / 15) * 4), z], [24, 1, 1], stripe);
  }
  return model.box([-12, 22, 7], [24, 2, 1], (x, y) =>
    y === 22 && (x + 12) % 3 !== 1 ? null : stripe(x),
  );
}

export type Pose = 'rest' | 'blink' | 'wave' | 'waveOut';

/** Both hands rest on the counter, or one of them waves. */
function arms(model: VoxelModel, pose: Pose, sleeve: Tone, hand: Tone): VoxelModel {
  model.box([4, 5, -2], [2, 3, 2], sleeve).box([4, 7, 0], [2, 1, 2], sleeve);
  model.box([4, 7, 2], [2, 1, 2], hand);
  if (pose === 'wave' || pose === 'waveOut') {
    const out = pose === 'waveOut' ? 1 : 0;
    return model
      .box([-7, 6, -1], [3, 2, 2], sleeve)
      .box([-8, 8, -1], [2, 2, 2], sleeve)
      .box([-8 - out, 10, -1], [2, 2, 2], sleeve)
      .box([-8 - 2 * out, 12, -1], [2, 2, 2], hand);
  }
  model.box([-6, 5, -2], [2, 3, 2], sleeve).box([-6, 7, 0], [2, 1, 2], sleeve);
  return model.box([-6, 7, 2], [2, 1, 2], hand);
}

export function robot(pose: Pose): VoxelModel {
  const model = new VoxelModel();
  model.box([-4, 1, -4], [8, 7, 4], 'G');
  // The head, with a screen for a face.
  model.box([-5, 8, -5], [10, 8, 6], 'l').box([-4, 10, 1], [8, 5, 1], '#');
  const height = pose === 'blink' ? 1 : 3;
  model.box([-3, 11, 1], [2, height, 1], 'w').box([1, 11, 1], [2, height, 1], 'w');
  model.box([-6, 11, -3], [1, 3, 2], 'G').box([5, 11, -3], [1, 3, 2], 'G');
  model.box([-1, 16, -2], [2, 1, 2], '#').box([-1, 17, -2], [2, 2, 2], 'w');
  return arms(model, pose, 'G', 'l');
}

export function player(pose: Pose): VoxelModel {
  const model = new VoxelModel();
  model.box([-4, 1, -4], [8, 7, 4], 'G').box([-4, 7, -4], [8, 1, 5], 'd');
  model.box([-4, 8, -4], [8, 6, 5], 'm');
  const height = pose === 'blink' ? 1 : 2;
  model.box([-2, 10, 0], [1, height, 1], '#').box([1, 10, 0], [1, height, 1], '#');
  // A hat with a wide brim.
  model.box([-7, 14, -7], [14, 1, 10], (x, _, z) =>
    Math.abs(x + 0.5) + Math.abs(z + 2) < 11 ? 'd' : null,
  );
  model.box([-4, 15, -4], [8, 1, 5], '#').box([-4, 16, -4], [8, 2, 5], 'd');
  model.box([-3, 18, -3], [6, 1, 3], 'd');
  return arms(model, pose, 'G', 'm');
}

export function goods(market: MarketType): VoxelModel {
  const model = new VoxelModel();
  if (market === 'INGAME') {
    // Two piles of coins and a potion on the counter.
    model.box([-10, 7, 2], [3, 5, 3], (_, y) => (y % 2 ? 'w' : 'l'));
    model.box([-7, 7, 3], [3, 2, 3], (_, y) => (y % 2 ? 'w' : 'l'));
    model.box([6, 7, 2], [4, 3, 3], 'G').box([6, 10, 2], [4, 1, 3], 'm');
    model.box([7, 11, 3], [2, 2, 1], 'm').box([7, 13, 3], [2, 1, 1], '#');
    // An open treasure chest.
    model.box([-16, 1, 5], [8, 4, 5], (_, y) => (y === 4 ? '#' : 'd'));
    model.box([-15, 4, 6], [6, 1, 3], (x, _, z) => (noise(x, z) > 0.5 ? 'w' : 'l'));
    model.box([-14, 5, 6], [3, 1, 2], 'w').set(-11, 5, 7, 'l');
    model.box([-16, 5, 3], [8, 5, 2], (x, y) => (x === -16 || x === -9 || y === 9 ? '#' : 'd'));
    return model.box([-13, 3, 10], [2, 2, 1], 'w');
  }
  // A present and three boxed games on the counter.
  model.box([-10, 7, 2], [5, 4, 3], (x) => (x === -8 ? 'w' : 'G'));
  model.box([-10, 11, 2], [5, 1, 3], (x) => (x === -8 ? 'w' : 'd'));
  model.box([-9, 12, 3], [1, 1, 1], 'w').box([-7, 12, 3], [1, 1, 1], 'w');
  model
    .box([6, 7, 2], [2, 6, 3], 'w')
    .box([8, 7, 2], [2, 6, 3], 'd')
    .box([8, 9, 5], [2, 1, 1], 'l');
  // An arcade machine with a small alien on its screen.
  model.box([-17, 1, 2], [8, 15, 6], 'd').box([-17, 16, 2], [8, 3, 7], 'w');
  model.box([-16, 17, 8], [6, 1, 1], 'G');
  model.box([-17, 1, 8], [8, 6, 2], 'd').box([-17, 7, 8], [8, 1, 3], 'l');
  model.set(-15, 8, 9, '#').set(-15, 9, 9, 'w').set(-12, 8, 9, 'w').set(-11, 8, 10, 'w');
  const alien = ['..w..w..', '...ww...', '..wwww..', '.w.ww.w.', '..w..w..'];
  return model
    .box([-16, 9, 7], [6, 6, 1], '#')
    .box([-17, 9, 7], [8, 5, 1], (x, y) => (alien[13 - y][x + 17] === 'w' ? 'w' : '#'));
}

export const shopkeeper = (market: MarketType, pose: Pose) =>
  market === 'INGAME' ? player(pose) : robot(pose);
