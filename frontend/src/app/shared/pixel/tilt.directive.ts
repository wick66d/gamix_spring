import { Directive, ElementRef, inject } from '@angular/core';
import { HoverAreaDirective } from './hover-area.directive';

const MAX_DEGREES = 7;

/** Leans a card towards the mouse, as if it were lying on a cushion. The stylesheet turns the angles into 3D. */
@Directive({
  selector: '[appTilt]',
  hostDirectives: [HoverAreaDirective],
  host: { '(pointermove)': 'lean($event)', '(pointerleave)': 'straighten()' },
})
export class TiltDirective {
  private readonly card = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;

  protected lean(event: PointerEvent): void {
    if (event.pointerType === 'touch') {
      return;
    }
    const { left, top, width, height } = this.card.getBoundingClientRect();
    // -1 at the left or upper edge, 1 at the right or lower one
    const x = ((event.clientX - left) / width) * 2 - 1;
    const y = ((event.clientY - top) / height) * 2 - 1;
    this.card.style.setProperty('--lean-x', `${(-y * MAX_DEGREES).toFixed(1)}deg`);
    this.card.style.setProperty('--lean-y', `${(x * MAX_DEGREES).toFixed(1)}deg`);
  }

  protected straighten(): void {
    this.card.style.removeProperty('--lean-x');
    this.card.style.removeProperty('--lean-y');
  }
}
