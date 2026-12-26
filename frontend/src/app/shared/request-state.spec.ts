import { HttpErrorResponse } from '@angular/common/http';
import { Subject, throwError } from 'rxjs';
import { RequestState } from './request-state';

describe('RequestState', () => {
  it('ignores a second click while the first request is running', () => {
    const state = new RequestState();
    const first = new Subject<string>();
    const second = new Subject<string>();
    const results: string[] = [];

    state.submit(first, (value) => results.push(value));
    state.submit(second, (value) => results.push(value));
    expect(second.observed).toBe(false);

    first.next('done');
    first.complete();
    expect(state.busy()).toBe(false);
    expect(results).toEqual(['done']);
  });

  it('shows only the newest page when an older one answers late', () => {
    const state = new RequestState();
    const oldPage = new Subject<string>();
    const newPage = new Subject<string>();
    const shown: string[] = [];

    state.load(oldPage, (value) => shown.push(value));
    state.load(newPage, (value) => shown.push(value));
    oldPage.next('old');
    newPage.next('new');

    expect(shown).toEqual(['new']);
    expect(state.busy()).toBe(true);
    newPage.complete();
    expect(state.busy()).toBe(false);
  });

  it('keeps the error until the next attempt', () => {
    const state = new RequestState();
    state.submit(
      throwError(() => new HttpErrorResponse({ status: 409, error: 'Already refunded' })),
    );
    expect(state.error()).toBe('Already refunded');
    expect(state.busy()).toBe(false);

    state.submit(new Subject());
    expect(state.error()).toBeNull();
  });
});
