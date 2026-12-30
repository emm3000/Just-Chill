# Drive try (#1209)

A throwaway app that answers whether JustChill's copies can live in the hidden app folder of the person's own Google Drive. Invented data only. It is not a module of JustChill and never reaches `trunk`.

- `./gradlew :app:testDebugUnitTest` runs the tests: the record of a cut upload and the identical check.
- `./gradlew :app:assembleRelease -PsigningFile=<path>/signing.properties` builds the real app. The key stays out of git: Google knows the app by its id and the SHA-1 of that key.
- `python3 fake_drive.py` and `./gradlew :app:assembleDebug` give a second app, `com.emm.drivetry.falso`, that talks to a pretend Drive from an emulator with no Google account. The script lists its modes.

When the app is left, `Uploader` runs from `ProcessLifecycleOwner`, with no service and no WorkManager. `Journal` keeps one file per try, so a try that never wrote its end reads as cut on the next start.
