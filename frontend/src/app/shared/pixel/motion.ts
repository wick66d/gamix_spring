/** Some people get dizzy or distracted. They turn animations off in the settings of their computer. */
export const prefersReducedMotion = () => matchMedia('(prefers-reduced-motion: reduce)').matches;

/**
 * Calls back before every new frame until the callback returns false. Returns a function that stops it earlier.
 * The callback gets the seconds since the last frame, at most 0.05: nothing jumps after the tab was in the background.
 */
export function animate(frame: (seconds: number) => boolean): () => void {
  let last = performance.now();
  let request = requestAnimationFrame(function next(now) {
    const seconds = Math.min(Math.max((now - last) / 1000, 0), 0.05);
    last = now;
    if (frame(seconds)) {
      request = requestAnimationFrame(next);
    }
  });
  return () => cancelAnimationFrame(request);
}

/** Goes from 0 to 1 like something that falls and bounces a few times. Time runs from 0 to 1. */
export function bounce(time: number): number {
  const t = Math.min(Math.max(time, 0), 1) * 2.75;
  if (t < 1) return t * t;
  if (t < 2) return (t - 1.5) ** 2 + 0.75;
  if (t < 2.5) return (t - 2.25) ** 2 + 0.9375;
  return (t - 2.625) ** 2 + 0.984375;
}
