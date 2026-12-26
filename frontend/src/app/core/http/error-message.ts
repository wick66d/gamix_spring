import { HttpErrorResponse } from '@angular/common/http';

/** Turns a failed request into one sentence for the user. */
export function errorMessage(error: unknown): string {
  if (!(error instanceof HttpErrorResponse)) {
    return 'Something went wrong.';
  }

  // GlobalExceptionHandler sends its message as plain text
  if (typeof error.error === 'string' && error.error.trim() !== '') {
    return error.error;
  }

  // everything else comes from Spring itself: no body, or JSON with technical details
  switch (error.status) {
    case 0:
      return 'The server cannot be reached.';
    case 400:
      return 'Some of the values are not valid.';
    case 401:
      return 'Please log in to continue.';
    case 403:
      return 'You are not allowed to do this.';
    case 404:
      return 'Not found.';
    default:
      return 'Something went wrong on the server.';
  }
}
