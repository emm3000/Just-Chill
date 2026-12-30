# Data safety: what to mark in Play Console

The answers for the build `prod` ships today: no sign-in, no cloud copy, Crashlytics on, Android's own
encrypted copy on (ADR 033). Sources read on 2026-12-30.

The questions come from Google's [Data safety help page][play] and the sample CSV it links. That CSV is
older than the form in places, so a label can differ. **Check in the form** marks what Google's pages do
not settle. **Our reading** marks an answer that no page gives word for word.

## Before you open the form

The form covers "the sum of your app's data collection and sharing across all its versions currently
distributed on Google Play" ([Google][play]). These answers hold only if no older release is active in
closed testing, open testing or production:

| Active version | What it would add |
|---|---|
| 2.1.0 or earlier | Google Analytics: advertising ID, approximate location, app interactions |
| 2.2.0 to 2.6.0, where a person could create an account | Email address, User IDs, and Name for a Google sign-in |
| 2.2.0 to 2.4.0, which synced with an account | The ledger too: Purchase history, Other financial info, Other user-generated content |

## 1. Data collection and security

| Question | Mark | Why |
|---|---|---|
| Does your app collect or share any of the required user data types? | **Yes** | Crashlytics sends data off the phone, and Google counts what SDKs send, "irrespective of whether data is transmitted to you or a third-party server" |
| Is all of the user data collected by your app encrypted in transit? | **Yes** | "Firebase services encrypt data in transit using HTTPS" ([Firebase][privacy]) |
| Do you provide a way for users to request that their data is deleted? | **No** | An email cannot be matched to an installation, and Google's other way, deletion that starts "within 90 days of collection", is not met: Firebase deletes an installation ID after "270 days of inactivity" ([Firebase][installations]). "Yes" would need a button in the app that deletes the installation ID |

### Accounts and deletion

Google says that every developer must answer [data deletion questions][deletion], but does not list their
wording. **Check in the form.** What to answer from:

| If it asks | Answer | Why |
|---|---|---|
| Whether people can create an account in the app | **No** | `prod` has no way to sign in or sign up ([below](#what-prod-can-reach)) |
| For a link to delete an account | `https://emm3000.github.io/Just-Chill/play/#c%C3%B3mo-eliminar-tu-cuenta-de-justchill` | Section "Cómo eliminar tu cuenta de JustChill", for accounts made with an older version. This is only about accounts, so it does not change the "No" above |

## 2. Data types

Mark these three and nothing else:

| Category | Type | Mark | Why |
|---|---|---|---|
| App info and performance | Crash logs | **Yes** | Stack traces of crashes and of some errors the app handles |
| App info and performance | Diagnostics | **Yes** | Phone model, Android version, memory, connection type, the time the app is opened, and our own log lines. Our reading: Firebase does not name Play's types |
| Device or other IDs | Device or other IDs | **Yes** | Google's own example is "Firebase installation ID". The Crashlytics installation UUID goes here too |

Leave these empty:

| Category | Why it is not marked |
|---|---|
| Location | The app asks for none, and neither Firebase section says it infers one |
| Personal info | No sign-in, and the app never sets a Crashlytics user id. An old open session: see [Open questions](#open-questions) |
| Financial info | The ledger and the debts stay on the phone: data "only processed locally on the user's device" is not collected. Android's copy: [section 4](#4-what-leaves-the-phone-and-is-not-declared) |
| Health and fitness, Messages, Photos and videos, Audio files, Calendar, Web browsing | The app has none of it |
| Files and docs | A copy the person brings is read on the phone |
| Contacts | The names in Deudas are typed, stay on the phone, and the address book is never read |
| App activity | Notes and searches stay on the phone and Firebase Analytics is not in the build. The time of each opening is counted as Diagnostics. Our reading: see [Open questions](#open-questions) |
| App info and performance, Other app performance data | Everything Crashlytics sends fits in the two types above |

## 3. Data usage and handling

The form asks this once per type. The answers are the same for **Crash logs**, **Diagnostics** and
**Device or other IDs**:

| Question | Mark | Why |
|---|---|---|
| Is this data collected, shared, or both? | **Collected** only | A transfer to a "service provider" is not sharing, and with Firebase Google "generally operates as a service provider" ([Firebase][privacy], on the CCPA) |
| Is this data processed ephemerally? | **No** | It is stored. Crashlytics keeps its reports for 90 days |
| Is this data required for your app, or can users choose whether it's collected? | **Data collection is required** | `prod` has no switch to turn Crashlytics off |
| Why is this user data collected? | **Analytics** only | Google's definition includes "to diagnose and fix bugs or crashes" |
| Why is this user data shared? | Leave empty | Nothing is shared |

### What Crashlytics sends

From [Firebase's page on Play data disclosure][firebase], checked against `prodReleaseRuntimeClasspath`:

| SDK in the build | What Firebase says it collects | Type |
|---|---|---|
| `firebase-crashlytics` 20.1.1 | Stack traces, application state, device metadata | Crash logs, Diagnostics |
| | "Crashlytics installation UUID" | Device or other IDs |
| | "custom keys, logs, and free-text user IDs that a developer attaches". The app sends logs and handled errors, and sets no key and no user id. An error goes without its message (`core/crash/`) | Crash logs, Diagnostics |
| `firebase-installations` 19.1.2 | "Firebase installation ID (FID)" | Device or other IDs |
| | Firebase user agent, "never linked to a user or device identifier" | Diagnostics |
| `firebase-sessions` 3.0.8 | Package name, OS, connection type, phone maker and model, "the time an app was foregrounded". It is sent with no crash too | Diagnostics |

Only `src/dev/AndroidManifest.xml` turns the collection off, so in `prod` it runs by default. Firebase
Analytics and Remote Config are not in the build, so their rows do not apply.

## 4. What leaves the phone and is not declared

The form has no question for these. This is why they add no mark.

| What | Declared | Quoted from Google | Our reading |
|---|---|---|---|
| Android's copy in the person's Google account | **No** | Not collected: data "unreadable by you or anyone other than the sender and recipient as a result of end-to-end encryption" ([Play][play]). Android's copy "is end-to-end encrypted on devices running Android 9 or higher using the device's PIN, pattern, or password" ([Android][autobackup]) | The Data safety page never names this copy. We join the two: the app runs on Android 9 or later, and the rules send nothing to the cloud unencrypted |
| Android's transfer to a new phone | **No** | "D2D transfers aren't sent to the server" ([Android][autobackup]) | It goes between the person's two phones and never reaches us |
| Saving the copy in a file | **No** | No declaration when the person uploads to their own storage and "your app never collects or accesses the data" ([Play][play]) | The person picks the place in Android's own file screen, and that place may be a drive |
| Sharing the CSV, the month's summary or a debt message | **No** | Not sharing: "a specific user-initiated action, where the user reasonably expects the data to be shared" ([Play][play]) | The person taps, and picks the app that receives it |
| Writing to us by email | **No** | None | The app has no support email button: the address is on the policy page, which opens in the browser. The person writes from their own mail app |

If you prefer the cautious answer for Android's copy, mark Purchase history, Other financial info and
Other user-generated content as collected, optional, for App functionality. The store page would then say
that the app collects them.

## 5. Security practices and preview

**Check in the form** where these appear.

| Question | Mark | Why |
|---|---|---|
| Committed to follow the Play Families Policy | **No** | The audience is 18+ (`listing.md`) |
| Independent security review | **No** | None was done |
| Offers payments through UPI | **No** | The app makes no payments |

The preview should show no data shared, and collected data only under "App info and performance" and
"Device or other IDs". The advertising ID is another declaration, and its answer stays
[**No**](advertising-id.md).

## What `prod` can reach

| Fact | Proof |
|---|---|
| The cloud copy is off | `SNAPSHOT_BACKUP_ENABLED` is `false` for `prod` in `androidApp/build.gradle.kts`, and `startSnapshotBackup` starts nothing without it |
| No one can sign in or sign up | `AuthRoute` opens only from "Copia en la nube" and from the account's copies. Their rows, in `DataSection.kt` and `BringCopyScreen.kt`, are drawn only when the cloud copy is available |
| An old session can still be open | "Tu cuenta" shows only to who is signed in (`hasIdentitySection`), to sign out or delete the account |

## Open questions

| Question | Marked here | The other answer |
|---|---|---|
| A person who updated with an old session open: the app renews it with Supabase, and signing out or deleting the account sends its token too. The token belongs to an account, and "collect" means "transmitting data from your app off a user's device" | Nothing: no page of Google's names a session from an older version, and a new person never has one. It is the less cautious answer | Email address and User IDs: collected, optional, for Account management |
| Is the time of each opening "App interactions"? Google's examples are page visits and taps. Firebase calls it "usage data", used for "crash and performance metrics" | Diagnostics | Also App interactions: collected, required, for Analytics |

## The day the cloud copy reaches `prod`

Change the form in the same release as the flag, with the privacy policy and the listing
([`release.md`](../release.md)).

| Answer | Becomes |
|---|---|
| Email address, User IDs | Collected, optional, for Account management and App functionality |
| Name | The same, if signing in with Google is offered |
| Purchase history, Other financial info, Other user-generated content | Collected, optional, for App functionality: the copy holds movements, debts and notes, and we could read it |
| Collected or shared | Still Collected only, while Supabase only stores it for us |
| Encrypted in transit | Still Yes. Check that the `prod` address of Supabase is `https` |
| Deletion | Still No for the installation ID, even if deleting the account deletes its copies |
| Account creation | Yes, with the ways to sign in that the build offers, and the deletion link |

If the copy goes to the person's own Google Drive instead, read Google's answer on Drive and Dropbox again:
it may not need these rows.

[play]: https://support.google.com/googleplay/android-developer/answer/10787469
[deletion]: https://support.google.com/googleplay/android-developer/answer/13327111
[firebase]: https://firebase.google.com/docs/android/play-data-disclosure
[privacy]: https://firebase.google.com/support/privacy
[installations]: https://firebase.google.com/docs/projects/manage-installations
[autobackup]: https://developer.android.com/identity/data/autobackup
