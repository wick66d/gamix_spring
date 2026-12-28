import { Injectable } from '@angular/core';
import { Uuid } from '../models/common.model';

const PREFIX = 'gamix.idempotency.';

/**
 * Keeps one Idempotency-Key per action until that action is finished. A double click or a reloaded page then repeats
 * the first request, and the backend answers with the first result instead of moving the money twice.
 */
@Injectable({ providedIn: 'root' })
export class IdempotencyKeys {
  keyFor(action: string): Uuid {
    const existing = sessionStorage.getItem(PREFIX + action);
    if (existing) {
      return existing;
    }

    const key = crypto.randomUUID();
    sessionStorage.setItem(PREFIX + action, key);
    return key;
  }

  /** Call this when the action has ended, so that the next one counts as new. */
  forget(action: string): void {
    sessionStorage.removeItem(PREFIX + action);
  }
}
