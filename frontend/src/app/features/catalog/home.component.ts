import { Component, effect, inject, input, signal, untracked } from '@angular/core';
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
import { RequestState } from '../../shared/request-state';
import { toMarketType } from '../../shared/route-inputs';

interface CategoryGroup {
  type: CategoryType;
  entries: NavbarEntry[];
}

/** Both marketplaces behind one page: in-game valuables and digital goods. */
@Component({
  selector: 'app-home',
  imports: [LabelPipe, RouterLink],
  templateUrl: './home.component.html',
})
export class HomeComponent {
  private readonly searchService = inject(SearchService);

  readonly market = input<MarketType, unknown>('INGAME', { transform: toMarketType });

  protected readonly markets = MARKET_TYPES;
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
      (products) => this.products.set(products),
    );
  }

  private loadCategories(market: MarketType): void {
    this.products.set(null);
    this.loading.load(this.searchService.getNavbarEntries(market), (byType) =>
      this.groups.set(
        CATEGORY_TYPES[market].map((type) => ({ type, entries: byType[type] ?? [] })),
      ),
    );
  }
}
