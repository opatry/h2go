---
name: phone-artifact-drop
description: Hand a built APK (or any local file) to the person when they are away from the laptop — triggers on "I'm working from my phone", "send me the build so I can test", "give me a link I can open on the device", "can you serve the apk", "I'm not on the same network". Builds a pristine artifact at an exact commit, identifies it (package, version, signer, sha256), serves it over Tailscale through a short-lived local HTTP server with a landing page and install notes, proves the delivered binary contains the change on a device, and tears the route down.
metadata:
  author: opatry
  keywords:
  - tailscale
  - apk
  - sideload
  - phone
  - artifact-drop
  - http-server
  - worktree
---

# Phone artifact drop

The person is on a phone, not at the machine holding the build. Deliverable: **one URL** they can
open on the phone, serving an APK they can install in one tap, plus the screenshots of what it looks
like. Two failure modes are worse than slow: handing over an artifact that isn't the commit you think
it is, and handing over a link that silently cannot be reached.

Everything lives in one throw-away directory, never in the repository:

- `$DROP/src`: the checkout that is built. It holds ignored local files: **never serve it**.
- `$DROP/www`: the only directory that is served.

```bash
DROP=$(mktemp -d) && mkdir "$DROP/www" && echo "$DROP"
```

Shell variables may not survive from one command to the next: note the value of `DROP`, `PORT` and
`HTTPS_PORT`, and set them again.

## 1. Pin the artifact to a commit, not to a build directory

Never serve `app/build/outputs/**.apk` from a working tree another agent may be editing. Build from an
exact commit in a throw-away worktree:

```bash
git -C <repo> worktree add --detach "$DROP/src" <short-sha>
cp <repo>/local.properties "$DROP/src/"              # gitignored: it carries the SDK path
cd "$DROP/src" && ./gradlew :app:assemble<Flavor><BuildType> -q
```

Verify what you built before believing it:

```bash
git -C "$DROP/src" rev-parse --short HEAD            # the commit
git -C "$DROP/src" status --porcelain | wc -l        # must be 0: a clean checkout
```

Name the file **with that sha**: `lectures-olivier-debug-3203073.apk`. The wrong build must be
un-grabbable, not just unlikely. Delete superseded files from `$DROP/www` rather than
leaving two.

## 2. Identify the APK before you offer it

```bash
BT=$(ls -d $ANDROID_HOME/build-tools/* | tail -1)
"$BT/aapt2" dump badging <apk> | grep -E "^package|application-label|launchable-activity"
"$BT/apksigner" verify --print-certs <apk> | grep "SHA-256 digest"
shasum -a 256 <apk>
```

Cross-check the signer against the project's documented debug fingerprint: if it matches, the install
updates the existing debug build in place; if it doesn't, say "uninstall the old entry first" **on the
page**, not in chat they may not re-read. State on the page: package id, launcher label, size, HEAD sha,
what changed since the build they already have.

## 3. Serve it over the tailnet, not the LAN

A `python3 -m http.server` on the LAN IP fails twice over when the phone is elsewhere: different
network, and the macOS application firewall (check `socketfilterfw --getglobalstate`) blocks inbound to
an unsigned interpreter. Don't fight it — let **tailscaled** be the listener, in front of a
server that only this machine reaches.

Other drops may be open, from other sessions or projects: take free ports and leave theirs alone.

```bash
tailscale status                                      # is THEIR phone online?
tailscale serve status                                # HTTPS ports already taken
lsof -nP -iTCP -sTCP:LISTEN | grep ':81[0-9][0-9]'    # local ports already taken

PORT=<free local port>; HTTPS_PORT=<free HTTPS port, such as 8446>
cp <apk> <screens>.png "$DROP/www/"
nohup python3 -m http.server "$PORT" --bind 127.0.0.1 --directory "$DROP/www" >"$DROP/server.log" 2>&1 &
echo $! > "$DROP/server.pid"
tailscale serve --bg --https="$HTTPS_PORT" "http://127.0.0.1:$PORT"
tailscale serve status                                # the URL: https://<machine>.<tailnet>.ts.net:<HTTPS_PORT>
curl -s -m 25 "https://<machine>.<tailnet>.ts.net:$HTTPS_PORT/<apk file>" | shasum -a 256   # same as section 2
```

- **Discover** the host/tailnet names every time; never hardcode them from a previous session.
- If `tailscale status` shows their device `offline`, say so — the URL cannot resolve for them until
  they flip Tailscale on, and an unexplained timeout looks like your bug.
- Reachability from the Mac itself is *not* proof from the phone, but a download that works there
  does rule out the server and the proxy config.
- `http.server` ignores `Range`: downloads complete in one shot; don't promise resumable downloads.
- Nothing is exposed to the LAN or the public internet: the tailnet ACL decides who can connect.

## 4. The landing page does the talking

Build the landing page from the project template, not from scratch: copy
`design/drop-template.html` to `$DROP/www/index.html` and replace every `{{PLACEHOLDER}}`:

- `{{PACKAGE}}`, `{{APP_LABEL}}`, `{{SHA}}`, `{{SHA256}}`, `{{SIZE}}`, `{{APK_FILE}}` and `{{APK_LABEL}}`
  come from section 2 and the APK file name from section 1.
- `{{CLEAN_NOTE}}` is ` · clean checkout` when `git status` was empty, otherwise a warning.
- `{{SIGNER_NOTE}}` says whether the signer matches the debug fingerprint, and if not, tells them to
  uninstall the old entry first.
- `{{CHANGES_LI}}` and `{{CHECKLIST_LI}}` are `<li>` items: what changed since their build, and what to check.
- `{{SCREENSHOTS_FIGURES}}` are `<figure>` items for the screenshots copied into `$DROP/www`.
- `{{CLOSE_TIME}}` is when the route will be torn down (section 6).

The template already has the install steps: allow "install unknown apps" for the browser once, and on
a signature error remove the existing debug entry. Keep the APK link **first**, and keep
`<meta name=viewport>`: a phone renders an unstyled page at ~980px and the link becomes a hunt. The
template uses the brand colours and type from `design/brand.html`, with the app's 56 dp button and
16 dp radius; fonts load from Google Fonts, so the phone needs internet for them.

## 5. Prove the artifact contains the change — behaviorally

Static inspection lies when the build instruments classes (e.g. Compose hot-reload plugins): the smali
for a rewritten class carries a dispatcher stub, so a `dex code --class … | grep TheNewApi` comes back
**empty on a build that has the feature** and full on one that doesn't. Never conclude from that grep.
The ground truth is installing the exact bytes you are serving and exercising the feature:

```bash
adb -s <serial> install -r "$DROP/www/lectures-olivier-debug-<sha>.apk"
adb -s <serial> shell am force-stop <package>
adb -s <serial> shell am start -n <package>/<activity>
adb -s <serial> shell input swipe x y x y 800              # long-press = same start/end point
adb -s <serial> exec-out screencap -p > "$DROP/www/proof.png"
```

To aim a tap, find the target's pixels instead of eyeballing a screenshot: dump
`magick shot.png -depth 8 txt:-` and filter for the accent-colored ink (a link is its own color
fingerprint), then tap the center of that band. `uiautomator dump` bounds identify a whole Compose text
node, not a span inside it — that is how a tap "proving a link is broken" turns out to have missed it.

No device? Prove what apksim can show (see "Checking the UI" in `CLAUDE.md`) and say so; ask before using a
device. Never create an emulator without asking. If adb will not start
(`could not install *smartsocket* listener: Address already in use`), an IDE owns the server: use the device
that IDE already has, or wait.

## 6. Teardown, and say so

Close only what this drop opened: no `tailscale serve reset`, no `pkill`.

```bash
tailscale serve --https="$HTTPS_PORT" off
kill "$(cat "$DROP/server.pid")"
git -C <repo> worktree remove "$DROP/src"
```

Tell the person when the route is down, and offer to re-open it. Don't leave a listener running past
the session that needed it.
