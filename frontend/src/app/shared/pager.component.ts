import { Component, input, output } from '@angular/core';
import { Page } from '../core/models/common.model';

@Component({
  selector: 'app-pager',
  template: `
    @if (page().totalPages > 1) {
      <nav aria-label="Pages">
        <button
          type="button"
          [disabled]="page().first"
          (click)="pageChange.emit(page().number - 1)"
        >
          Previous
        </button>
        Page {{ page().number + 1 }} of {{ page().totalPages }}
        <button type="button" [disabled]="page().last" (click)="pageChange.emit(page().number + 1)">
          Next
        </button>
      </nav>
    }
  `,
})
export class PagerComponent {
  readonly page = input.required<Page<unknown>>();
  readonly pageChange = output<number>();
}
