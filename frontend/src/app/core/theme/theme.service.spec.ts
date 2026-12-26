import { TestBed } from '@angular/core/testing';
import { ThemeService } from './theme.service';

describe('ThemeService', () => {
  const page = document.documentElement.style;
  let systemIsDark: boolean;
  let systemChanged: () => void;

  beforeEach(() => {
    systemIsDark = false;
    vi.stubGlobal('matchMedia', () => ({
      get matches() {
        return systemIsDark;
      },
      addEventListener: (_: string, listener: () => void) => (systemChanged = listener),
    }));
    localStorage.clear();
    page.colorScheme = '';
  });

  afterEach(() => vi.unstubAllGlobals());

  it('follows the computer until the visitor picks one', () => {
    const service = TestBed.inject(ThemeService);
    expect(service.theme()).toBe('light');

    systemIsDark = true;
    systemChanged();

    expect(service.theme()).toBe('dark');
    expect(page.colorScheme).toBe('');
  });

  it('switches the page and remembers the choice', () => {
    const service = TestBed.inject(ThemeService);

    service.toggle();
    expect(service.theme()).toBe('dark');
    expect(page.colorScheme).toBe('dark');
    expect(localStorage.getItem('gamix-theme')).toBe('dark');

    service.toggle();
    expect(service.theme()).toBe('light');
    expect(page.colorScheme).toBe('light');
    expect(localStorage.getItem('gamix-theme')).toBe('light');
  });

  it('starts with the choice that index.html put on the page', () => {
    page.colorScheme = 'light';
    systemIsDark = true;

    expect(TestBed.inject(ThemeService).theme()).toBe('light');
  });

  it('still switches when the browser blocks storage', () => {
    vi.stubGlobal('localStorage', {
      setItem: () => {
        throw new Error('blocked');
      },
    });
    const service = TestBed.inject(ThemeService);

    service.toggle();

    expect(service.theme()).toBe('dark');
    expect(page.colorScheme).toBe('dark');
  });
});
