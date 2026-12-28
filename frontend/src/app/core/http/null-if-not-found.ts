import { HttpErrorResponse } from '@angular/common/http';
import { catchError, of, OperatorFunction, throwError } from 'rxjs';

/** For things that may not exist yet, like a seller profile. Turns a 404 into null and keeps every other error. */
export function nullIfNotFound<T>(): OperatorFunction<T, T | null> {
  return catchError((error: unknown) =>
    error instanceof HttpErrorResponse && error.status === 404 ? of(null) : throwError(() => error),
  );
}
