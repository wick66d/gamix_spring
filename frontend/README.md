# Gamix frontend

Angular 21 app for the Gamix backend.

## Run it

You need the backend on port 8080 and Keycloak on port 8085:

1. In the project root: `docker compose up -d`
2. Start the backend with the `local` profile.
3. In this folder: `npm ci` once, then `npm start`.
4. Open http://localhost:4200. Keycloak only accepts exactly this address, so `127.0.0.1` can't log in.

| Command         | What it does                       |
| --------------- | ---------------------------------- |
| `npm start`     | Dev server that reloads on changes |
| `npm test`      | Unit tests, runs again on changes  |
| `npm run build` | Production build into `dist/`      |

Keep `package-lock.json` in Git: npm 11.5 crashes when it has to work out the dependencies without it.

## Where things are

| Folder                  | Contents                                                                 |
| ----------------------- | ------------------------------------------------------------------------ |
| `src/app/core/models`   | The backend's DTOs and enums, with the same names as the Java classes    |
| `src/app/core/services` | One service per controller. Every backend endpoint has a method here     |
| `src/app/core/auth`     | Login, token renewal, the guards and the interceptor that adds the token |
| `src/app/core/http`     | Error messages, idempotency keys, query parameters                       |
| `src/app/core/theme`    | Light and dark mode                                                      |
| `src/app/features`      | The pages: `catalog`, `orders`, `seller`, `admin`                        |
| `src/app/shared`        | Small pieces that several pages use                                      |
| `src/styles`            | The design, see below                                                    |

## How it fits together

- **Calls to the backend** go to `/api/...`. The dev server removes `/api` and passes them on to port 8080
  (`proxy.conf.json`), so the backend needs no CORS setup. A real deployment needs the same rule in its web server.
- **Numbers and dates:** `Long` and `BigDecimal` arrive as `number`, `UUID` and `Instant` as text.
- **Errors:** the backend sends its own messages as plain text. `errorMessage()` shows those and replaces
  everything technical with a neutral sentence.
- **Money:** `IdempotencyKeys` keeps one key per payment, payout and refund until it is finished. A double click or
  a reload then repeats the first request and doesn't move the money twice.
- **What a user can do with an order** is decided in `features/orders/order-rules.ts`. It follows the state checks in
  `Order.java` and the table in `DisputeReason.java`, so change both together.
- **A seller's balance** lives in `shared/seller-account.service.ts`. The header, the selling page and the button to pay
  with it all read it from there. Call `refresh()` after everything that moves the user's own money.
- **Finding an order:** every order shows its ID. An admin opens it with `/admin/orders?id=...`.

## Design

White on the green `#1a8f3f`, and green on white for everything you read. The other colors are shades of that green; only
errors are red. Titles and texts use Hanken Grotesk. Codes, order numbers and stock use the pixel font Departure Mono.

| What                                  | Where                                                               |
| ------------------------------------- | ------------------------------------------------------------------- |
| All colors                            | `src/styles/colors.css`                                             |
| Text, page layout                     | `src/styles/base.css`                                               |
| Buttons and fields                    | `src/styles/controls.css`                                           |
| Cards, lists, tabs, messages          | `src/styles/blocks.css`                                             |
| Pixel art, 3D and animations          | `src/app/shared/pixel`                                              |
| The market stall                      | `src/app/shared/pixel/stall.ts` and `features/catalog/market-stall` |
| The login page, on Keycloak's address | `docker/keycloak/themes/gamix/login`                                |

- **The green is in three more places:** `src/index.html`, `public/favicon.svg` and the login page. The stall has its own
  shades in `stall.ts`.
- **White text on the green has to be large and bold** (19px or more), otherwise it is hard to read. For smaller text use
  `--green-deep` behind it.
- **What you can click stands out** from the page and goes down when you press it. What you can only read is flat.
- **Building a page:** a `page` starts with a `band on-green` for the title. Below it come the classes from `blocks.css`,
  such as `stack`, `grid`, `card` and `row`. A button gets `primary` when it is the main thing to do there.
- **New pixel art** is text in `sprites.ts`, one character per pixel. `<app-sprite name="coin" />` shows it flat.
  `<app-voxel name="coin" />` also turns it into a solid object that spins while the mouse is over the `appHoverArea`
  around it.
- **Monsters:** sellers have no pictures, so `creature.ts` draws a monster from their ID. It is always the same one.
- **Animations stop** for people who turned them off in the settings of their computer. Keep it that way:
  `prefersReducedMotion()` tells it to TypeScript, and `base.css` handles the stylesheets.
- **Dark mode** only starts when somebody uses the button in the header. The browser remembers that choice. The login page
  is on Keycloak's own address and always light.

## Adding an endpoint

1. Add the request and response types to `core/models`.
2. Add the method to the matching service.
3. Add a line to `core/services/api-calls.spec.ts` with the request the controller expects.
