import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HoverAreaDirective } from './hover-area.directive';
import { VoxelComponent } from './voxel.component';

@Component({
  imports: [HoverAreaDirective, VoxelComponent],
  template: `<div appHoverArea><app-voxel name="coin" /></div>`,
})
class HostComponent {}

describe('VoxelComponent', () => {
  let reducedMotion: boolean;
  let fixture: ComponentFixture<HostComponent>;

  const area = () => fixture.nativeElement.querySelector('div') as HTMLElement;
  const isSolid = () => !fixture.nativeElement.querySelector('canvas').hidden;
  const point = async (type: string, pointerType = 'mouse') => {
    area().dispatchEvent(new PointerEvent(type, { pointerType }));
    await fixture.whenStable();
  };

  beforeEach(async () => {
    reducedMotion = false;
    vi.stubGlobal('matchMedia', () => ({ matches: reducedMotion }));
    const nothing = () => {};
    vi.spyOn(HTMLCanvasElement.prototype, 'getContext').mockReturnValue({
      clearRect: nothing,
      beginPath: nothing,
      lineTo: nothing,
      fill: nothing,
    } as unknown as RenderingContext);
    fixture = TestBed.createComponent(HostComponent);
    await fixture.whenStable();
    vi.useFakeTimers({
      toFake: ['requestAnimationFrame', 'cancelAnimationFrame', 'performance'],
    });
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('is a flat picture at first', () => {
    expect(isSolid()).toBe(false);
  });

  it('spins while the mouse is over the area, and finishes the turn afterwards', async () => {
    await point('pointerenter');
    vi.advanceTimersByTime(1000);
    expect(isSolid()).toBe(true);

    await point('pointerleave');
    vi.advanceTimersByTime(100);
    expect(isSolid()).toBe(true);
    vi.advanceTimersByTime(3000);
    expect(isSolid()).toBe(false);
  });

  it('ignores fingers, which never leave again', async () => {
    await point('pointerenter', 'touch');

    expect(isSolid()).toBe(false);
  });

  it('stays flat for people who turned animations off', async () => {
    reducedMotion = true;

    await point('pointerenter');

    expect(isSolid()).toBe(false);
  });
});
