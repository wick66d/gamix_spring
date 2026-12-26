import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import { MARKET_TYPES } from '../../core/models/catalog.model';
import { ListingType } from '../../core/models/listing.model';
import { SearchPlatform, SearchProductDTO, SearchRegion } from '../../core/models/search.model';
import { SearchService } from '../../core/services/search.service';
import { SellerListingService } from '../../core/services/seller-listing.service';
import { LabelPipe } from '../../shared/label.pipe';
import { RequestState } from '../../shared/request-state';
import { toMarketType } from '../../shared/route-inputs';

/** Find a product first, because its categories, platforms and regions decide what the form offers. */
@Component({
  selector: 'app-create-listing',
  imports: [LabelPipe, ReactiveFormsModule],
  templateUrl: './create-listing.component.html',
})
export class CreateListingComponent {
  private readonly searchService = inject(SearchService);
  private readonly listingService = inject(SellerListingService);
  private readonly router = inject(Router);

  protected readonly markets = MARKET_TYPES;
  protected readonly products = signal<SearchProductDTO[] | null>(null);
  protected readonly product = signal<SearchProductDTO | null>(null);
  protected readonly platforms = signal<SearchPlatform[]>([]);
  protected readonly regions = signal<SearchRegion[]>([]);
  protected readonly searching = new RequestState();
  protected readonly loadingOptions = new RequestState();
  protected readonly saving = new RequestState();

  protected readonly form = inject(NonNullableFormBuilder).group({
    categoryId: [0, Validators.min(1)],
    platformId: [0, Validators.min(1)],
    regionId: [0, Validators.min(1)],
    listingType: ['INGAMEMANUALTRADE' as ListingType],
    title: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(120)]],
    description: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(2000)]],
    price: [0, Validators.min(0.01)],
    quantityInStock: [1, Validators.min(1)],
  });

  private readonly listingType = toSignal(this.form.controls.listingType.valueChanges, {
    initialValue: this.form.controls.listingType.value,
  });
  /** The stock of an auto-delivery listing comes from the codes that are uploaded later. */
  protected readonly isManual = computed(() => this.listingType() === 'INGAMEMANUALTRADE');

  protected searchProducts(event: Event, searchTerm: string, market: string): void {
    event.preventDefault();
    this.product.set(null);
    this.searching.load(
      this.searchService.searchProducts(searchTerm.trim(), toMarketType(market)),
      (products) => this.products.set(products),
    );
  }

  protected choose(product: SearchProductDTO): void {
    this.product.set(product);
    this.products.set(null);
    this.form.patchValue({
      categoryId: 0,
      platformId: 0,
      regionId: 0,
      listingType: product.marketType === 'DIGITAL' ? 'AUTODELIVERY' : 'INGAMEMANUALTRADE',
    });
    this.loadingOptions.load(
      forkJoin({
        platforms: this.searchService.getPlatforms(product.id),
        regions: this.searchService.getRegions(product.id),
      }),
      ({ platforms, regions }) => {
        this.platforms.set(platforms);
        this.regions.set(regions);
      },
    );
  }

  protected create(product: SearchProductDTO): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const value = this.form.getRawValue();
    this.saving.submit(
      this.listingService.createListing({
        ...value,
        productId: product.id,
        quantityInStock: this.isManual() ? value.quantityInStock : null,
      }),
      (listing) => void this.router.navigate(['/seller/listings', listing.id]),
    );
  }
}
