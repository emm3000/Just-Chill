# :feature:onboarding — CLAUDE.md

Bienvenida: the page a fresh install opens on, and nothing opens it again. One Compose screen, `WelcomeScreen`, in `com.emm.justchill.feature.onboarding`, with no ViewModel, so there is no Koin module here and no wiring file in `:androidApp`: add both the day a ViewModel arrives.

`justchill.android.feature`.

## Navigation

- `onboardingEntries` takes `home`, the flag of the first launch and its write, the pad of the first Spend and the page that brings a copy from `:androidApp`: a feature module never names another feature's route, and `AppPreferences` is `:androidApp`'s.
- Leaving is `nav.replaceAll(home)`, never `pop()`: the page is the root of the home tab, and `pop()` there changes nothing. The first Spend opens the pad over that new root.
- The page leaves by reading `isFirstLaunchSeen` while it is RESUMED. A copy lands from the page over it, which goes to Inicio by itself; this covers a process that died before that.
- `MarkInTheRoomLeftPolicy` scales the mark into the room the words leave, and drops it when not even its smallest size fits.

## Testing

`./gradlew :feature:onboarding:testDebugUnitTest`. All compose on `feature/loan/CLAUDE.md`'s "## Composition tests". `WelcomeScreenTest` pins what the page does, `WelcomeScreenFitTest` that no word is cut or broken at 360dp and font scale 1.3 in both themes, and `OnboardingEntriesTest` the real entry over a real `NavBackStack`. The route's round trip is `:androidApp`'s `RouteSerializationTest`.
