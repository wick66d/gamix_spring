import { Component, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { AccountBadgeComponent } from './account-badge.component';
import { AuthService } from './core/auth/auth.service';
import { ThemeService } from './core/theme/theme.service';
import { SpriteComponent } from './shared/pixel/sprite.component';
import { SellerAccountService } from './shared/seller-account.service';

@Component({
  selector: 'app-root',
  imports: [AccountBadgeComponent, RouterLink, RouterLinkActive, RouterOutlet, SpriteComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css',
})
export class AppComponent {
  private readonly router = inject(Router);
  protected readonly auth = inject(AuthService);
  protected readonly theme = inject(ThemeService);

  constructor() {
    const account = inject(SellerAccountService);
    this.router.events
      .pipe(
        filter((event) => event instanceof NavigationEnd && this.auth.isLoggedIn()),
        takeUntilDestroyed(),
      )
      .subscribe(() => account.refresh());
  }

  protected login(): void {
    void this.auth.login(this.router.url);
  }
}
