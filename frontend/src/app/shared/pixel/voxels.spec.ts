import { visibleFaces, VoxelModel } from './voxels';

const cube = (x = 0, y = 0, z = 0) => new VoxelModel().set(x, y, z, 'G');
const sides = (model: VoxelModel, yaw: number) =>
  [...new Set(visibleFaces(model.faces(), yaw).map(({ side }) => side))].sort();

describe('VoxelModel', () => {
  it('gives a cube a face on every side except the bottom', () => {
    expect(cube().faces()).toHaveLength(5);
  });

  it('leaves out faces that are glued together', () => {
    expect(cube().set(1, 0, 0, 'G').faces()).toHaveLength(8);
  });

  it('stands pixel art upright, with the first line on top', () => {
    const tops = new VoxelModel()
      .sprite(['l.', 'GG'], [0, 0, 0], 1)
      .faces()
      .filter(({ side }) => side === 'top');

    expect(tops.map(({ x, y, tone }) => ({ x, y, tone }))).toEqual([
      { x: 0, y: 1, tone: 'l' },
      { x: 1, y: 0, tone: 'G' },
    ]);
  });

  it('moves another model and cuts off what would be below the floor', () => {
    const tower = new VoxelModel().box([0, 1, 0], [1, 3, 1], 'l');

    const sunk = new VoxelModel().add(tower, -2, 1).faces();

    expect(new Set(sunk.map(({ y }) => y))).toEqual(new Set([1]));
  });
});

describe('visibleFaces', () => {
  it('shows the front, the top and the side that is turned to the viewer', () => {
    expect(sides(cube(), -0.5)).toEqual(['front', 'right', 'top']);
    expect(sides(cube(), 0.5)).toEqual(['front', 'left', 'top']);
  });

  it('shows the back after half a turn', () => {
    expect(sides(cube(), Math.PI + 0.5)).toEqual(['back', 'right', 'top']);
  });

  it.each([-0.5, 0.5, Math.PI - 0.5, Math.PI + 0.5])(
    'draws near cubes after the ones they cover, turned by %f',
    (yaw) => {
      const row = new VoxelModel().box([0, 0, 0], [1, 1, 4], 'G');

      const order = visibleFaces(row.faces(), yaw)
        .filter(({ side }) => side === 'top')
        .map(({ z }) => z);

      const facesFront = Math.cos(yaw) > 0;
      expect(order).toEqual(facesFront ? [0, 1, 2, 3] : [3, 2, 1, 0]);
    },
  );
});
