# Release & Google Play Pipeline Guide

Oche uses **Dual Push** (private Forgejo `git.bbqq.pl` + public GitHub `darek1945/OcheOpenDartCounter`) with **GitHub Actions** for automated testing, signed `.aab`/`.apk` builds, GitHub Releases, and Google Play uploads.

---

## 1. Enable Dual Push (Forgejo + GitHub)

Create a public repo `OcheOpenDartCounter` on GitHub (`https://github.com/new`, empty without README), then run once:

```bash
cd /home/darek/Projects/oche-dart-counter
git remote set-url --add --push origin ssh://git@git.bbqq.pl:2222/darek/OcheOpenDartCounter.git
git remote set-url --add --push origin git@github.com:darek1945/OcheOpenDartCounter.git
git push -u origin main
```

From now on, every `git push origin main` pushes simultaneously to both Forgejo and GitHub.

---

## 2. Generate Your Upload Keystore (One-Time)

Run the helper script once on your workstation:

```bash
chmod +x scripts/setup_signing.sh
./scripts/setup_signing.sh
```

This creates `~/.keys/oche-upload.jks` (PKCS12, RSA 2048) and a gitignored `keystore.properties` file, then prints the base64 string for GitHub Secrets. **Back up `~/.keys/oche-upload.jks` and its password in your password manager.**

---

## 3. Configure GitHub Repository Secrets

In GitHub → **Settings → Secrets and variables → Actions → New repository secret**, add:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | Base64 output printed by `scripts/setup_signing.sh` |
| `KEYSTORE_PASSWORD` | Your keystore password |
| `KEY_ALIAS` | `oche-upload` |
| `KEY_PASSWORD` | Your key password (same as keystore password) |
| `PLAY_SERVICE_ACCOUNT_JSON` | Full JSON of your Google Cloud Service Account (Step 5) |

> **Note:** Until `PLAY_SERVICE_ACCOUNT_JSON` is added, the workflow still runs tests and builds signed `.aab` + `.apk` artifacts cleanly without failing!

---

## 4. First-Time Google Play Console Setup (One-Time Manual)

Google Play requires the **first** `.aab` to be uploaded manually through the web console:

1. Create a Google Play Developer account (one-time \$25 fee).
2. Create a new app: **Oche — Dart Counter** (`com.ochedarts.app`), Free, App, No ads.
3. Build your first signed bundle locally:
   ```bash
   ./gradlew bundleRelease
   # Output: app/build/outputs/bundle/release/app-release.aab
   ```
4. Complete the Store Listing & App Content forms:
   - **Privacy Policy URL:** host `privacy.html` on your `static-web` container (e.g. `https://bbqq.pl/oche/privacy.html`) stating zero data collection / 100% offline.
   - **Data Safety:** *"Does your app collect or share any of the required user data types?"* → **No**.
   - **Ads:** *"No, my app does not contain ads"*.
   - **Store graphics:** App icon `512×512 PNG`, Feature graphic `1024×500 PNG`, at least 2 phone screenshots.
5. Upload `app-release.aab` manually to **Internal testing** (and for new personal accounts, complete the required **12 testers for 14 days** in Closed testing before Production).

---

## 5. Connect Automated Google Play Uploads

1. In **Google Cloud Console**, enable **Google Play Android Developer API**.
2. Create a **Service Account** (e.g. `oche-play-publisher`) and download its JSON key.
3. In **Google Play Console → Users and permissions → Invite new users**, invite the service account email with **Release to testing tracks** and **Release apps to production** permissions for **Oche**.
4. Paste the entire JSON file into the GitHub Secret `PLAY_SERVICE_ACCOUNT_JSON`.

---

## 6. Everyday Automated Release Flow

- **Push to `main`:**
  ```bash
  git push origin main
  ```
  → Runs unit tests → builds signed `.aab` + `.apk` → auto-uploads `.aab` to Google Play **Internal Testing**.

- **Tag a version release (e.g. `v1.0.0`):**
  ```bash
  git tag v1.0.0
  git push origin v1.0.0
  ```
  → Runs unit tests → builds signed `.aab` + `.apk` → uploads `.aab` to Google Play **Closed Testing (`alpha`)** → publishes a **GitHub Release** with both `.apk` and `.aab` attached!

- **Manual promotion to Production:**
  Go to GitHub → **Actions → Release & Google Play Deploy → Run workflow**, pick `track: production`, and click Run!
