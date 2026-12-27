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
import { Params, Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { MarketType } from '../../core/models/catalog.model';
import { Page } from '../../core/models/common.model';
import {
  SearchCategoryDTO,
  SearchListingDTO,
  SearchPlatform,
  SearchRegion,
} from '../../core/models/search.model';
import { SearchService } from '../../core/services/search.service';
import { LoadingComponent } from '../../shared/loading.component';
import { PagerComponent } from '../../shared/pager.component';
import { HoverAreaDirective } from '../../shared/pixel/hover-area.directive';
import { SpriteComponent } from '../../shared/pixel/sprite.component';
import { CATEGORY_SPRITES } from '../../shared/pixel/sprites';
import { VoxelComponent } from '../../shared/pixel/voxel.component';
import { RequestState } from '../../shared/request-state';
import { toIds, toMarketType, toPageIndex } from '../../shared/route-inputs';
import { ListingCardComponent } from './listing-card.component';

/** All filters live in the address, so a filtered page can be reloaded, bookmarked and shared. */
@Component({
  selector: 'app-listings',
  imports: [
    HoverAreaDirective,
    ListingCardComponent,
    LoadingComponent,
    PagerComponent,
    RouterLink,
    SpriteComponent,
    VoxelComponent,
  ],
  templateUrl: './listings.component.html',
  styleUrl: './listings.component.css',
})
export class ListingsComponent {
  private readonly searchService = inject(SearchService);
  private readonly router = inject(Router);

  readonly productId = input.required({ transform: numberAttribute });
  readonly categoryId = input.required({ transform: numberAttribute });
  readonly market = input<MarketType, unknown>('INGAME', { transform: toMarketType });
  readonly regions = input<number[], unknown>([], { transform: toIds });
  readonly platforms = input<number[], unknown>([], { transform: toIds });
  readonly search = input<string>();
  readonly sort = input<string>();
  readonly page = input<number, unknown>(0, { transform: toPageIndex });

  protected readonly listings = signal<Page<SearchListingDTO> | null>(null);
  protected readonly categories = signal<SearchCategoryDTO[]>([]);
  protected readonly allPlatforms = signal<SearchPlatform[]>([]);
  protected readonly allRegions = signal<SearchRegion[]>([]);
  protected readonly productName = computed(
    () => (this.allPlatforms().at(0) ?? this.allRegions().at(0))?.productName,
  );
  protected readonly categorySprite = computed(() => {
    const category = this.categories().find(({ id }) => id === this.categoryId());
    return category && CATEGORY_SPRITES[category.categoryType];
  });
  /** On a phone the filters would push the listings off the screen, so they start closed. */
  protected readonly wideScreen = matchMedia('(min-width: 56rem)').matches;
  protected readonly loading = new RequestState();
  protected readonly loadingFilters = new RequestState();

  constructor() {
    effect(() => {
      const productId = this.productId();
      const market = this.market();
      untracked(() => this.loadFilters(productId, market));
    });

    effect(() => {
      const request = this.searchService.getListings(this.productId(), this.categoryId(), {
        marketType: this.market(),
        regions: this.regions(),
        platforms: this.platforms(),
        searchTerm: this.search(),
        sort: this.sort(),
        page: this.page(),
        size: 20,
      });
      untracked(() => this.loading.load(request, (page) => this.listings.set(page)));
    });
  }

  protected toggle(filter: 'regions' | 'platforms', id: number): void {
    const selected = this[filter]();
    this.changeQuery({
      [filter]: selected.includes(id)
        ? selected.filter((other) => other !== id)
        : [...selected, id],
      page: null,
    });
  }

  protected searchFor(event: Event, searchTerm: string): void {
    event.preventDefault();
    this.changeQuery({ search: searchTerm.trim() || null, page: null });
  }

  protected sortBy(sort: string): void {
    this.changeQuery({ sort: sort || null, page: null });
  }

  protected goToPage(page: number): void {
    void this.router.navigate([], { queryParams: { page }, queryParamsHandling: 'merge' });
  }

  /** For the filters. The page stays where it is, so that you can pick several of them. */
  private changeQuery(queryParams: Params): void {
    void this.router.navigate([], {
      queryParams,
      queryParamsHandling: 'merge',
      scroll: 'manual',
    });
  }

  private loadFilters(productId: number, market: MarketType): void {
    this.loadingFilters.load(
      forkJoin({
        categories: this.searchService.getCategories(productId, market),
        platforms: this.searchService.getPlatforms(productId),
        regions: this.searchService.getRegions(productId),
      }),
      ({ categories, platforms, regions }) => {
        this.categories.set(categories);
        this.allPlatforms.set(platforms);
        this.allRegions.set(regions);
      },
    );
  }
}
