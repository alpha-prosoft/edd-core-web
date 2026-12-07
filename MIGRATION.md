# Migration

## Theme

edd-web-primitives no longer styles itself. A component passes `variant`,
`color`, `size` or `elevation` only when its caller does; everything else
comes from the MUI theme:

```
MUI defaults → edd-base (behaviour only) → edd look | your look
```

`web.primitives.styles/theme` is the edd look, as before; an app that passes
it looks the same. What changes:

- No `:theme` and `{}` stay plain MUI.
- A theme map is a look of its own, merged onto
  `web.primitives.styles.edd-base` and not onto the edd look. To change the
  edd look in places:

  ```clojure
  (:require [web.primitives.styles :as styles]
            [web.primitives.utils.merge :refer [deep-merge]])

  (core/init
   {...
    :theme (deep-merge styles/theme {:palette {:primary {:main "#1976d2"}}})})
  ```

- A look of your own sets what the edd look sets, e.g.
  `{:components {:MuiTextField {:defaultProps {:variant "outlined"}}}}`.
  `web.primitives.styles.edd-default` shows every key.
- A primitive rendered outside a `RawThemeProvider` gets MUI defaults.
- `RawThemeProvider` also takes a `createTheme` result and forwards its other
  props (`defaultMode`, ...) to MUI.
- Classes: `form-select-input-label` and `Switch-With-Two-Values` are gone.
  Read-only inputs carry `EddInput-underline` / `EddInput-negative`, the inner
  label of a two-value switch `EddTwoValueSwitch-label`.
- Theme keys for edd components, each with `:defaultProps` and
  `:styleOverrides {:root ...}`: `EddTwoValueSwitch`, `EddChoiceButton`,
  `EddTimerProgress`, `EddAccordion`, `EddTextEditorSaveButton`,
  `EddTextEditorDiscardButton`, `EddPageFrameAppBar`.
- The page frames render `EddPageFrameAppBar`; the Fab, the choice button, the
  accordion and the editor's buttons no longer force colour, variant,
  elevation or size.
- The error pages and the upload area take their colours from the theme.
- `:accent-palette` and `:z-index` are gone from the theme; neither MUI nor
  edd-core-web read them.
  The palette has `grid.*` and `chart.categorical1..11` for data widgets.
- Icons drawn by primitives use `currentColor`.
- A red read-only number is `error.main` of the theme (was `red`).
- MUI 9.6.0, lab 9.0.0-beta.11, x-date-pickers and x-tree-view 9.19.0.

## Login widget

Events, subs, views and effects keep their names. What changes for an app:

- English texts: "Log in" (was "Login"), "Create an account" ("Register"),
  "Email address" ("Username (e-mail)"), "Log out" ("Logout"). Tests that find
  the dialog by text need the new words, or keep the old ones:

  ```clojure
  (rf/dispatch [::login-events/init
                {:translations {:en {:login    "Login"
                                     :register "Register"
                                     :username "Username (e-mail)"
                                     :logout   "Logout"
                                     :titles   {:login    "Login"
                                                :register "Register"}}}}])
  ```

- The dialog is a `<form>`: Enter sends it and the submit button is disabled
  only while a request runs. An incomplete form says what is missing.
- `::db/username` holds the email as typed; effects trim and lower-case it
  (`utils/sent-email`) when they call Cognito.
- Errors are always translation keys, never Cognito's sentence
  (`utils/cognito-error-key`).
- The password reset moves to the code step only after Cognito answered, with
  the same notice for an address with and without an account. Its "Resend
  code" calls `ForgotPassword`.
- The email that logged in last is kept in local storage
  (`web.widgets.login/last-email`) and filled in when the dialog opens.
  Switch it off with `{:remember-email false}`.
- The password toggle switches the field to `type="text"` (was `"input"`).
- The focus starts in the password field when the email is filled in.
- The dialog's notices are in one `aria-live="polite"` region
  (`login-bar--live-region`); the notice itself no longer has `role="status"`.
  With `:announce` the app's announcer says them and the dialog has no region.
- A request that does not reach Cognito is sent again after 1 s and 3 s.
  An app that wraps the `:amplify-*` effects to retry should drop its wrapper.
- Cognito's region comes from the user pool id (`eu-central-1_…`), no longer
  always eu-west-1.
- `:focus-fallback` also applies when the opener is hidden by
  `visibility:hidden`, opacity 0, no size or an `inert`/`aria-hidden` ancestor.

New `::init` options: `:remember-email` (true), `:register-note` (none),
`:translations` (none), `:focus-fallback` (none), `:announce` (none),
`:retry-delays` (`[1000 3000]`, `[]` for none), `:region` (from the pool id),
`:consent` (none).

### `:consent`

The sign-up asks to accept documents with a required, unticked checkbox
(`login-bar--consent`, error `login-bar--consent-error`, links
`login-bar--consent-link--0`…) and is not sent without it.

```clojure
(rf/dispatch [::login-events/init
              {:consent {:documents   (fn [db]
                                        [{:href (get-in db [:tenant :terms]) :label "terms (AGB)"}
                                         {:href (get-in db [:tenant :privacy]) :label "privacy policy"}])
                         :on-accepted (fn [{:keys [email accepted-at documents]}])}}])
```

- `:documents` is a vector or a fn of the app db. A document without `:href`
  is left out; with none left there is no checkbox.
- `:on-accepted` is called once Cognito created the account. The same map
  stays under `::db/consent-accepted` (`::subs/consent-accepted`) through the
  confirmation and the first login, until logout or a reload.
- Cognito's `SignUp` gets it as `ClientMetadata` for a pre sign-up trigger:
  `consent-accepted-at` (ISO time) and `consent-documents` (the links, comma
  separated).
- Texts: `:consent {:sentence :separator :last-separator}` and
  `:accept-consent` in `:translations`.

## `:classes` removed

`:classes` was left over from MUI v4 `withStyles`. Nothing filled it, so every
`(:x classes)` was `nil` and no style behind it was ever applied. It is gone:

- Page panels are called with no arguments.
- `body` in `web.widgets.page-frame.page` and `web.widgets.frame.page` renders
  the page directly; `menu-item` takes only the item.
- The template no longer has `styles.cljs` or a `:styles` key.

Your app looks the same after migrating, because none of these styles worked.
Existing panels with a `[classes]` argument keep working (it is `nil`), so the
steps below are cleanup.

### Steps

1. Drop the argument from page panels:

   ```clojure
   ;; before
   (defn main-panel
     [classes]
     ...)

   ;; after
   (defn main-panel
     []
     ...)
   ```

2. Delete every `:class-name (:x classes)` and `{:keys [classes]}`.

3. If your own `body` wraps the page in `r/reactify-component` to read
   `props.classes`, render the page directly:

   ```clojure
   (defn body
     [{:keys [theme] :as ctx}]
     [RawThemeProvider {:theme theme}
      [page ctx]])
   ```

4. Remove `:styles` from `core/init` and its namespace, unless you use
   `web.widgets.page-frame.page` (see below).

5. Style with `:sx` on the component, and put app-wide colors and typography
   in `:theme` (passed to MUI `createTheme`):

   ```clojure
   [RawButton {:sx {:ml "auto"}} "Save"]

   (core/init
    {...
     :theme {:palette {:primary {:main "#1976d2"}}}})
   ```

### `page-frame` `:styles`

`web.widgets.page-frame.page` still applies `:styles`: each key becomes a CSS
class selector under the page. Match it with a plain string class name:

```clojure
(defn styles
  [_theme]
  {:highlight {:color "green"}})

[:div {:class-name "highlight"} "..."]
```
