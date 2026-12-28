# Firebase setup

The app uses Firebase for three things: the optional sync (Authentication and Cloud Firestore), crash reports
(Crashlytics), and usage statistics (Google Analytics for Firebase). Crashlytics and Analytics are release builds only.
Without sign-in, nothing is sent to Firestore.

Two projects keep test data away from real data:

| Build | Project | Package | Configuration |
|---|---|---|---|
| debug | `h2go-dev` | `net.opatry.h2go.debug` | `h2go-app/src/debug/google-services.json` |
| release | `h2go-b5500` | `net.opatry.h2go` | `h2go-app/src/release/google-services.json` |

Both files are committed. They hold identifiers, not secrets: the security rules protect the data.

To work on a fork, create your own project with the steps below and replace the debug file. Do each step in both
projects when you maintain the two.

## 1. Android app and certificates

In [Firebase console](https://console.firebase.google.com/) > Project settings > Your apps, add an Android app with the
package of the table. Then add the SHA-1 of **every** certificate that can sign it. Google sign-in fails for a build
signed with a certificate that is not listed.

| Certificate | Project | Where to read its SHA-1 |
|---|---|---|
| `h2go-app/dev.keystore` | `h2go-dev` | `keytool -list -v -keystore h2go-app/dev.keystore -storepass devdev` |
| Upload key | `h2go-b5500` | `keytool -list -v -keystore <keystore> -alias h2go_android` |
| Play app signing key | `h2go-b5500` | Play Console, app signing page |

The Play app signing key is the one on the phones of users, since Google Play signs the app again. The upload key is only
used by an APK installed from a local or CI build.

A release build made without the upload key is signed with `dev.keystore`: sign-in does not work in it, unless that
certificate is added to `h2go-b5500` too.

## 2. Google sign-in

1. Authentication > Sign-in method: enable **Google**, and set the public name and the support email.
2. This creates a web OAuth client. The app asks for a token for that client (`default_web_client_id`, generated from
   `google-services.json`).
3. Download `google-services.json` again **after** adding the certificates and enabling Google, and put it at the path of
   the first table. Its `oauth_client` list must have an entry of type 1 (Android, one per certificate) and one of type 3
   (web).

## 3. Firestore

1. Firestore Database > Create database: Standard edition, id `(default)`, location `eur3` (Europe), production mode.
   **The location cannot be changed later.**
2. Deploy the security rules: Firestore Database > Rules, paste [`firestore.rules`](firestore.rules), Publish.

No index has to be created. The data lives in `users/{uid}/days/{date}` and `users/{uid}/settings/preferences`.
[FORMAT.md](FORMAT.md) describes it, with the rules to follow when it changes.

The rules file in the repository is the reference. After changing it, deploy it to `h2go-dev`, check the sync with a debug
build, then deploy it to `h2go-b5500`. CI does not deploy it.

## 4. Check

1. Install a debug build on a device with a Google account, and sign in from Settings.
2. In the console, `users/{uid}` appears in Firestore, with the days and the settings.

| Symptom | Likely cause |
|---|---|
| Sign-in fails at once, or says it is not available on this phone | No Google account on the device, certificate missing in step 1, or an old `google-services.json` |
| Signed in, but the app says it can no longer reach the account | Rules not deployed |
| The app says that sync reached its limit | Free daily quota used up, see Usage in the console |
