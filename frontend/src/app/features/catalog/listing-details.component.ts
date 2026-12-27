import { CurrencyPipe } from '@angular/common';
import {
  Component,
  computed,
  effect,
  inject,
  input,
  numberAttribute,
  signal,
  untracked,
} from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { SearchListingDTO } from '../../core/models/search.model';
import { OrderService } from '../../core/services/order.service';
import { SearchService } from '../../core/services/search.service';
import { LabelPipe } from '../../shared/label.pipe';
import { LoadingComponent } from '../../shared/loading.component';
import { CreaturePipe } from '../../shared/pixel/creature.pipe';
import { HoverAreaDirective } from '../../shared/pixel/hover-area.directive';
import { SpriteComponent } from '../../shared/pixel/sprite.component';
import { DELIVERY_SPRITES } from '../../shared/pixel/sprites';
import { VoxelComponent } from '../../shared/pixel/voxel.component';
import { RequestState } from '../../shared/request-state';
import { ListingCardComponent } from './listing-card.component';

@Component({
  selector: 'app-listing-details',
  imports: [
    CreaturePipe,
    CurrencyPipe,
    HoverAreaDirective,
    LabelPipe,
    ListingCardComponent,
    LoadingComponent,
    RouterLink,
    SpriteComponent,
    VoxelComponent,
  ],
  templateUrl: './listing-details.component.html',
  styleUrl: './listing-details.component.css',
})
export class ListingDetailsComponent {
  private readonly searchService = inject(SearchService);
  private readonly orderService = inject(OrderService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly listingId = input.required({ transform: numberAttribute });

  protected readonly deliverySprites = DELIVERY_SPRITES;

  /** undefined while loading, null when it isn't for sale. */
  protected readonly listing = signal<SearchListingDTO | null | undefined>(undefined);
  protected readonly moreFromSeller = signal<SearchListingDTO[]>([]);
  protected readonly isOwnListing = computed(
    () => this.listing()?.sellerId === this.auth.user()?.userId,
  );
  protected readonly loading = new RequestState();
  protected readonly loadingMore = new RequestState();
  protected readonly buying = new RequestState();

  constructor() {
    effect(() => {
      const listingId = this.listingId();
      untracked(() => this.load(listingId));
    });
  }

  protected buy(event: Event, quantity: number): void {
    event.preventDefault();
    if (!this.auth.isLoggedIn()) {
      void this.auth.login(this.router.url);
      return;
    }

    this.buying.submit(
      this.orderService.buyNow({ listingId: this.listingId(), quantity }),
      (order) => void this.router.navigate(['/orders', order.id]),
    );
  }

  private load(listingId: number): void {
    this.listing.set(undefined);
    this.moreFromSeller.set([]);
    this.loading.load(this.searchService.getListing(listingId), (listing) => {
      this.listing.set(listing);
      if (listing) {
        this.loadingMore.load(
          this.searchService.getMoreListingsFromSeller(listing.sellerId, listing.id),
          (listings) => this.moreFromSeller.set(listings),
        );
      }
    });
  }
}
