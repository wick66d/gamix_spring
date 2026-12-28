import {
  afterNextRender,
  afterRenderEffect,
  Component,
  DestroyRef,
  DOCUMENT,
  ElementRef,
  inject,
  input,
  signal,
  viewChild,
} from '@angular/core';
import { MarketType } from '../../core/models/catalog.model';
import { animate, bounce, prefersReducedMotion } from '../../shared/pixel/motion';
import { goods, island, Pose, shopkeeper, stall, STALL_SHADES } from '../../shared/pixel/stall';
import { VoxelComponent } from '../../shared/pixel/voxel.component';
import { drawVoxels, Face, visibleFaces, VoxelModel } from '../../shared/pixel/voxels';

/**
 * The stall is seen from the front right and from above, and turns a little towards the mouse. It always stays within
 * the same quarter of a turn, so its faces only have to be sorted when the scene changes.
 */
const YAW = -0.55;
const PITCH = 0.42;
const MOUSE_YAW = 0.3;
const MOUSE_PITCH = 0.08;

/** How high the goods fall from, and how deep the shopkeeper hides behind the counter. In cubes. */
const DROP = 10;
const HIDE = 10;

/** Enough for the eye, and only half the work of drawing every frame. */
const FRAMES_PER_SECOND = 30;

/** The picture of the home page. What is for sale and who sells it depends on the marketplace. */
@Component({
  selector: 'app-market-stall',
  imports: [VoxelComponent],
  host: { 'aria-hidden': 'true', '(pointerenter)': 'wave()', '(click)': 'wave()' },
  template: `
    <div class="floating">
      <app-voxel
        class="emblem"
        [name]="market() === 'INGAME' ? 'sword' : 'key'"
        [size]="64"
        [spin]="onScreen() ? 'always' : 'hover'"
      />
      <canvas #canvas></canvas>
    </div>
    <div class="shadow"></div>
  `,
  styleUrl: './market-stall.component.css',
})
export class MarketStallComponent {
  private readonly document = inject(DOCUMENT);
  private readonly canvas = viewChild.required<ElementRef<HTMLCanvasElement>>('canvas');

  readonly market = input.required<MarketType>();

  protected readonly onScreen = signal(false);

  /** What never changes is built only once. */
  private readonly scenery = new VoxelModel().add(island()).add(stall());
  private faces: Face[] = [];
  /** What the faces show right now, to notice when they have to be built again. */
  private shown = '';

  private yaw = YAW;
  private pitch = PITCH;
  private readonly target = { yaw: YAW, pitch: PITCH };

  private sinceFrame = 0;
  private sinceSwitch = 0;
  private waving = 0;
  private untilBlink = 2;

  constructor() {
    const cleanup = new AbortController();
    inject(DestroyRef).onDestroy(() => cleanup.abort());
    const still = prefersReducedMotion();

    afterRenderEffect(() => {
      this.market();
      this.sinceSwitch = still ? 1 : 0;
      this.waving = still ? 0 : 1.6;
      if (still) {
        this.draw();
      }
    });

    afterNextRender(() => {
      const canvas = this.canvas().nativeElement;
      const resize = new ResizeObserver(() => {
        canvas.width = Math.round(canvas.clientWidth * devicePixelRatio);
        canvas.height = Math.round(canvas.clientHeight * devicePixelRatio);
        this.draw();
      });
      resize.observe(canvas);
      cleanup.signal.addEventListener('abort', () => resize.disconnect());

      if (!still) {
        this.moveWhileOnScreen(canvas, cleanup.signal);
        this.document.addEventListener('pointermove', (event) => this.lookAt(event), cleanup);
      }
    });
  }

  protected wave(): void {
    this.waving = Math.max(this.waving, 1.2);
  }

  private moveWhileOnScreen(canvas: HTMLCanvasElement, cleanup: AbortSignal): void {
    let stop = () => {};
    const observer = new IntersectionObserver(([entry]) => {
      this.onScreen.set(entry.isIntersecting);
      stop();
      if (entry.isIntersecting) {
        stop = animate((seconds) => {
          this.sinceFrame += seconds;
          if (this.sinceFrame >= 1 / FRAMES_PER_SECOND) {
            this.move(this.sinceFrame);
            this.sinceFrame = 0;
          }
          return true;
        });
      }
    });
    observer.observe(canvas);
    cleanup.addEventListener('abort', () => {
      observer.disconnect();
      stop();
    });
  }

  private lookAt({ clientX, clientY, pointerType }: PointerEvent): void {
    if (pointerType === 'mouse') {
      this.target.yaw = YAW + (clientX / innerWidth - 0.5) * 2 * MOUSE_YAW;
      this.target.pitch = PITCH + (clientY / innerHeight - 0.5) * 2 * MOUSE_PITCH;
    }
  }

  private move(seconds: number): void {
    this.sinceSwitch += seconds;
    this.waving -= seconds;
    this.untilBlink -= seconds;
    if (this.untilBlink < -0.13) {
      this.untilBlink = 2 + Math.random() * 4;
    }

    const turn = this.target.yaw - this.yaw;
    const nod = this.target.pitch - this.pitch;
    const moves = Math.abs(turn) + Math.abs(nod) > 0.001;
    if (moves) {
      this.yaw += turn * Math.min(1, seconds * 5);
      this.pitch += nod * Math.min(1, seconds * 5);
    }
    if (moves || this.sceneKey() !== this.shown) {
      this.draw();
    }
  }

  private pose(): Pose {
    if (this.waving > 0) {
      return Math.floor(this.waving * 5) % 2 ? 'wave' : 'waveOut';
    }
    return this.untilBlink < 0 ? 'blink' : 'rest';
  }

  private lift = () => Math.round(DROP * (1 - bounce(this.sinceSwitch / 0.8)));
  private hidden = () => Math.round(HIDE * Math.max(0, 1 - this.sinceSwitch / 0.3) ** 2);

  private sceneKey = () => `${this.market()} ${this.pose()} ${this.lift()} ${this.hidden()}`;

  private draw(): void {
    const canvas = this.canvas().nativeElement;
    const context = canvas.getContext('2d');
    if (!context || !canvas.width) {
      return;
    }
    if (this.sceneKey() !== this.shown) {
      const scene = new VoxelModel()
        .add(this.scenery)
        .add(goods(this.market()), this.lift())
        .add(shopkeeper(this.market(), this.pose()), -this.hidden(), 1);
      this.faces = visibleFaces(scene.faces(), this.yaw);
      this.shown = this.sceneKey();
    }

    const { width, height } = canvas;
    const scale = Math.min(width / 41, height / 46);
    context.clearRect(0, 0, width, height);
    drawVoxels(
      context,
      this.faces,
      {
        yaw: this.yaw,
        pitch: this.pitch,
        scale,
        originX: width / 2,
        originY: scale * 33,
      },
      STALL_SHADES,
    );
  }
}
