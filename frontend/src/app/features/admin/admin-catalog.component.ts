import { Component, inject, signal } from '@angular/core';
import { Observable } from 'rxjs';
import {
  CATEGORY_TYPES,
  CategoryType,
  MARKET_TYPES,
  MarketType,
} from '../../core/models/catalog.model';
import { SearchPlatform, SearchProductDTO, SearchRegion } from '../../core/models/search.model';
import { AdminCatalogService } from '../../core/services/admin-catalog.service';
import { SearchService } from '../../core/services/search.service';
import { LabelPipe } from '../../shared/label.pipe';
import { RequestState } from '../../shared/request-state';
import { toMarketType } from '../../shared/route-inputs';

/** Products, and the categories, platforms and regions that belong to each of them. */
@Component({
  selector: 'app-admin-catalog',
  imports: [LabelPipe],
  templateUrl: './admin-catalog.component.html',
})
export class AdminCatalogComponent {
  private readonly catalog = inject(AdminCatalogService);
  private readonly searchService = inject(SearchService);

  protected readonly markets = MARKET_TYPES;
  protected readonly products = signal<SearchProductDTO[] | null>(null);
  protected readonly product = signal<SearchProductDTO | null>(null);
  protected readonly platforms = signal<SearchPlatform[]>([]);
  protected readonly regions = signal<SearchRegion[]>([]);
  protected readonly searching = new RequestState();
  protected readonly loadingCategories = new RequestState();
  protected readonly loadingPlatforms = new RequestState();
  protected readonly loadingRegions = new RequestState();
  protected readonly action = new RequestState();

  protected categoryTypes(market: MarketType): readonly CategoryType[] {
    return CATEGORY_TYPES[market];
  }

  protected search(event: Event, term: string, market: string): void {
    event.preventDefault();
    this.product.set(null);
    this.searching.load(
      this.searchService.searchProducts(term.trim(), toMarketType(market)),
      (products) => this.products.set(products),
    );
  }

  protected choose(product: SearchProductDTO): void {
    this.product.set(product);
    this.loadCategories(product);
    this.loadPlatforms(product);
    this.loadRegions(product);
  }

  // Products

  protected createProduct(event: Event, name: string, market: string, keywords: string): void {
    event.preventDefault();
    const marketType = toMarketType(market);
    this.action.submit(
      this.catalog.createProduct({
        name: name.trim(),
        marketType,
        searchKeywords: toKeywords(keywords),
      }),
      ({ id, name }) => {
        reset(event);
        this.choose({ id, name, categories: [], marketType });
      },
    );
  }

  protected updateProduct(
    event: Event,
    product: SearchProductDTO,
    name: string,
    keywords: string,
  ): void {
    event.preventDefault();
    const searchKeywords = toKeywords(keywords);
    this.action.submit(
      this.catalog.updateProduct(product.id, {
        name: name.trim(),
        // an empty field means "leave the keywords alone", because the current ones aren't shown here
        searchKeywords: searchKeywords.length > 0 ? searchKeywords : undefined,
      }),
      (updated) => this.product.set({ ...product, name: updated.name }),
    );
  }

  // Categories, platforms and regions: every change is followed by loading that list again

  protected createCategory(
    event: Event,
    product: SearchProductDTO,
    name: string,
    type: string,
  ): void {
    event.preventDefault();
    const categoryType = CATEGORY_TYPES[product.marketType].find((option) => option === type);
    if (categoryType) {
      this.change(
        this.catalog.createCategory({
          productId: product.id,
          name: name.trim(),
          type: categoryType,
        }),
        () => {
          reset(event);
          this.loadCategories(product);
        },
      );
    }
  }

  protected renameCategory(
    event: Event,
    product: SearchProductDTO,
    id: number,
    name: string,
  ): void {
    event.preventDefault();
    this.change(this.catalog.updateCategory(id, { name: name.trim() }), () =>
      this.loadCategories(product),
    );
  }

  protected deleteCategory(product: SearchProductDTO, id: number): void {
    this.change(this.catalog.deleteCategory(id), () => this.loadCategories(product));
  }

  protected createPlatform(event: Event, product: SearchProductDTO, name: string): void {
    event.preventDefault();
    this.change(this.catalog.createPlatform({ productId: product.id, name: name.trim() }), () => {
      reset(event);
      this.loadPlatforms(product);
    });
  }

  protected renamePlatform(
    event: Event,
    product: SearchProductDTO,
    id: number,
    name: string,
  ): void {
    event.preventDefault();
    this.change(this.catalog.updatePlatform(id, { name: name.trim() }), () =>
      this.loadPlatforms(product),
    );
  }

  protected deletePlatform(product: SearchProductDTO, id: number): void {
    this.change(this.catalog.deletePlatform(id), () => this.loadPlatforms(product));
  }

  protected createRegion(event: Event, product: SearchProductDTO, name: string): void {
    event.preventDefault();
    this.change(this.catalog.createRegion({ productId: product.id, name: name.trim() }), () => {
      reset(event);
      this.loadRegions(product);
    });
  }

  protected renameRegion(event: Event, product: SearchProductDTO, id: number, name: string): void {
    event.preventDefault();
    this.change(this.catalog.updateRegion(id, { name: name.trim() }), () =>
      this.loadRegions(product),
    );
  }

  protected deleteRegion(product: SearchProductDTO, id: number): void {
    this.change(this.catalog.deleteRegion(id), () => this.loadRegions(product));
  }

  private change(request: Observable<unknown>, reload: () => void): void {
    this.action.submit(request, reload);
  }

  private loadCategories(product: SearchProductDTO): void {
    this.loadingCategories.load(
      this.searchService.getCategories(product.id, product.marketType),
      (categories) => this.product.update((current) => current && { ...current, categories }),
    );
  }

  private loadPlatforms(product: SearchProductDTO): void {
    this.loadingPlatforms.load(this.searchService.getPlatforms(product.id), (platforms) =>
      this.platforms.set(platforms),
    );
  }

  private loadRegions(product: SearchProductDTO): void {
    this.loadingRegions.load(this.searchService.getRegions(product.id), (regions) =>
      this.regions.set(regions),
    );
  }
}

/** Empties a form that just created something, so the same thing isn't created twice. */
function reset(submitted: Event): void {
  (submitted.target as HTMLFormElement).reset();
}

function toKeywords(text: string): string[] {
  return text
    .split(',')
    .map((keyword) => keyword.trim())
    .filter((keyword) => keyword !== '');
}
