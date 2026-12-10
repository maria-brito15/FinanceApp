# Frontend

Create React App (React 19, React Router 7, Axios) with hand-written CSS. There is no UI framework: the earlier Bootstrap import was never declared as a dependency, so clean clones could not build.

## Structure

```text
frontend/src/
├── index.js                 Mounts <App/> and loads the four stylesheets
├── App.js                   Router: public routes, protected routes inside <AppShell/>
├── context/
│   ├── AuthContext.js       user + status (loading | authenticated | anonymous); login/logout
│   └── ToastContext.js      success/error toasts in an aria-live region
├── services/
│   ├── api.js               Axios instance (credentials, CSRF header), 401 handling, parseError()
│   └── finance.js           authApi, userApi, transactionApi, categoryApi
├── components/              AppShell, Dialog (native <dialog>), TransactionDialog, ConfirmDialog,
│                            charts (SVG), Icon, EmptyState, Spinner, ProtectedRoute, …
├── pages/                   Login, Register, ForgotPassword, ResetPassword, VerifyEmail, Dashboard, History, Profile
├── styles/                  tokens.css · base.css · components.css · layout.css
└── utils/format.js          Currency/date formatting, amount parsing, integer-cent maths
```

Routes: `/login`, `/register`, `/forgot-password` (only when anonymous), `/reset-password`, `/verify-email` (always reachable: opened from e-mail links), `/dashboard`, `/history`, `/profile` (only when authenticated); `/` and unknown paths redirect to `/dashboard` (and from there to `/login` if there is no session).

## Talking to the API

`services/api.js` sets `withCredentials` and Axios' XSRF options (`XSRF-TOKEN` cookie → `X-XSRF-TOKEN` header, including cross-origin). A `401` on any call other than the credential checks logs the user out locally and the protected routes redirect to `/login`. The base URL comes from `REACT_APP_API_URL` (default `http://localhost:8080`). Server validation messages (`fieldErrors`) are shown next to the matching form fields.

## Design system

Everything visual derives from CSS custom properties in `src/styles/tokens.css`:

| Group | Tokens |
|-------|--------|
| Brand | `--color-primary` (+ hover/active/soft) |
| Surfaces | `--color-bg`, `--color-surface`, `--color-surface-muted`, `--color-border*`, `--color-text*` |
| Money semantics | `--color-income` (green) / `--color-expense` (red) with `-soft` backgrounds – never reuse them for anything else |
| Feedback | `--color-info`, `--color-warning`, `--color-danger`, `--color-success` (+ soft) |
| Type | `--font-sans`, `--text-xs … --text-3xl`, weights, line heights |
| Space / shape | `--space-1 … --space-12` (4 px grid), `--radius-sm/md/lg/pill`, `--shadow-sm/md/lg`, `--icon-*`, `--control-height` |
| Motion | `--transition-fast/base`; `prefers-reduced-motion` disables animations globally |

Breakpoints (documented in `tokens.css`): **640 px** (tablet: 4-column stats, larger padding), **960 px** (laptop: persistent sidebar, two-column dashboard, split auth layout), **720 px** and below (transaction table becomes a card list) and **480 px** (compact stat cards).

Components use BEM-like class names (`.btn--primary`, `.card__header`, `.tx-table`). Income and expenses are always distinguished by sign and screen-reader text as well as colour.

## Accessibility

Semantic landmarks (`nav`, `main`, `header`), a skip link, labelled form controls with `aria-invalid`/`aria-describedby` errors, native `<dialog>` for modals (focus trap, Escape to close, focus restoration), visible `:focus-visible` rings, `aria-label` on icon-only buttons, a visually hidden data table behind each chart, live regions for toasts and filtered totals, and text colours whose contrast was computed against their intended backgrounds (body text 16:1, muted text ≥ 5.5:1, income/expense colours ≥ 4.7:1, hint/placeholder text 4.9:1 on white). An automated axe-core audit (WCAG 2.0/2.1 A and AA) runs on every screen, including the dialogs, in `e2e/run.mjs` and currently reports no serious or critical violations. Manual screen-reader testing has not been done.

## Responsive behaviour

Verified in Chromium at 1366×800, 820×1100 and 390×844 (the tablet and phone widths are checked on every `e2e` run): no horizontal overflow on the dashboard, transaction history or profile, the drawer menu opens from the top bar below 960 px, and dialogs fit the viewport.
