import {
  afterNextRender,
  Component,
  effect,
  ElementRef,
  inject,
  Injector,
  input,
  signal,
  untracked,
  viewChild,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  CATEGORY_TYPES,
  CategoryType,
  MARKET_TYPES,
  MarketType,
} from '../../core/models/catalog.model';
import { NavbarEntry, SearchProductDTO } from '../../core/models/search.model';
import { SearchService } from '../../core/services/search.service';
import { LabelPipe } from '../../shared/label.pipe';
import { HoverAreaDirective } from '../../shared/pixel/hover-area.directive';
import { prefersReducedMotion } from '../../shared/pixel/motion';
import { SpriteComponent } from '../../shared/pixel/sprite.component';
import { CATEGORY_SPRITES } from '../../shared/pixel/sprites';
import { VoxelComponent } from '../../shared/pixel/voxel.component';
import { RequestState } from '../../shared/request-state';
import { toMarketType } from '../../shared/route-inputs';
import { MarketStallComponent } from './market-stall.component';

interface CategoryGroup {
  type: CategoryType;
  /** null while loading */
  entries: NavbarEntry[] | null;
}

const TEXTS: Record<MarketType, { title: string; lead: string; example: string }> = {
  INGAME: {
    title: 'Skip the grind.',
    lead: 'Gold, items, accounts and boosts from verified sellers. You pay, they deliver in the game.',
    example: 'World of Warcraft',
  },
  DIGITAL: {
    title: 'Keys in seconds.',
    lead: "Software, gift cards and subscriptions. Your code is there the moment you've paid.",
    example: 'Udemy',
  },
};

/** Both marketplaces behind one page: in-game valuables and digital goods. */
@Component({
  selector: 'app-home',
  imports: [
    HoverAreaDirective,
    LabelPipe,
    MarketStallComponent,
    RouterLink,
    SpriteComponent,
    VoxelComponent,
  ],
  templateUrl: './home.component.html',
  styleUrl: './home.component.css',
})
export class HomeComponent {
  private readonly searchService = inject(SearchService);
  private readonly injector = inject(Injector);
  private readonly results = viewChild<ElementRef<HTMLElement>>('results');

  readonly market = input<MarketType, unknown>('INGAME', { transform: toMarketType });

  protected readonly markets = MARKET_TYPES;
  protected readonly texts = TEXTS;
  protected readonly sprites = CATEGORY_SPRITES;
  protected readonly groups = signal<CategoryGroup[]>([]);
  protected readonly products = signal<SearchProductDTO[] | null>(null);
  protected readonly loading = new RequestState();
  protected readonly searching = new RequestState();

  constructor() {
    effect(() => {
      const market = this.market();
      untracked(() => this.loadCategories(market));
    });
  }

  protected search(event: Event, searchTerm: string): void {
    event.preventDefault();
    this.searching.load(
      this.searchService.searchProducts(searchTerm.trim(), this.market()),
      (products) => {
        this.products.set(products);
        afterNextRender(() => this.showResults(), { injector: this.injector });
      },
    );
  }

  /** They are below the first screen, where nobody would notice them. */
  private showResults(): void {
    this.results()?.nativeElement.scrollIntoView({
      behavior: prefersReducedMotion() ? 'instant' : 'smooth',
    });
  }

  private loadCategories(market: MarketType): void {
    this.products.set(null);
    this.groups.set(CATEGORY_TYPES[market].map((type) => ({ type, entries: null })));
    this.loading.load(this.searchService.getNavbarEntries(market), (byType) =>
      this.groups.set(
        CATEGORY_TYPES[market].map((type) => ({ type, entries: byType[type] ?? [] })),
      ),
    );
  }
}
