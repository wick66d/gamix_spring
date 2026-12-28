import { creature } from './creature';
import { SPRITES } from './sprites';

const ids = Array.from({ length: 200 }, (_, index) => `8a2d1844-a035-4299-963a-${index}`);

describe('SPRITES', () => {
  it.each(Object.entries(SPRITES))('%s has equally long lines and only known colors', (_, rows) => {
    expect(new Set(rows.map((row) => row.length)).size).toBe(1);
    expect(rows.join('')).toMatch(/^[.#Glwc]+$/);
  });
});

describe('creature', () => {
  it('always draws the same monster for the same id', () => {
    expect(creature(ids[0])).toEqual(creature(ids[0]));
  });

  it('rarely draws the same monster for two ids', () => {
    const different = new Set(ids.map((id) => creature(id).join()));

    expect(different.size).toBeGreaterThan(190);
  });

  it('fills a square of 16 pixels and looks the same on both sides', () => {
    for (const rows of ids.map(creature)) {
      expect(rows).toHaveLength(16);
      for (const row of rows) {
        expect(row).toHaveLength(16);
        expect([...row].reverse().join('')).toBe(row);
      }
    }
  });
});
