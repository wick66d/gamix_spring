import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Sends guests to the login page and brings them back afterwards. */
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  if (auth.isLoggedIn()) {
    return true;
  }

  void auth.login(state.url);
  return false;
};

/** Only hides the pages. The backend checks ROLE_ADMIN on every admin call itself. */
export const adminGuard: CanActivateFn = (route, state) => {
  const auth = inject(AuthService);
  if (auth.isLoggedIn() && !auth.isAdmin()) {
    return inject(Router).createUrlTree(['/']);
  }

  return authGuard(route, state);
};
