import { HttpErrorResponse } from '@angular/common/http';
import { errorMessage } from './error-message';

describe('errorMessage', () => {
  it('shows the message of our own exceptions', () => {
    const error = new HttpErrorResponse({ status: 409, error: 'Order is not awaiting payment' });
    expect(errorMessage(error)).toBe('Order is not awaiting payment');
  });

  it('never shows the technical details that Spring sends for validation and server errors', () => {
    const body = {
      status: 400,
      error: 'Bad Request',
      trace: 'org.springframework...',
      path: '/orders',
    };
    expect(errorMessage(new HttpErrorResponse({ status: 400, error: body }))).toBe(
      'Some of the values are not valid.',
    );
    expect(
      errorMessage(new HttpErrorResponse({ status: 500, error: { ...body, status: 500 } })),
    ).toBe('Something went wrong on the server.');
  });

  it('explains errors that come without a body', () => {
    expect(errorMessage(new HttpErrorResponse({ status: 0 }))).toBe(
      'The server cannot be reached.',
    );
    expect(errorMessage(new HttpErrorResponse({ status: 401, error: null }))).toBe(
      'Please log in to continue.',
    );
    expect(errorMessage(new HttpErrorResponse({ status: 403, error: '' }))).toBe(
      'You are not allowed to do this.',
    );
  });
});
