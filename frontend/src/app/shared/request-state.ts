import { signal } from '@angular/core';
import { finalize, Observable, Subscription } from 'rxjs';
import { errorMessage } from '../core/http/error-message';

/**
 * Runs requests for a component and keeps what its template needs: is one running, and did the last one fail?
 * Use one for loading the page and another one for its buttons, so they don't cancel each other.
 */
export class RequestState {
  private readonly running = signal(false);
  private readonly lastError = signal<string | null>(null);
  private loading?: Subscription;

  readonly busy = this.running.asReadonly();
  readonly error = this.lastError.asReadonly();

  /** For loading data. A newer request replaces the one that is still running. */
  load<T>(request: Observable<T>, onSuccess: (value: T) => void): void {
    this.loading?.unsubscribe();
    this.loading = this.start(request, onSuccess);
  }

  /** For buttons and forms. A second click does nothing while the first request is running. */
  submit<T>(request: Observable<T>, onSuccess?: (value: T) => void): void {
    if (!this.running()) {
      this.start(request, onSuccess);
    }
  }

  private start<T>(request: Observable<T>, onSuccess?: (value: T) => void): Subscription {
    this.running.set(true);
    this.lastError.set(null);
    return request.pipe(finalize(() => this.running.set(false))).subscribe({
      next: onSuccess,
      error: (error: unknown) => this.lastError.set(errorMessage(error)),
    });
  }
}
