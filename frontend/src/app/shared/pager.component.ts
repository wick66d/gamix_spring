import { Component, input, output } from '@angular/core';
import { Page } from '../core/models/common.model';
import { SpriteComponent } from './pixel/sprite.component';

@Component({
  selector: 'app-pager',
  imports: [SpriteComponent],
  template: `
    @if (page().totalPages > 1) {
      <nav aria-label="Pages">
        <button
          type="button"
          [disabled]="page().first"
          (click)="pageChange.emit(page().number - 1)"
        >
          <app-sprite name="back" [size]="12" /> Previous
        </button>
        <span>Page {{ page().number + 1 }} of {{ page().totalPages }}</span>
        <button type="button" [disabled]="page().last" (click)="pageChange.emit(page().number + 1)">
          Next <app-sprite name="cursor" [size]="12" />
        </button>
      </nav>
    }
  `,
  styles: `
    nav {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: center;
      gap: 1rem 1.5rem;
      padding-top: 1.5rem;
    }
  `,
})
export class PagerComponent {
  readonly page = input.required<Page<unknown>>();
  readonly pageChange = output<number>();
}
