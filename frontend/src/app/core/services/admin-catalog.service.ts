import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  CategoryDTO,
  CreateCategoryDTO,
  CreatePlatformDTO,
  CreateProductDTO,
  CreateRegionDTO,
  PlatformDTO,
  ProductDTO,
  RegionDTO,
  UpdateCategoryDTO,
  UpdatePlatformDTO,
  UpdateProductDTO,
  UpdateRegionDTO,
} from '../models/catalog.model';

/** Products and what belongs to them. The updates of categories, platforms and regions return no body. */
@Injectable({ providedIn: 'root' })
export class AdminCatalogService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  createProduct(product: CreateProductDTO): Observable<ProductDTO> {
    return this.http.post<ProductDTO>(`${this.apiUrl}/products`, product);
  }

  updateProduct(productId: number, changes: UpdateProductDTO): Observable<ProductDTO> {
    return this.http.patch<ProductDTO>(`${this.apiUrl}/products/${productId}`, changes);
  }

  createCategory(category: CreateCategoryDTO): Observable<CategoryDTO> {
    return this.http.post<CategoryDTO>(`${this.apiUrl}/categories/create-category`, category);
  }

  updateCategory(categoryId: number, changes: UpdateCategoryDTO): Observable<void> {
    return this.http.put<void>(`${this.apiUrl}/categories/update-category/${categoryId}`, changes);
  }

  deleteCategory(categoryId: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/categories/delete-category/${categoryId}`);
  }

  createPlatform(platform: CreatePlatformDTO): Observable<PlatformDTO> {
    return this.http.post<PlatformDTO>(`${this.apiUrl}/platforms/create-platform`, platform);
  }

  updatePlatform(platformId: number, changes: UpdatePlatformDTO): Observable<void> {
    return this.http.put<void>(`${this.apiUrl}/platforms/update-platform/${platformId}`, changes);
  }

  deletePlatform(platformId: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/platforms/delete-platform/${platformId}`);
  }

  createRegion(region: CreateRegionDTO): Observable<RegionDTO> {
    return this.http.post<RegionDTO>(`${this.apiUrl}/regions/create-region`, region);
  }

  updateRegion(regionId: number, changes: UpdateRegionDTO): Observable<void> {
    return this.http.put<void>(`${this.apiUrl}/regions/update-region/${regionId}`, changes);
  }

  deleteRegion(regionId: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/regions/delete-region/${regionId}`);
  }
}
