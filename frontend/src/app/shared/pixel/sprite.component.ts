import { Component, computed, input } from '@angular/core';
import { SpriteName, SPRITES } from './sprites';

interface TonePath {
  tone: string;
  outline: string;
}

/** Flat pixel art. Only decoration: the text next to it has to say the same. */
@Component({
  selector: 'app-sprite',
  host: { 'aria-hidden': 'true', '[style.width.px]': 'size()', '[style.height.px]': 'height()' },
  template: `
    <svg [attr.viewBox]="viewBox()" shape-rendering="crispEdges">
      @for (path of paths(); track path.tone) {
        <path [attr.data-tone]="path.tone" [attr.d]="path.outline" />
      }
    </svg>
  `,
  styles: `
    :host {
      display: inline-block;
      flex: none;
      vertical-align: middle;
    }

    svg {
      display: block;
      width: 100%;
      height: 100%;
    }
  `,
})
export class SpriteComponent {
  readonly name = input<SpriteName>('bot');
  /** A picture that has no name, like a seller's monster. */
  readonly rows = input<readonly string[]>();
  /** The width in pixels. Multiples of 16 look sharpest, most pictures are 16 pixels wide. */
  readonly size = input(16);

  readonly pixels = computed(() => this.rows() ?? SPRITES[this.name()]);

  protected readonly viewBox = computed(
    () => `0 0 ${this.pixels()[0].length} ${this.pixels().length}`,
  );
  protected readonly height = computed(
    () => (this.size() * this.pixels().length) / this.pixels()[0].length,
  );
  protected readonly paths = computed(() => toPaths(this.pixels()));
}

/** One path per color, made of horizontal bars. */
function toPaths(rows: readonly string[]): TonePath[] {
  const outlines = new Map<string, string>();
  rows.forEach((row, y) => {
    for (const { 0: bar, index: x } of row.matchAll(/([^.])\1*/g)) {
      const outline = `M${x} ${y}h${bar.length}v1h-${bar.length}z`;
      outlines.set(bar[0], (outlines.get(bar[0]) ?? '') + outline);
    }
  });
  return [...outlines].map(([tone, outline]) => ({ tone, outline }));
}
