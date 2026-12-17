# ArtistryBook — Setup & Run Guide

**ArtistryBook** — *Your Beauty Business, Beautifully Managed.*
A native Android app (Kotlin + Jetpack Compose + Firebase) for Mehendi & Nail artists to manage
their whole business: bookings, customers, services, payments, refunds, invoices, earnings,
calendar and reminders.

> **Package / applicationId:** `com.shena.mybookings` (kept to match the existing Android Studio
> project). The app is branded **ArtistryBook** throughout. When you register the app in Firebase,
> use this exact package name.

---

## 1. Prerequisites

- **Android Studio** (recent) with the bundled JDK (JBR). Builds use that JDK.
- **Android SDK Platform 37.2** installed (already installed in this environment; if you move the
  project, install it via SDK Manager → *Android SDK Platform 37.2*).
- A **Firebase project** (free Spark plan works for everything except push reminders; push needs the
  **Blaze** plan for Cloud Functions + FCM).

### Toolchain (verified working)
AGP 9.5.3 · Gradle 9.6 · **Kotlin 2.4.21** · Hilt 2.61 + KSP 2.3.16 · Firebase BOM 35.3.0 ·
Compose BOM 2026.02.01 · compileSdk 37.2 · minSdk 29.

> ⚠️ **Do not bump Kotlin past 2.4.x** without checking: Coil 3.7.0 needs the compiler to read 2.5.0
> metadata, while Hilt 2.61's processor only accepts up to 2.4.0 metadata. Kotlin 2.4.21 is the exact
> version that satisfies both.

---

## 2. Connect your Firebase project (required)

The repo ships with a **placeholder** `app/google-services.json` so the project builds out of the box.
The app **will not talk to Firebase** until you replace it with your own.

1. Go to the [Firebase console](https://console.firebase.google.com/) → **Add project**.
2. **Add an Android app** with package name **`com.shena.mybookings`**.
3. Download the generated **`google-services.json`** and drop it into the **`app/`** folder,
   replacing the placeholder.
4. In the console, enable:
   - **Authentication → Sign-in method → Email/Password**.
   - **Cloud Firestore** (production mode).
   - **Storage** (for profile photos & business logos).
   - **Cloud Messaging** (push reminders — optional).

---

## 3. Deploy security rules, indexes & functions

From the `firebase/` folder (install the Firebase CLI first: `npm i -g firebase-tools`, then
`firebase login` and `firebase use <your-project-id>`):

```bash
cd firebase
firebase deploy --only firestore:rules
firebase deploy --only firestore:indexes
```

- `firestore.rules` — enforces per-artist data isolation, makes transactions/invoices append-only,
  and validates payment amounts.
- `firestore.indexes.json` — the one composite index (invoices by booking) plus the booking
  collection-group index used by the reminder function.

### Optional: push reminders (Blaze plan)

```bash
cd firebase/functions
npm install
firebase deploy --only functions
```

`functions/index.js` runs every 30 minutes, finds upcoming bookings, and sends an FCM push for the
"one day before" / "two hours before" windows (respecting each artist's preferences, skipping
cancelled bookings, and de-duplicating). **Local reminders via WorkManager work without this** — the
Cloud Function only adds server-driven push when the app is closed.

---

## 4. Build & run

Open the project in Android Studio and press **Run**, or from the command line:

```bash
./gradlew :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

> If you build from the terminal, point Gradle at Android Studio's JDK, e.g.
> `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`.

---

## 5. What's implemented

| Area | Status |
|------|--------|
| Welcome / Register / Login / Logout / Forgot password | ✅ |
| Skippable business onboarding + "complete profile later" reminder | ✅ |
| Dynamic business branding (name/logo in drawer, dashboard, invoices) | ✅ |
| Navigation drawer + bottom bar, Material 3 pastel-rose theme, light/dark | ✅ |
| Dashboard (live stats, quick actions, upcoming/recent, transactions) | ✅ |
| Manage Services (categories, subcategories, activate/deactivate, delete-safe) | ✅ |
| Customers (search, dedupe by phone, booking history, paid/pending) | ✅ |
| Bookings & leads (create/edit, service **snapshots**, filters, search) | ✅ |
| Payments (advance + additional, append-only transactions, auto balance) | ✅ |
| Cancellation & refunds (separate refund transactions, history preserved) | ✅ |
| Invoices (premium PDF + PNG, share, WhatsApp, download, print) | ✅ |
| Earnings (period filters, charts, bank-statement list) | ✅ |
| Calendar (month grid, status dots, tap-a-day) | ✅ |
| In-app notifications + local WorkManager reminders + FCM | ✅ |
| My Profile + Business Settings (photo/logo upload, password, prefs) | ✅ |
| Firestore security rules + indexes + Cloud Function | ✅ |

### Historical data protection
Every booking stores a **service snapshot** (category/subcategory names, description, agreed price) and
every invoice stores **business + financial snapshots**. Editing or deleting a service, or changing the
business profile, never alters past bookings, invoices, payments or earnings.

---

## 6. Testing notes

- Replace `app/google-services.json` before testing anything that touches Firebase (sign-in, data).
- Push reminders only fire after deploying the Cloud Function on the Blaze plan; local reminders work
  immediately.
- Grant the notifications permission when prompted (Android 13+) to see reminders.
