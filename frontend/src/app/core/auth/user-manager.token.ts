import { InjectionToken } from '@angular/core';
import { UserManager, WebStorageStateStore } from 'oidc-client-ts';
import { environment } from '../../../environments/environment';

/** Talks to Keycloak and stores the tokens. A token instead of a direct import, so tests can replace it. */
export const USER_MANAGER = new InjectionToken<UserManager>('UserManager', {
  providedIn: 'root',
  factory: () =>
    new UserManager({
      authority: environment.login.authority,
      client_id: environment.login.clientId,
      // Keycloak only accepts the exact address of the client: http://localhost:4200, without a slash at the end
      redirect_uri: location.origin,
      post_logout_redirect_uri: location.origin,
      // shared by all tabs, so a listing opened in a new tab knows the user too
      userStore: new WebStorageStateStore({ store: localStorage }),
      // AuthService renews the token when a request needs it
      automaticSilentRenew: false,
    }),
});
