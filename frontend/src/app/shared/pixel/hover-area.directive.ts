import { Directive, signal } from '@angular/core';

/** Tells the 3D icons inside when the mouse is over this area, or the keyboard is in it. */
@Directive({
  selector: '[appHoverArea]',
  host: {
    '(pointerenter)': 'enter($event)',
    '(pointerleave)': 'hovered.set(false)',
    '(focusin)': 'focused.set(true)',
    '(focusout)': 'focused.set(false)',
  },
})
export class HoverAreaDirective {
  protected readonly hovered = signal(false);
  protected readonly focused = signal(false);

  readonly active = () => this.hovered() || this.focused();

  protected enter(event: PointerEvent): void {
    // A finger would leave everything it touched turned on.
    this.hovered.set(event.pointerType !== 'touch');
  }
}
