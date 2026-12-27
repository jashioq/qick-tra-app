# Quick Tra

Kotlin Multiplatform app for Android and iOS with a shared Compose Multiplatform UI.

* [shared](./shared/src) holds the app: UI, presentation, domain, data, DI and tests.
* [androidApp](./androidApp) is the Android entry point (`Application` starts Koin, `MainActivity` shows `App()`).
* [iosApp](./iosApp) is the iOS entry point (`iOSApp.init` starts Koin, SwiftUI hosts `App()`).

## Layout

All paths are under `shared/src/commonMain/kotlin/com/jan/quicktra/`.

| Package | Contents |
|---|---|
| `presentation/base` | `BaseViewModel` |
| `presentation/root` | `RootViewModel`, `RootState` |
| `presentation/<feature>/<screen>` | One screen |
| `ui/glass` | Glass UI: the light, the frosted background, glass plates and etching |
| `ui/language` | Puts the UI into the app language |
| `navigation` | Routes, nav config, `NavDisplay`s |
| `domain/model` | App models |
| `domain/analytics` | The events and what sends them, see [Analytics](#analytics) |
| `domain/repository` | Repository interfaces |
| `data/repository` | Repository implementations |
| `data/analytics`, `data/config` | The connection to PostHog, for events and for the config |
| `data/network` | HTTP client, remote data source and its request and response types |
| `data/database` | Room database, DAO and entities |
| `data/datastore` | DataStore |
| `di` | Koin modules and `initKoin` |

There is no use-case layer by default: ViewModels call repositories directly (see [Data layer](#data-layer)).

## Glass UI

`GlassScene` holds one light. Everything inside shows it or reacts to it. `App()` puts it around
`RootNavigation`, so the light carries on from screen to screen, from the onboarding on.

| What | Does |
|---|---|
| `GlassScene(light, frost, lightsUp)` | Shares the light and the frost. Draws nothing itself. `lightsUp` brings it up out of the dark, see [Starting the app](#starting-the-app) |
| `FrostedBackground()` | The frosted sheet with the light behind it. `RootNavigation` puts one behind all screens |
| `Modifier.glassPlate(cornerRadius, style)` | Makes any component a raised plate of glass |
| `GlassButton(onClick, enabled, cornerRadius, style)` | A plate that can be clicked, with its content in the center |
| `GlassBottomSheet(isOpen, onDismiss)` | A sheet of frosted glass that comes up over all screens, see [below](#the-bottom-sheet) |
| `Modifier.glassClickable(enabled, press, onClick)` | Only the click of a `GlassButton`, for a plate drawn by something else. Comes before `glassPlate` |
| `Modifier.meltingPlates(gap, melt)` | A pill and a circle that melt into one pill as `melt` goes from 0 to 1 |
| `Modifier.etched(scale, style, contentKey, live)` | Cuts any content into the glass instead of drawing it. `contentKey` and `live` are for text fields |
| `EtchedText`, `EtchedIcon` | Text and icons that are etched |
| `EtchedTextField` | A single line to type into, etched. Brings no plate |
| `LightState` | The light: position, color, brightness, radius, depth, target and whether it is loading |
| `OrbitingLightEffect(light, orbit)` | Moves the light around along the edges, to its target and back, or to the center while loading |
| `LightTargetEffect(target)` | Keeps the light at a target while the screen is there |
| `TiltingLightEffect(tilt)` | Lets tilting the phone push the light away from its target, while it always drifts back |
| `FlashingLightEffect(light, normalColor, flashes)` | Gives the light its normal color, and flashes it in bright ones while it is loading |
| `LivelyEffect(isAnimating)` | Keeps the frame rate high during an animation that only changes a shape or a color |
| `rememberDaylightColor(daylight)` | A color for the time of day: blue at 10:00, white at 16:00, amber at 22:00, white at 4:00 |

```kotlin
Box(Modifier.fillMaxSize()) {
    FrostedBackground()
    Column(Modifier.glassPlate(cornerRadius = 32.dp).padding(24.dp)) {
        EtchedText("A card", 24.sp)
    }
}
```

`glassPlate` and `etched` only draw. Size, clicks and padding belong to the component.

### Changing the look

The defaults of `GlassPlateStyle`, `EtchStyle` and `Frost` are the look of the app. Change them there
to restyle everything, or pass a style to change a single component:

```kotlin
EtchedText("Play", 17.sp, style = EtchStyle(depth = 1f))
Modifier.glassPlate(style = GlassPlateStyle(shine = 0.5f))
EtchedText("Now", 17.sp, style = EtchStyle(glows = true)) // even away from the light
Row(Modifier.etched(scale = 24.dp)) { /* anything with a transparent background */ }
```

Etched content glows or it doesn't. There is only one strength, `GLOW` in `Etched.kt`. What glows are
the input bars, the plates of details, and the settings except for their current values.

### Controlling the light

Screens get the light from the scene, and the effects in `App()` act on three of its properties:

* `isLoading` shows that something is being waited for: the light goes to the center of the
  screen and flashes in five bright colors. Screen1 sets it while a translation is being made.
* `target` takes the light somewhere and keeps it there until it is null again. It is a
  fraction of the scene, such as `Offset(0.2f, 0.8f)`. Screens set it with `LightTargetEffect`, which
  sorts out who has the light while one screen follows another. Screen1 sends it to the top center
  while the keyboard is open, and the details send it to the center of the screen, and so do the onboarding and an open bottom sheet.
* `nudge` moves it away from its target. On the details, during the onboarding and with a bottom sheet open, `TiltingLightEffect` sets it: a tilt pushes the
  light within a circle as wide as the screen, and all the while it drifts back. `LightTilt` has the
  sensitivity and the drift. The simulator has no motion sensor, so try it on a phone.

The path around the edges waits while the light is elsewhere. After a target, it starts again from its
top center.

```kotlin
val light = LocalGlassScene.current.light

DisposableEffect(state.isTranslating, light) {
    light.isLoading = state.isTranslating
    onDispose { light.isLoading = false }
}
```

All other properties can be set at any time too, except where an effect in `App()` already does:
`OrbitingLightEffect` sets the position, and `FlashingLightEffect` sets the color, and
while loading the brightness and radius too. `LightOrbit`, `LightFlashes` and `Daylight` hold their
settings. Don't flash more than three times a second: it can trigger seizures.

### Pressing a plate

A plate that is pressed sinks in a little. Light wells up in it under the finger, runs through it to its
edges and dies away after the finger is gone. `GlassPress` animates it, `TOUCH_SOURCE` is the light in
the shaders, and `glassClickable` puts the two together. The plate and all etching inside it look for the
press by themselves, so there is nothing to do for a new button. The timing is at the top of
`GlassPress.kt`.

### The bottom sheet

```kotlin
GlassBottomSheet(
    isOpen = state.isSheetOpen,
    onDismiss = { onAction(SettingsAction.SheetDismissed) },
) {
    /* plates */
}
```

`GlassListSheet` is the same for a long list. It only composes the items that can be seen, and its `maxHeight` is a
share of the height of the screen. In both, what scrolls out at the top or the bottom melts into the glass.

It can be called anywhere inside the `GlassScene`, which shows it over everything else. It is as high
as its content. What doesn't fit on the screen scrolls. While it is open, the light stays in the center
of the screen, and tilting the phone moves it like on the details.

* `GlassSheetState.progress` drives everything, from 0, out of sight, to 1, open. The place and size of
  the sheet, the screens moving away under it and the light on both are derived from it. So they stay in
  step, whether a spring or a finger moves it. Above 1 the sheet is pulled up and resists.
* `GlassSurface` is how near something is to the light. The sheet comes from near it, so it starts out
  bright, and the screens move away from it. `setSceneUniforms` turns that into light, so every plate and
  all etching on either of them follows by itself.
* `recedingUnder` draws the screens into a layer, once, and `SHEET_SHADER` makes the whole picture out of
  that: the screens out of focus with the shadow on them, and the sheet that frosts them and bends them at
  its edge. Without a sheet, it costs nothing.

The springs and the sizes are at the top of `GlassSheetState.kt`, `GlassBottomSheet.kt` and
`SheetGlass.kt`.

### Revealing a translation

`Screen1Animation` runs the steps from the click to the finished list, and has their durations at the
top. Two things keep plates from jumping or overlapping:

* The new translation is the first item of the list from the moment it replaces the melted bar. It
  only grows and moves from there, and is never swapped again.
* The bar is the first item of the same list, so it scrolls along. `Modifier.slidingIn` derives its
  place and the space it takes from one shared value.

The ViewModel stays busy until the screen reports `NewTranslationShown`. `Screen1AnimationTest`
measures the plates in the rendered frames.

### Onboarding

A single screen that shows what the app is for, and asks for the translation language.

- The background is `PhraseShowcase`: rows of phrases move from right to left without an end. They come in
  as they sound, and turn into how they are written as they cross the screen. `HeardPhrase.kt` has the
  phrases, and `PhraseShowcase.kt` the speeds and sizes. There are as many rows as fit. `litByScene` makes
  them brighter where the light is, and they are faint behind the headline and the buttons.
- The `Headline` is in Polish first, and is replaced by the language of the app character by character. If
  the app is in Polish, it is in English first. `LineReplacement` has when which character changes. After
  that, a `shimmer` in the color of the light passes over it from time to time, and a tap brings the first
  text back for two seconds.
- The language of the phone is chosen already, if the app can translate into it, and glows. A click
  on its plate opens the `LanguageSheet`, and what is chosen there takes its place. The choice is only stored by the button, right before the flag
  that ends the onboarding.

Unlike everywhere else but on the update screen, the text is normal text: only what can be clicked is made of glass. In the end, the
main screens slide up.

`OnboardingLightEffect` keeps the light at the top for a second, and then in the center, where it follows
a tilt.

In debug builds, the settings have a button that resets the onboarding, so that it is shown again.
`isDebugBuild` tells which build it is.

### Starting the app

The launch screen, the empty `Surface` while the settings are read, and the dark `GlassScene` all have
the color of `Frost`, so nothing can be seen of the change from one to the other. The launch screen has it
from `LaunchBackground` in the asset catalog: change both together.

`LightingUp` then fades the scene in, once the app is ready:

* After an install, iOS compiles the shaders for a second or so. Compose draws in another thread, so
  meanwhile the app gets its frames in time, but none of them are shown. An animation would be over before
  anyone sees it. `LocalFrameOnScreen` tells which frames are really shown.
* What covers the scene is not quite opaque. Otherwise nothing under it would be drawn, and the shaders
  would only be compiled during the fade.
* An animation that should be seen from its start waits for `GlassSceneState.isVisible`, which is true as
  soon as the fade starts. So everything moves from the first moment that it can be seen.

### Searching words

`HomeScreen` holds three pages next to each other: the settings, all words, and on the right Screen1,
where the app starts. Swiping between them closes the keyboard, and `PageDots` show which one it is.
`MainLayout.kt` has what the main screens share: sizes, paddings and the layout of details.

Details can be left with a swipe to the right that starts anywhere, not only at the edge of the screen.
`Modifier.swipeToGoBack` does that for any screen with a back button: it reports the swipe to the
navigation like the system's own, so the screen follows the finger. While screens slide,
neither can be touched at all: `rememberTouchAfterArrivalNavEntryDecorator` sees to that.

`WordSearch` looks at each word, its reading and its meaning, without regard to case, accents or the
kind of kana. The best match comes first: the whole text, then a whole word, the start, something
inside, and last something misspelled. One typo is allowed from three characters on, two from seven.
If a whole word matches exactly, misspelled matches are left out.

### Performance

Every frame draws the whole screen, and the shaders run for all of it. So a cool phone takes few
frames that are cheap to draw, and a smooth one has the slow work done before an animation starts.

**Fewer frames**

* `sceneFrameRate` sets how often the screen is drawn:

  | What happens                                                         | Frames per second      |
  |----------------------------------------------------------------------|------------------------|
  | Only the light goes around                                           | 30                     |
  | The light glides or loads, or during a `LivelyEffect`                | 60                     |
  | A touch or a typed key and the second after it, or a component moves | as many as it can show |

  The full rate starts when the finger comes down. If it came only once something moves, the first
  frames of every animation would be slow. The keyboard is not part of the scene, so `EtchedTextField`
  asks for the full rate itself whenever its text changes.
* Nothing is drawn while the light rests, such as on the details. `OrbitingLightEffect` and
  `TiltingLightEffect` wait for a change instead of for the next frame. `RestingLightTest` checks it.
* A text field is etched again when its text changes, and otherwise only a few times per second for
  the cursor.

**Cheaper frames**

* The etching is blurred once per shape, in `EtchBlurs`, and not for every pixel of every frame.
* The shaders skip what doesn't show: the empty area around etched content, and the bent edge on the
  flat face of a plate.
* The screens under a sheet are drawn once per frame, and without their grain once out of focus.

**No delay the first time**

* The GPU compiles a shader when it is first drawn, and again for some new ways to draw it. iOS keeps what it
  has compiled, so this only takes time after an install or an update. `ShaderWarmUp` has it done while the app
  is still dark: it draws one of everything there is, and an open sheet. What draws in a new way, such as another
  shader, blend mode or size of a blur, belongs in there.
* A blur never changes its size. Each size is a shader of its own, so a growing blur would compile one
  after the other while it moves. The screens under a sheet fade over to a blurred version instead.
* `KeyboardWarmUp` lets iOS load its keyboard at the start too.
* `EtchBlurs` are made in the background, so a new screen can slide in at once. Etched content shows
  a frame or two later. `LocalEtchesAtOnce` turns that off.

**To keep it that way**

* Anything that waits for a frame causes one. A loop around `withFrameNanos` or an endless animation
  keeps the phone drawing even if nothing changes. Wait with `snapshotFlow` instead.
* Put a `LivelyEffect` next to an animation that only changes a shape or a color.
* Judge the speed in a Release build on a phone. Kotlin is not optimized in Debug.

### Limits

* A plate paints the sheet it lies on, not what is really under it. A plate on top of another plate
  hides that one. Only the bottom sheet shows what is really under it.
* The edge of a plate is never wider than its corner radius.
* Only the alpha of etched content counts. A color emoji becomes a solid shape.
* The etching assumes the default brightening of a plate (`PLATE_FACE` in `EtchShader.kt`).
* The shaders need Android 13. Older versions show a plain dark background, no plates, and etched
  content drawn normally.

## Screen files

```
presentation/<feature>/<screen>/
  XState.kt      data class state (+ sealed interface XNavigation if the ViewModel decides navigation)
  XAction.kt     sealed interface, named after what the user did (StartClicked, TextChanged)
  XViewModel.kt  extends BaseViewModel<XState, XAction>
  XScreen.kt     stateful: koinViewModel, collectAsStateWithLifecycle, navigation, calls XContent
  XContent.kt    stateless: (state, onAction, modifier) + @Preview
```

* Only `XScreen` touches the ViewModel.
* `XContent` gets the state and a single `onAction` lambda.
* No display strings in state or ViewModels. UI text lives in
  `shared/src/commonMain/composeResources/values/strings.xml`, and in Polish in `values-pl`, see
  [Languages](#languages).

## Languages

`Language` has every language that can be translated into. The app itself can only be in those with
`isAppLanguage`. What is chosen glows, wherever languages are listed. The settings have two, stored by `SettingsRepository`:

* **App language**: of all UI text. Until one is chosen, it is the phone's if the app has it, and
  English otherwise. `AppLanguage` in `App()` switches it while the app runs, so screens stay as they are.
* **Translation language**: what new translations are made in. Chosen in the onboarding.

To add one to translate into:

1. Add it to `Language` with its ISO 639-1 code. Try the service with it first: it takes any code, but doesn't
   write every language well.
2. Add its name to all `strings.xml` and to `LanguageName.kt`. `LanguageSheet` sorts by name.

To let the app be in it too:

1. Set `isAppLanguage`.
2. Add `composeResources/values-<code>/strings.xml` with all strings. Missing ones show in English.
3. Add its name in itself to `values` only, and to `SettingsContent`.

## ViewModels

* `onAction` is synchronous. Launch in `viewModelScope` only for async work.
* No action or effect channels, no injected `CoroutineScope` or logger. `Analytics` is the exception, for
  [what the user did](#analytics).
* A ViewModel without user actions (`RootViewModel`) does not extend `BaseViewModel`. It exposes a
  `StateFlow` built with `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)`.

## Analytics

`Analytics.track(event)` is the only way to send an event. `AnalyticsEvent` has all of them, with the names and
properties that [PostHog](https://eu.posthog.com) stores. What the user typed, and what came back for it, is
never in there, not even in the message of an error. The privacy policy, the legal screen and the App Store label
rely on that.

| Who | Reports |
|---|---|
| Repositories | What happened: a translation was requested, made or deleted, or that failed |
| ViewModels | What the user did: finished the onboarding, changed a setting, clicked a phrase or a word |
| `TrackScreen` in the navigation | Which screen is shown. `ScreenTracker` measures for how long |
| `trackEvent` | Whatever only exists in Swift |

* Composables don't send events. A click that a screen handles itself goes to the ViewModel as well.
* `DefaultAnalytics` adds the time since the start of the app and both languages to every event. PostHog adds
  the version and the phone.
* Going to the background sends `screen_left`, and coming back `screen_viewed` with `is_return`. So no time is
  lost if the app never comes back.
* `translation_id` is only unique on one phone. Together with PostHog's id of the installation, it always is.
  `request_id` connects a request with its result or error.
* Debug builds print their events instead of sending them. `SENDS_EVENTS_OF_DEBUG_BUILDS` in `AppIds.kt`
  changes that.

To add an event, add a class to `AnalyticsEvent` and track it.

## Remote config

`ConfigRepository.config` has what can be changed without a release. It is loaded whenever the app comes to the
foreground, and every five minutes while it is there. It is stored, so the last one counts at the next start and
offline. If it has an error, the last one stays too.

In PostHog, it is the JSON payload of the flag `app_config`, which has to be on for everyone:

```json
{
  "update": {
    "versions": ["1.0", "1.1"],
    "showFrom": "2027-01-10T18:00:00+01:00",
    "forceFrom": "2027-01-17T18:00:00+01:00"
  }
}
```

To add something, add a property with a default to `AppConfig`, and inject `ConfigRepository` where it is needed.
Everybody can read it, so no secrets.

### Updates

The `versions` in `update` show `UpdateScreen`. These three values are needed. `header` and `details` are optional
and replace the text of the screen, by language:

```json
"header": { "en": "Big news", "pl": "Wielkie zmiany" },
"details": { "en": "Get the new version from the App Store." }
```

Where a language is missing, the screen says what is in `strings.xml`.

* From `showFrom` on, it is there whenever the app starts, and can be put off until the next start. It never
  comes up while the app is in use.
* From `forceFrom` on, there is only the button to the App Store. That comes at that very moment, even while the
  app is in use. If both times are the same, it is forced from the beginning.

It is a `RootState` like the onboarding and not a route, so there is no way around it.

* A version is what the App Store shows, `MARKETING_VERSION` in `Config.xcconfig`. Each one has to be listed.
* The app looks at the clock of the phone. To be there everywhere on time, publish the config well before: a
  phone has to have loaded it.
* Only list versions once the new one can be downloaded everywhere.
* To let everybody in again, remove `update` or turn the flag off.

`APP_STORE_ID` in `AppIds.kt` has to be set, or the button leads nowhere.

## Legal

`LegalScreen` opens from the settings. It says which service gets what, links to the privacy policy and lists the
licenses. `docs/privacy-policy.md` is the policy. The repository `policy-host` has a copy as `index.md`, which GitHub Pages
serves at `PRIVACY_POLICY_URL` in `AppIds.kt`. If another service than AWS translates, change the screen and
the policy together.

What the app collects is declared in four places that have to agree: `LegalScreen`, the policy,
`iosApp/iosApp/PrivacyInfo.xcprivacy` and the privacy label in App Store Connect. A new dependency goes into
`OpenSourceLicense`.

## Navigation events

ViewModels never know about routes or the back stack. Pick by who decides to navigate.

### A click that needs no logic: handle it in `XScreen`

`XContent` still reports the click through `onAction`. `XScreen` calls the navigation lambda itself
instead of forwarding the action:

```kotlin
val openScreen2 = dropUnlessResumed { onOpenScreen2(state.text) }

Screen1Content(
    state = state,
    onAction = { action ->
        when (action) {
            Screen1Action.OpenScreen2Clicked -> openScreen2()
            else -> viewModel.onAction(action)
        }
    },
)
```

* Wrap click navigation in `dropUnlessResumed`. It drops clicks that reach a screen after it has
  stopped being resumed, for example while it is transitioning.
* **It does not stop a fast double tap.** `NavDisplay` pauses the outgoing screen only once the
  transition starts, a few frames after the push, and a second tap before that pushes twice.
* A later second tap goes to the incoming screen. An unguarded button in the same spot reacts to it
  (`Start` sits where `Next` was).
* The ViewModel's `when` keeps an empty branch for the action (`-> Unit`).

### The ViewModel decides: navigation is state

Use this when navigating depends on validation or async work. The details go back this way once the
translation is deleted.

```kotlin
// XState.kt
data class XState(val navigation: XNavigation? = null)

sealed interface XNavigation {
    data object Next : XNavigation
}

// XScreen.kt
LaunchedEffect(state.navigation) {
    when (state.navigation) {
        XNavigation.Next -> {
            onNext()
            viewModel.onAction(XAction.NavigationHandled)
        }

        null -> Unit
    }
}
```

The ViewModel sets `navigation`, and `NavigationHandled` sets it back to `null`. No channels or
effect flows.

### Data already implies it: no event

Finishing onboarding only flips the stored flag, and `RootNavigation` slides the main screens in.
Resetting it does the opposite.

## Routes and back stacks

* Routes live in `navigation/Route.kt`, as `@Serializable` types nested in `Route : NavKey`.
* `navigation/NavConfig.kt` registers all of them for serialization (required on iOS). Nothing to add
  for a new route.
* `OnboardingNavigation` and `MainNavigation` each own a `NavDisplay` and a back stack. Only these
  files touch the back stack. Screens take plain lambdas (`onNext`, `onOpenScreen2`).
* Entry decorators give each entry its own saved state and ViewModel, plus the result bus.
* Route arguments reach the ViewModel as Koin parameters: `koinViewModel { parametersOf(text) }`.
* `Route.Home` is Screen1, the words and the settings. Swiping between them is a pager, not navigation.
* All screens slide over one `FrostedBackground` in `RootNavigation` that stays in place: those of
  `MainNavigation` to the side, those of the onboarding up. They don't draw a background of their own.
* Back is handled by `NavDisplay` (system / predictive back, iOS edge swipe). Don't intercept it.

## Returning results

Uses Navigation 3's own `androidx.navigation3.runtime.result` package.

* The sender declares a string key next to its screen (`SCREEN2_TEXT_RESULT_KEY`) and calls
  `LocalResultEventBus.current.sendResult(resultKey = KEY, result = value)`.
* The receiver uses `ResultEffect<T>(resultKey = KEY) { ... }` and forwards the value as an action.
* Always pass an explicit key. The default, `T::class.toString()`, is not multiplatform-safe.

**Limitation:** the bus queues results, it does not keep only the latest. Each key buffers 64
values while nothing is collecting, and **newer values are dropped** once it is full. `Screen2`
publishes on every text change, so after more than 64 edits in one visit `Screen1` gets the 64th
value instead of the final one.
For a sender that publishes often, publish once instead, or call `removeResult(key)` before each
`sendResult`. Results are also not saved across configuration changes or process death.

## Dependency injection

* `dataModule`: repositories and data sources. `platformModule` (expect/actual): the single DataStore
  and database, and the HTTP engine.
* `presentationModule`: `viewModelOf(::XViewModel)`, or
  `viewModel { params -> XViewModel(params.get()) }` for screens with arguments.

## Data layer

```
ViewModel -> OnboardingRepository  -+
ViewModel -> SettingsRepository    -+-> one DataStore

ViewModel -> TranslationRepository -+-> TranslationRemoteDataSource (HTTP)
                                    +-> TranslationDao (Room)
```

`TranslationRepository` asks `SettingsRepository` for the language to translate into.

### Repositories

* One interface (`domain/repository`) and one implementation (`data/repository`) per **kind of data**.
  No general-purpose "DataStore repository".
* Repositories can share the single DataStore instance. Each one owns its keys.
* Reads are `Flow`s, writes are `suspend` functions returning `Result`. Rethrow
  `CancellationException`.
* Safe to call from the main thread. Expose immutable app models, never `Preferences` or network
  types.
* Add a separate data source class only when a repository gets a second source (network plus local).

### Translations

* `translate(text, delayRange)` calls the service, saves the response and returns it. If the call or
  the save fails, the `Result` is a failure and nothing is saved. It translates into the
  `translationLanguage` of `SettingsRepository`. What is saved already keeps its language.
* `delayRange` holds a fast response back, so that a loading animation always shows for a while. A
  response before the start of the range is saved and returned at a random point in the range, counted
  from the call. A later response and a failure are not held back. Screen1 asks for 2 to 5 seconds.
* `translations` is a `Flow` of everything saved, newest first. It reads only the database, so it works
  offline and emits again after every `translate`.
* `translation(id)` is a `Flow` of a single one, which the details show.
* `words` is a `Flow` of the words of all of them, newest first and each only once, whatever its case.
  Of a word that was translated several times, the newest explanation counts. `word(word)` is a single one.
* `delete(id)` deletes one for good. There is no undo, so the details ask first, in a bottom sheet.
* The same text translated twice is saved twice.
* The words of a translation are a JSON column, not a table. `words` is made from the translations in
  memory, and so is the search. Move them to a table when something needs to query them in SQL.
* When the entities change, raise the version in `AppDatabase` and add a migration. Room writes the
  schema of each version to `shared/schemas`, which belongs in git.

### Reading from DataStore

Use `observe` and `write` from `PreferencesAccess.kt`. They take care of this:

* `retryWhen`: on a read error, emit the default and try again. Don't use `catch`, which ends the
  flow so later writes are never seen. Check both `androidx.datastore.core.IOException` and
  `okio.IOException`: they are unrelated classes on iOS.
* `map` to your own type, then `distinctUntilChanged()`, because every write to the shared DataStore
  re-emits.
* A corrupted file is replaced by an empty one (`corruptionHandler` in `createDataStore`), so
  everything stored in it is lost.

### Where logic goes

| Logic | Place |
|---|---|
| Rules for how data is created, stored or changed | Repository |
| Mapping storage or network models, merging sources, caching | Repository |
| Deciding what one screen shows (filtering, selection) | ViewModel |
| Combining repositories, needed by more than one ViewModel | Use case |

If a rule must hold no matter which screen calls, it belongs in the repository.

### When to add a use case

Add one only when **both** are true:

1. The logic combines several repositories, or otherwise belongs to no single one.
2. A second ViewModel needs that same logic.

Until then it stays in the ViewModel. Logic about one kind of data goes in its repository, however
many ViewModels use it. Two ViewModels calling the same repository function is not a reason, and a
use case never just forwards a call.

### What is persisted

The onboarding flag, the app language, the translation language and the last config (DataStore), and the translations (Room). Everything else lives in ViewModel state.

## Adding a screen

1. Create the five files under `presentation/<feature>/<screen>/` and the strings.
2. Register the ViewModel in `di/PresentationModule.kt`.
3. Add a route to `Route.kt` and an `entry` to the matching navigation file.
4. Add a ViewModel test in `shared/src/commonTest`.

## Build and test

* Android debug build: `./gradlew :androidApp:assembleDebug`
* All tests (Android host and iOS simulator): `./gradlew :shared:allTests`
* iOS framework: `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64`
* iOS app: open [iosApp](./iosApp) in Xcode and run it.
* `iosApp/KotlinMultiplatformLinkedPackage` brings PostHog's Swift package into the app. After an update of
  PostHog, Gradle changes it. If the build then stops with `Synthetic project state updated`, build again.
