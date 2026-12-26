import { Component, input, output } from '@angular/core';

/** A text field with a button, for the many actions that need an explanation. */
@Component({
  selector: 'app-reason-form',
  template: `
    <form class="stack" (submit)="submit($event, field)">
      <label>
        {{ label() }}
        <textarea #field rows="2" required [maxLength]="maxLength()"></textarea>
      </label>
      <button type="submit" [disabled]="disabled()">{{ action() }}</button>
    </form>
  `,
})
export class ReasonFormComponent {
  readonly action = input.required<string>();
  readonly label = input('Reason');
  readonly maxLength = input(500);
  readonly disabled = input(false);
  readonly confirmed = output<string>();

  protected submit(event: Event, field: HTMLTextAreaElement): void {
    event.preventDefault();
    const text = field.value.trim();
    if (text) {
      this.confirmed.emit(text);
    }
  }
}
