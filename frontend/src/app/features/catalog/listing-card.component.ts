import { CurrencyPipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { SearchListingDTO } from '../../core/models/search.model';
import { LabelPipe } from '../../shared/label.pipe';
import { CreaturePipe } from '../../shared/pixel/creature.pipe';
import { SpriteComponent } from '../../shared/pixel/sprite.component';
import { DELIVERY_SPRITES } from '../../shared/pixel/sprites';
import { TiltDirective } from '../../shared/pixel/tilt.directive';
import { VoxelComponent } from '../../shared/pixel/voxel.component';

/** One thing that is for sale. The monster belongs to the seller. */
@Component({
  selector: 'app-listing-card',
  imports: [CreaturePipe, CurrencyPipe, LabelPipe, RouterLink, SpriteComponent, VoxelComponent],
  hostDirectives: [TiltDirective],
  host: { class: 'card' },
  template: `
    @let l = listing();
    <div class="seller">
      <app-voxel [rows]="l.sellerId | creature" [size]="48" />
      <span class="meta">{{ l.sellerName }}</span>
    </div>
    <h2>
      <a class="cover" [routerLink]="['/listing', l.id]">{{ l.title }}</a>
    </h2>
    <p class="meta">
      {{ l.platformName }}, {{ l.regionName }}<br />
      <span class="delivery">
        <app-sprite [name]="deliverySprites[l.listingType]" [size]="16" />
        {{ l.listingType | label }}
      </span>
    </p>
    <div class="offer">
      <strong class="price">{{ l.price | currency: 'EUR' }}</strong>
      <span class="pixel">{{ l.quantityInStock }} in stock</span>
    </div>
  `,
  styles: `
    :host {
      height: 100%;
      transition:
        translate 0.12s,
        box-shadow 0.12s,
        border-color 0.12s,
        transform 0.2s ease-out;
    }

    /* Only then: text on a surface in 3D is a little less sharp. */
    :host(:hover) {
      transform: perspective(60rem) rotateX(var(--lean-x, 0deg)) rotateY(var(--lean-y, 0deg));
      transform-style: preserve-3d;
    }

    .seller {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      font-weight: 600;
    }

    /* The monster stands in front of its card. */
    app-voxel {
      transition: transform 0.2s ease-out;
    }

    :host(:hover) app-voxel {
      transform: translateZ(2.5rem) scale(1.15);
    }

    h2 {
      font-size: 1.1875rem;
      line-height: 1.3;
      letter-spacing: -0.01em;
    }

    .delivery {
      display: inline-flex;
      align-items: center;
      gap: 0.4rem;
      margin-top: 0.35rem;
    }

    .offer {
      display: flex;
      align-items: baseline;
      justify-content: space-between;
      gap: 0.5rem;
      margin-top: auto;
      padding-top: 0.35rem;
    }

    .price {
      color: var(--accent);
      font-size: 1.75rem;
    }

    .pixel {
      color: var(--quiet);
    }
  `,
})
export class ListingCardComponent {
  readonly listing = input.required<SearchListingDTO>();

  protected readonly deliverySprites = DELIVERY_SPRITES;
}
