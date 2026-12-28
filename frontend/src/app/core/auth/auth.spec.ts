import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { ErrorResponse, UserManager } from 'oidc-client-ts';
import { AuthResponse } from '../models/user.model';
import { adminGuard, authGuard } from './auth.guard';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';
import { USER_MANAGER } from './user-manager.token';

@Component({ template: 'page' })
class PageComponent {}

const BUYER: AuthResponse = {
  userId: 'u1',
  username: 'myuser',
  email: 'u@gamix.test',
  roles: ['ROLE_USER'],
};
const ADMIN: AuthResponse = { ...BUYER, username: 'myadminuser', roles: ['ROLE_ADMIN'] };

interface Session {
  access_token: string;
  expires_in: number;
  state?: unknown;
}

/** Lets waiting promises, like the token lookup in the interceptor, continue. */
const settle = () => new Promise((resolve) => setTimeout(resolve));

describe('login', () => {
  let session: Session | null;
  let auth: AuthService;
  let http: HttpClient;
  let backend: HttpTestingController;
  const userManager = {
    getUser: vi.fn(),
    signinRedirect: vi.fn(),
    signinRedirectCallback: vi.fn(),
    signinSilent: vi.fn(),
    removeUser: vi.fn(),
  };

  beforeEach(() => {
    vi.resetAllMocks();
    session = null;
    userManager.getUser.mockImplementation(async () => session);
    userManager.removeUser.mockImplementation(async () => (session = null));
    userManager.signinRedirect.mockResolvedValue(undefined);
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([
          { path: '', component: PageComponent },
          { path: 'orders', component: PageComponent, canActivate: [authGuard] },
          { path: 'admin', component: PageComponent, canActivate: [adminGuard] },
        ]),
        { provide: USER_MANAGER, useValue: userManager as unknown as UserManager },
      ],
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => history.replaceState(null, '', '/'));

  async function logIn(user: AuthResponse): Promise<void> {
    session ??= { access_token: 'token-1', expires_in: 300 };
    const started = auth.init();
    await settle();
    backend.expectOne('/api/auth/me').flush(user);
    await started;
  }

  describe('init', () => {
    it('leaves a visitor as a guest without asking the backend', async () => {
      await auth.init();

      expect(auth.isLoggedIn()).toBe(false);
      backend.verify();
    });

    it('loads the user and knows who is an admin', async () => {
      await logIn(BUYER);
      expect(auth.user()).toEqual(BUYER);
      expect(auth.isAdmin()).toBe(false);

      await logIn(ADMIN);
      expect(auth.isAdmin()).toBe(true);
    });

    it('returns to the page the user came from and removes the one-time code from the address', async () => {
      history.replaceState(null, '', '/?state=abc&code=secret');
      userManager.signinRedirectCallback.mockImplementation(
        async () =>
          (session = { access_token: 'token-1', expires_in: 300, state: '/orders/42?page=2' }),
      );

      await logIn(BUYER);

      expect(location.pathname + location.search).toBe('/orders/42?page=2');
      expect(auth.isLoggedIn()).toBe(true);
    });

    it('starts the app for guests when a login fails', async () => {
      const log = vi.spyOn(console, 'error').mockImplementation(() => undefined);
      history.replaceState(null, '', '/?state=old&error=login_required');
      userManager.signinRedirectCallback.mockRejectedValue(new Error('No matching state found'));

      await expect(auth.init()).resolves.toBeUndefined();

      expect(auth.isLoggedIn()).toBe(false);
      expect(location.search).toBe('');
      log.mockRestore();
    });
  });

  it('tells the user when the login page cannot be reached', async () => {
    const log = vi.spyOn(console, 'error').mockImplementation(() => undefined);
    userManager.signinRedirect.mockRejectedValue(new TypeError('Failed to fetch'));

    await auth.login('/orders');
    expect(auth.loginUnavailable()).toBe(true);

    userManager.signinRedirect.mockResolvedValue(undefined);
    await auth.login('/orders');
    expect(auth.loginUnavailable()).toBe(false);
    log.mockRestore();
  });

  describe('token', () => {
    it('is sent to our backend', async () => {
      session = { access_token: 'token-1', expires_in: 300 };

      http.get('/api/orders/my-purchases').subscribe();
      await settle();

      const { request } = backend.expectOne('/api/orders/my-purchases');
      expect(request.headers.get('Authorization')).toBe('Bearer token-1');
      expect(userManager.signinSilent).not.toHaveBeenCalled();
    });

    it('is never sent to another address, and guests have none', async () => {
      http.get('/api/search/listing/1').subscribe();
      await settle();
      const guest = backend.expectOne('/api/search/listing/1').request;
      expect(guest.headers.has('Authorization')).toBe(false);

      session = { access_token: 'token-1', expires_in: 300 };
      for (const url of ['https://example.com/api/x', '/apiary/x']) {
        http.get(url).subscribe();
        await settle();
        expect(backend.expectOne(url).request.headers.has('Authorization')).toBe(false);
      }
    });

    it('is renewed once for all requests that start together', async () => {
      session = { access_token: 'old', expires_in: 5 };
      userManager.signinSilent.mockImplementation(
        async () => (session = { access_token: 'renewed', expires_in: 300 }),
      );

      expect(await Promise.all([auth.getToken(), auth.getToken()])).toEqual(['renewed', 'renewed']);
      expect(userManager.signinSilent).toHaveBeenCalledTimes(1);
    });

    it('is given up when Keycloak says the session is over', async () => {
      await logIn(BUYER);
      session!.expires_in = -10;
      userManager.signinSilent.mockRejectedValue(new ErrorResponse({ error: 'invalid_grant' }));

      expect(await auth.getToken()).toBeNull();
      expect(auth.isLoggedIn()).toBe(false);
      expect(userManager.removeUser).toHaveBeenCalled();
    });

    it('is kept when only the connection failed', async () => {
      await logIn(BUYER);
      session!.expires_in = 5;
      userManager.signinSilent.mockRejectedValue(new TypeError('Failed to fetch'));

      expect(await auth.getToken()).toBe('token-1');
      expect(auth.isLoggedIn()).toBe(true);
    });

    it('is gone after a logout in another tab', async () => {
      await logIn(BUYER);
      session = null;

      expect(await auth.getToken()).toBeNull();
      expect(auth.isLoggedIn()).toBe(false);
    });
  });

  describe('guards', () => {
    it('send a guest to the login and remember the page', async () => {
      const harness = await RouterTestingHarness.create();
      await harness.navigateByUrl('/orders?page=2');

      expect(userManager.signinRedirect).toHaveBeenCalledWith({ state: '/orders?page=2' });
    });

    it('keep other users out of the admin pages', async () => {
      await logIn(BUYER);
      const harness = await RouterTestingHarness.create();

      await harness.navigateByUrl('/orders');
      expect(TestBed.inject(Router).url).toBe('/orders');

      await harness.navigateByUrl('/admin');
      expect(TestBed.inject(Router).url).toBe('/');
      expect(userManager.signinRedirect).not.toHaveBeenCalled();
    });

    it('let an admin in', async () => {
      await logIn(ADMIN);
      const harness = await RouterTestingHarness.create();
      await harness.navigateByUrl('/admin');

      expect(TestBed.inject(Router).url).toBe('/admin');
    });
  });
});
