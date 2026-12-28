import { DOCUMENT, inject, Injectable, signal } from '@angular/core';

export type Theme = 'light' | 'dark';

/** The script in index.html reads the same key, so that the page never starts in the wrong color. */
const STORAGE_KEY = 'gamix-theme';

/** Light or dark mode. The site is light until a visitor picks dark. */
@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly page = inject(DOCUMENT).documentElement.style;
  private readonly picked = signal<Theme>(this.page.colorScheme === 'dark' ? 'dark' : 'light');

  readonly theme = this.picked.asReadonly();

  toggle(): void {
    const theme = this.theme() === 'dark' ? 'light' : 'dark';
    this.picked.set(theme);
    this.page.colorScheme = theme;
    try {
      localStorage.setItem(STORAGE_KEY, theme);
    } catch {
      // The browser blocks storage. The choice then lasts until the page is reloaded.
    }
  }
}
