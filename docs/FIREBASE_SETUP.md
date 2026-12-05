# Firebase Spark Free-Tier Setup

1. Create or open your Firebase project on the **Spark (Free)** plan.
2. Add an Android app with package name `in.techkadak.appradar`.
3. Download `google-services.json` and place it at `app/google-services.json` (gitignored — NEVER commit it).
4. Enable **Authentication** (Email/Password, Google Sign-In) and **Cloud Firestore** in test/production mode with user-scoped security rules.
5. `app/build.gradle.kts` detects `app/google-services.json` automatically; without it, the app still builds and runs cleanly in offline Guest Mode.
