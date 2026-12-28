import { Shades } from './voxels';

/** A light green, the color of the light from above. */
const LIGHT = [170, 235, 185];

/** Turns "rgb(26, 143, 63)" into the three shades of a cube. */
export function shadesOf(color: string): Shades {
  const channels = color
    .match(/\d+(\.\d+)?/g)
    ?.slice(0, 3)
    .map(Number) ?? [0, 0, 0];
  const rgb = (change: (channel: number, index: number) => number) =>
    `rgb(${channels.map((channel, index) => Math.round(change(channel, index))).join(' ')})`;
  return {
    front: rgb((channel) => channel),
    side: rgb((channel) => channel * 0.7),
    top: rgb((channel, index) => Math.max(channel, channel + (LIGHT[index] - channel) * 0.25)),
  };
}
