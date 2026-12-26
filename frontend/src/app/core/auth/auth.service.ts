import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { ErrorResponse, User } from 'oidc-client-ts';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthResponse } from '../models/user.model';
import { USER_MANAGER } from './user-manager.token';

/** Renew a token that ends within this many seconds, so it can't end while a request is on its way. */
const RENEW_BEFORE_SECONDS = 30;

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly userManager = inject(USER_MANAGER);
  private readonly currentUser = signal<AuthResponse | null>(null);
  private readonly unavailable = signal(false);
  private renewal?: Promise<User | null>;

  readonly user = this.currentUser.asReadonly();
  readonly isLoggedIn = computed(() => this.user() !== null);
  readonly isAdmin = computed(() => this.user()?.roles.includes('ROLE_ADMIN') ?? false);
  readonly loginUnavailable = this.unavailable.asReadonly();

  /** Runs before the first page opens. Guests can use the shop, so a problem here must not stop the app. */
  async init(): Promise<void> {
    try {
      if (isAnswerFromLogin()) {
        await this.finishLogin();
      }
      if (await this.getToken()) {
        const user = this.http.get<AuthResponse>(`${environment.apiUrl}/auth/me`);
        this.currentUser.set(await firstValueFrom(user));
      }
    } catch (error) {
      console.error('Could not log in', error);
    }
  }

  /** Leaves the app for Keycloak's login page and comes back to returnUrl. */
  async login(returnUrl: string): Promise<void> {
    this.unavailable.set(false);
    try {
      await this.userManager.signinRedirect({ state: returnUrl });
    } catch (error) {
      console.error('Could not open the login page', error);
      this.unavailable.set(true);
    }
  }

  async logout(): Promise<void> {
    this.currentUser.set(null);
    await this.userManager.signoutRedirect();
  }

  /** A valid access token, or null for guests. */
  async getToken(): Promise<string | null> {
    let session = await this.userManager.getUser();
    if (session && (session.expires_in ?? 0) < RENEW_BEFORE_SECONDS) {
      session = await this.renew();
    }
    if (!session) {
      // the session ended, or the user logged out in another tab
      this.currentUser.set(null);
    }

    return session?.access_token ?? null;
  }

  /** Requests that start at the same time share one renewal. */
  private renew(): Promise<User | null> {
    this.renewal ??= this.userManager
      .signinSilent()
      .catch(async (error: unknown) => {
        if (error instanceof ErrorResponse) {
          // Keycloak answered that the session is over
          await this.userManager.removeUser();
          return null;
        }
        // Keycloak didn't answer, so the user may still be logged in
        return this.userManager.getUser();
      })
      .finally(() => (this.renewal = undefined));
    return this.renewal;
  }

  private async finishLogin(): Promise<void> {
    let returnUrl = '/';
    try {
      const session = await this.userManager.signinRedirectCallback();
      if (typeof session.state === 'string') {
        returnUrl = session.state;
      }
    } finally {
      // The router hasn't started yet, so this opens the right page and removes the one-time code from the address.
      history.replaceState(null, '', returnUrl);
    }
  }
}

function isAnswerFromLogin(): boolean {
  const query = new URLSearchParams(location.search);
  return query.has('state') && (query.has('code') || query.has('error'));
}
