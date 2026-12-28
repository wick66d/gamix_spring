/**
 * A tiny 3D engine for cubes: pixel art with depth. It has no camera lens, so near and far cubes are equally large,
 * like in old isometric games.
 *
 * x goes to the right, y goes up and z comes towards the viewer. One cube is 1 × 1 × 1.
 */
export type Tone = string;
export type Position = readonly [x: number, y: number, z: number];
export type Size = readonly [width: number, height: number, depth: number];

/** The colors of one tone. Light comes from above: tops are the brightest, the sides are in the shade. */
export interface Shades {
  front: string;
  side: string;
  top: string;
}

export interface View {
  /** How far the model is turned around its upright axis, in radians. 0 shows its front. */
  yaw: number;
  /** How far the viewer looks down on it, in radians. */
  pitch: number;
  /** The size of a cube in pixels. */
  scale: number;
  /** Where the position 0, 0, 0 lands on the canvas. */
  originX: number;
  originY: number;
}

interface Cube {
  x: number;
  y: number;
  z: number;
  tone: Tone;
}

type Side = 'front' | 'back' | 'left' | 'right' | 'top';

export interface Face extends Cube {
  side: Side;
}

const NEIGHBORS: Record<Side, Position> = {
  front: [0, 0, 1],
  back: [0, 0, -1],
  left: [-1, 0, 0],
  right: [1, 0, 0],
  top: [0, 1, 0],
};
const SIDES = Object.keys(NEIGHBORS) as Side[];

/** One number per position, because a Map finds numbers faster than texts. Works from -512 to 511. */
const key = (x: number, y: number, z: number) =>
  x + 512 + (y + 512) * 1024 + (z + 512) * 1024 * 1024;

export class VoxelModel {
  private readonly cubes = new Map<number, Cube>();

  set(x: number, y: number, z: number, tone: Tone): this {
    this.cubes.set(key(x, y, z), { x, y, z, tone });
    return this;
  }

  /** A block that starts at the position. The tone can differ per cube, and null leaves a cube out. */
  box(
    [x, y, z]: Position,
    [width, height, depth]: Size,
    tone: Tone | ((x: number, y: number, z: number) => Tone | null),
  ): this {
    for (let i = x; i < x + width; i++) {
      for (let j = y; j < y + height; j++) {
        for (let k = z; k < z + depth; k++) {
          const color = typeof tone === 'string' ? tone : tone(i, j, k);
          if (color) {
            this.set(i, j, k, color);
          }
        }
      }
    }
    return this;
  }

  /** Pixel art as an upright plate. The position is its lower left corner. */
  sprite(rows: readonly string[], [x, y, z]: Position, depth: number): this {
    rows.forEach((row, line) =>
      [...row].forEach((tone, column) => {
        if (tone !== '.') {
          this.box([x + column, y + rows.length - 1 - line, z], [1, 1, depth], tone);
        }
      }),
    );
    return this;
  }

  /** Puts another model into this one, moved up or down. Cubes that would end up below the floor are left out. */
  add(other: VoxelModel, up = 0, floor = -Infinity): this {
    for (const { x, y, z, tone } of other.cubes.values()) {
      if (y + up >= floor) {
        this.set(x, y + up, z, tone);
      }
    }
    return this;
  }

  /** The faces that aren't glued to a neighbor. Undersides are left out, because nobody looks from below. */
  faces(): Face[] {
    const faces: Face[] = [];
    for (const cube of this.cubes.values()) {
      for (const side of SIDES) {
        const [dx, dy, dz] = NEIGHBORS[side];
        if (!this.cubes.has(key(cube.x + dx, cube.y + dy, cube.z + dz))) {
          faces.push({ ...cube, side });
        }
      }
    }
    return faces;
  }
}

/**
 * The faces this side of the model shows, from far to near. Drawn in this order, near ones cover far ones.
 * The result only changes when the model turns past a quarter: at 0, 90, 180 and 270 degrees.
 */
export function visibleFaces(faces: readonly Face[], yaw: number): Face[] {
  const sideways: Side = Math.sin(yaw) > 0 ? 'left' : 'right';
  const facing: Side = Math.cos(yaw) > 0 ? 'front' : 'back';
  const towardsX = sideways === 'left' ? -1 : 1;
  const towardsZ = facing === 'front' ? 1 : -1;
  // A cube can only cover cubes that are further away along all three axes, so comparing the sums is enough.
  const nearness = ({ x, y, z }: Face) => towardsX * x + y + towardsZ * z;

  return faces
    .filter(({ side }) => side === 'top' || side === sideways || side === facing)
    .sort((a, b) => nearness(a) - nearness(b));
}

interface Step {
  x: number;
  y: number;
}

/** The corners of a face on the canvas, seen from the corner it starts at. */
function corners(across: Step, along: Step): Step[] {
  // Half a pixel larger on each side, otherwise thin lines shine through between the faces.
  const area = Math.abs(across.x * along.y - across.y * along.x);
  const wider = Math.min(0.5, (0.5 * Math.hypot(along.x, along.y)) / area);
  const longer = Math.min(0.5, (0.5 * Math.hypot(across.x, across.y)) / area);
  return [
    [-wider, -longer],
    [1 + wider, -longer],
    [1 + wider, 1 + longer],
    [-wider, 1 + longer],
  ].map(([a, b]) => ({ x: a * across.x + b * along.x, y: a * across.y + b * along.y }));
}

/** Draws the result of {@link visibleFaces}. */
export function drawVoxels(
  context: CanvasRenderingContext2D,
  faces: readonly Face[],
  { yaw, pitch, scale, originX, originY }: View,
  shades: Record<Tone, Shades>,
): void {
  // How far one step to the right, up and towards the viewer moves on the canvas.
  const down = Math.sin(pitch) * scale;
  const right = { x: Math.cos(yaw) * scale, y: -Math.sin(yaw) * down };
  const up = { x: 0, y: -Math.cos(pitch) * scale };
  const near = { x: Math.sin(yaw) * scale, y: Math.cos(yaw) * down };

  const facing = corners(right, up);
  const sideways = corners(near, up);
  const above = corners(right, near);

  for (const { x, y, z, tone, side } of faces) {
    const startX = side === 'right' ? x + 1 : x;
    const startY = side === 'top' ? y + 1 : y;
    const startZ = side === 'front' ? z + 1 : z;
    const left = originX + startX * right.x + startZ * near.x;
    const top = originY + startX * right.y + startY * up.y + startZ * near.y;

    const isFacing = side === 'front' || side === 'back';
    const shape = side === 'top' ? above : isFacing ? facing : sideways;
    const shade = shades[tone];
    context.fillStyle = side === 'top' ? shade.top : isFacing ? shade.front : shade.side;
    context.beginPath();
    for (const corner of shape) {
      context.lineTo(left + corner.x, top + corner.y);
    }
    context.fill();
  }
}
