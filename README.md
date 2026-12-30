# LifeAI Coach

Android app (`com.aistudio.lifeaicoach.vpygxt`) configured with automated debug APK builds and direct downloads via **GitHub Actions** and **GitHub Releases**.

## Direct APK Download

After the first workflow run completes on GitHub, the latest debug APK is available at:

```text
https://github.com/appsteck/day-born-apk/releases/latest/download/LifeAI-Coach-debug.apk
```

## How Automatic Builds Work

The workflow at `.github/workflows/build-debug-apk.yml` runs automatically on:
- Pushes to `main` or `master` (updates the rolling `latest-debug` GitHub Release)
- Version tags matching `v*` (publishes a versioned GitHub Release)
- Manual runs via **Actions → Build Debug APK & Release → Run workflow**

Each run:
1. Sets up JDK 21, Android SDK, and Gradle.
2. Restores `debug.keystore` from the committed `debug.keystore.base64` (or generates a standard debug keystore if absent).
3. Injects `GEMINI_API_KEY` into `.env` if configured as a GitHub Repository Secret (otherwise falls back to `.env.example`, keeping offline simulation mode active).
4. Builds `:app:assembleDebug`, renames the APK to `LifeAI-Coach-debug.apk`, uploads it as a 30-day workflow artifact, and publishes it to **GitHub Releases** with SHA-256 metadata.

## Optional: Enable Live Gemini AI in Released APKs

In your GitHub repository, go to **Settings → Secrets and variables → Actions → New repository secret**:
- **Name:** `GEMINI_API_KEY`
- **Value:** Your Gemini API key

Re-run the workflow after adding the secret to bake it into the next APK build.
