import { Component } from '@angular/core';

/** Blocks that fill up one after another. Appears only when loading takes a moment, so quick pages don't flicker. */
@Component({
  selector: 'app-loading',
  template: `
    <span class="unseen" role="status">Loading…</span>
    <i></i><i></i><i></i><i></i><i></i><i></i>
  `,
  styles: `
    :host {
      display: flex;
      gap: 6px;
      justify-content: center;
      padding: 4rem 0;
      animation: appear 0.3s steps(1);
    }

    i {
      width: 16px;
      height: 16px;
      background: var(--green);
      animation: fill 1.2s steps(1) infinite;
      animation-delay: calc(var(--at) * 0.13s);
    }

    i:nth-of-type(1) {
      --at: 0;
    }
    i:nth-of-type(2) {
      --at: 1;
    }
    i:nth-of-type(3) {
      --at: 2;
    }
    i:nth-of-type(4) {
      --at: 3;
    }
    i:nth-of-type(5) {
      --at: 4;
    }
    i:nth-of-type(6) {
      --at: 5;
    }

    @keyframes appear {
      from {
        opacity: 0;
      }
    }

    @keyframes fill {
      50% {
        background: var(--green-mint);
      }
    }
  `,
})
export class LoadingComponent {}
