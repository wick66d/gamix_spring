import { DatePipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';
import { OrderBuyerResponse } from '../../core/models/order.model';
import { SpriteComponent } from '../../shared/pixel/sprite.component';
import { DELIVERY_SPRITES } from '../../shared/pixel/sprites';
import { orderTrack } from './order-track';

/** Shows how far an order is. Whoever delivers it, the player or the robot, walks to the current step. */
@Component({
  selector: 'app-order-track',
  imports: [DatePipe, SpriteComponent],
  host: { '[style.--last]': 'track().steps.length - 1', '[style.--at]': 'track().current' },
  template: `
    <app-sprite [name]="walker()" [size]="48" />
    <div class="bar"></div>
    <ol>
      @for (step of track().steps; track step.label) {
        <li
          [class.done]="$index <= track().current"
          [attr.aria-current]="$index === track().current ? 'step' : null"
        >
          <strong>{{ step.label }}</strong>
          @if (step.at) {
            <span>{{ step.at | date: 'd MMM, HH:mm' }}</span>
          }
        </li>
      }
    </ol>
  `,
  styleUrl: './order-track.component.css',
})
export class OrderTrackComponent {
  readonly order = input.required<OrderBuyerResponse>();

  protected readonly track = computed(() => orderTrack(this.order()));
  protected readonly walker = computed(() => DELIVERY_SPRITES[this.order().orderItem.listingType]);
}
