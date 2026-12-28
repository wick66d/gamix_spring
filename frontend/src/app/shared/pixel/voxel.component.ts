import {
  afterRenderEffect,
  Component,
  computed,
  DestroyRef,
  ElementRef,
  inject,
  input,
  viewChild,
} from '@angular/core';
import { HoverAreaDirective } from './hover-area.directive';
import { animate, prefersReducedMotion } from './motion';
import { shadesOf } from './shades';
import { SpriteComponent } from './sprite.component';
import { SpriteName } from './sprites';
import { drawVoxels, Shades, Tone, visibleFaces, VoxelModel } from './voxels';

const FULL_TURN = Math.PI * 2;
const TURN_SECONDS = 2.8;
const CALM_TURN_SECONDS = 6;
/** The canvas is larger than the flat picture, because the model floats up and down on it. */
const ROOM = 1.5;

/**
 * Pixel art that becomes a solid object and spins, like an item lying on the ground in a voxel game. It does that while
 * the hover area around it is active. In between it is a normal flat picture, which costs nothing.
 */
@Component({
  selector: 'app-voxel',
  imports: [SpriteComponent],
  template: `
    <app-sprite [name]="name()" [rows]="rows()" [size]="size()" />
    <canvas #canvas aria-hidden="true" hidden></canvas>
  `,
  styles: `
    :host {
      position: relative;
      display: inline-block;
      flex: none;
      /* Without this a card stretches it to its own width, and the canvas inside with it. */
      width: fit-content;
    }

    app-sprite {
      display: block;
    }

    :host(.turning) app-sprite {
      visibility: hidden;
    }

    canvas {
      position: absolute;
      top: 50%;
      left: 50%;
      width: 150%;
      height: 150%;
      transform: translate(-50%, -50%);
      pointer-events: none;
    }
  `,
})
export class VoxelComponent {
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  private readonly area = inject(HoverAreaDirective, { optional: true });
  private readonly canvas = viewChild.required<ElementRef<HTMLCanvasElement>>('canvas');
  private readonly sprite = viewChild.required(SpriteComponent);

  readonly name = input<SpriteName>('bot');
  readonly rows = input<readonly string[]>();
  readonly size = input(48);
  /** once: also turns one time when it appears. always: never stops. */
  readonly spin = input<'hover' | 'once' | 'always'>('hover');

  private readonly faces = computed(() => {
    const pixels = this.sprite().pixels();
    const model = new VoxelModel();
    return model.sprite(pixels, [-pixels[0].length / 2, -pixels.length / 2, -1], 2).faces();
  });

  private yaw = 0;
  /** 0 is flat like the picture, 1 floats and is seen a little from above. */
  private rise = 0;
  private age = 0;
  private hasTurned = false;
  private stop?: () => void;

  constructor() {
    afterRenderEffect(() => {
      if (this.isSpinning() && !this.stop && !prefersReducedMotion()) {
        this.start();
      }
    });
    inject(DestroyRef).onDestroy(() => this.stop?.());
  }

  private isSpinning(): boolean {
    return (
      this.spin() === 'always' ||
      (this.spin() === 'once' && !this.hasTurned) ||
      (this.area?.active() ?? false)
    );
  }

  private start(): void {
    const canvas = this.canvas().nativeElement;
    const context = canvas.getContext('2d');
    if (!context) {
      return;
    }
    const pixels = Math.round(this.size() * ROOM * devicePixelRatio);
    canvas.width = pixels;
    canvas.height = pixels;
    const shades = this.readShades();
    canvas.hidden = false;
    this.host.classList.add('turning');

    this.stop = animate((seconds) => {
      if (this.advance(seconds)) {
        this.draw(context, pixels, shades);
        return true;
      }
      canvas.hidden = true;
      this.host.classList.remove('turning');
      this.stop = undefined;
      return false;
    });
  }

  /** Moves on by some time. Once the mouse is gone it finishes the turn, and returns false when it is flat again. */
  private advance(seconds: number): boolean {
    this.age += seconds;
    if (this.isSpinning()) {
      const duration = this.spin() === 'always' ? CALM_TURN_SECONDS : TURN_SECONDS;
      this.rise = Math.min(1, this.rise + seconds * 4);
      this.yaw += (seconds * FULL_TURN) / duration;
      // The last quarter is left for coming to rest.
      this.hasTurned ||= this.yaw > FULL_TURN * 0.75;
      this.yaw %= FULL_TURN;
      return true;
    }
    const left = FULL_TURN - this.yaw;
    this.yaw += Math.max(left * 6, 1) * seconds;
    this.rise = Math.max(0, Math.min(this.rise, left / 2));
    if (this.yaw >= FULL_TURN || this.yaw === 0) {
      this.yaw = 0;
      this.rise = 0;
      this.age = 0;
      return false;
    }
    return true;
  }

  private draw(
    context: CanvasRenderingContext2D,
    pixels: number,
    shades: Record<Tone, Shades>,
  ): void {
    const scale = pixels / ROOM / this.sprite().pixels()[0].length;
    context.clearRect(0, 0, pixels, pixels);
    drawVoxels(
      context,
      visibleFaces(this.faces(), this.yaw),
      {
        yaw: this.yaw,
        pitch: this.rise * 0.3,
        scale,
        originX: pixels / 2,
        originY: pixels / 2 - this.rise * scale * (1 + Math.sin(this.age * 3)),
      },
      shades,
    );
  }

  /** The browser has already worked out the colors for the flat picture, so light and dark mode are right here too. */
  private readShades(): Record<Tone, Shades> {
    const paths = this.host.querySelectorAll<SVGPathElement>('path[data-tone]');
    return Object.fromEntries(
      [...paths].map((path) => [path.dataset['tone'], shadesOf(getComputedStyle(path).fill)]),
    );
  }
}
