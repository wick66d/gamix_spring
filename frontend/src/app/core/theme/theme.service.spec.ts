import { TestBed } from '@angular/core/testing';
import { ThemeService } from './theme.service';

describe('ThemeService', () => {
  const page = document.documentElement.style;

  beforeEach(() => {
    localStorage.clear();
    page.colorScheme = '';
  });

  afterEach(() => vi.unstubAllGlobals());

  it('starts light', () => {
    expect(TestBed.inject(ThemeService).theme()).toBe('light');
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
    page.colorScheme = 'dark';

    expect(TestBed.inject(ThemeService).theme()).toBe('dark');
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
