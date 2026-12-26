import { computed, DOCUMENT, inject, Injectable, signal } from '@angular/core';

export type Theme = 'light' | 'dark';

/** The script in index.html reads the same key, so that the page never starts in the wrong color. */
const STORAGE_KEY = 'gamix-theme';

/** Light or dark mode. Follows the computer's setting until the visitor picks one. */
@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly page = inject(DOCUMENT).documentElement.style;
  private readonly systemIsDark = matchMedia('(prefers-color-scheme: dark)');

  private readonly picked = signal(this.page.colorScheme as Theme | '');
  private readonly system = signal(this.systemTheme());

  readonly theme = computed(() => this.picked() || this.system());

  constructor() {
    this.systemIsDark.addEventListener('change', () => this.system.set(this.systemTheme()));
  }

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

  private systemTheme(): Theme {
    return this.systemIsDark.matches ? 'dark' : 'light';
  }
}
