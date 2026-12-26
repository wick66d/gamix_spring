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
| `src/styles.css`        | The whole design                                                         |

## How it fits together

- **Calls to the backend** go to `/api/...`. The dev server removes `/api` and passes them on to port 8080
  (`proxy.conf.json`), so the backend needs no CORS setup. A real deployment needs the same rule in its web server.
- **Numbers and dates:** `Long` and `BigDecimal` arrive as `number`, `UUID` and `Instant` as text.
- **Errors:** the backend sends its own messages as plain text. `errorMessage()` shows those and replaces
  everything technical with a neutral sentence.
- **Money:** `IdempotencyKeys` keeps one key per payment, payout and refund until it is finished. A double click or
  a reload then repeats the first request and doesn't move the money twice.
- **What a user can do with an order** is decided in `features/orders/order-rules.ts`. It follows the state checks in
  `Order.java`, so change both together.

## Design

A first prototype with three colors: white, black and the purple `#712ddb`. Dark mode swaps white and black.

- **Changing a color:** all of them are at the top of `src/styles.css`. The purple is also in `public/favicon.svg` and in
  Keycloak's login page (`docker/keycloak/themes/gamix/login/resources/css/styles.css`).
- **Purple is never a text color.** It is dark enough for white text on it, but too dark to read on black.
- **Building a page:** use the classes in `src/styles.css`, such as `stack`, `grid`, `card`, `row`, `badge`, `tabs` and
  `fields`. A button gets `primary` when it is the main thing to do there.
- **Light or dark** follows the computer's setting until somebody uses the button in the header. The browser remembers
  that choice. The login page is on Keycloak's own address, so it can only follow the computer.

## Adding an endpoint

1. Add the request and response types to `core/models`.
2. Add the method to the matching service.
3. Add a line to `core/services/api-calls.spec.ts` with the request the controller expects.
