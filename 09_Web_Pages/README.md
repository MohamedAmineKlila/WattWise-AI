# WattWise AI — Project PI «3LBC-BIS»

**WattWise AI** is an Android application that estimates and tracks household
electricity consumption for Tunisian homes (rooms → appliances → kWh → STEG
bill estimate), with an OCR scanner that reads appliance labels from a photo,
and a smart notification & reminder system.

Built as a university project (BIS course), by **Mohamed Amine Klila**
(Product Owner), **Bara Whibi** (Scrum Master) and **Eya Rbaii**,
**Nour Mediouni**, **Yasmine Mejri** (Developers).

---

## Repository structure

```
WattWise_AI_Project/
├── 01_Requirements/           Step 1 — Requirements specification (PDF + source HTML)
├── 02_UML_and_Design/         Step 2 — Use case, class, sequence + notification UML (PNG) + detailed design (PDF)
├── 03_SCRUM_and_Planning/     Step 3 — SCRUM planning (PDF), sprint tracker (Excel), scrum cycle + sprint diagrams
├── 04_Android_App/            The Android application (Android Studio project, pure Java)
├── 05_Final_Report/           Final report (PDF + source HTML)
├── 06_Presentation/           Presentation (PPTX, 16 slides)
├── AI_SETUP.md                How to enable the (optional) cloud AI assistant
└── README.md                  This file
```

## Features (current state)

| Area | Status |
|---|---|
| Dashboard (totals, bill, counts, bar chart) | ✅ working, local data |
| My Home (room cards: add / rename / delete, cascade) | ✅ working |
| Room Details (appliances CRUD + room total) | ✅ working |
| AI Scanner (camera/gallery OCR → review → save, manual fallback) | ✅ working |
| STEG Estimator (configurable tariff → TND bill, "not configured" warning) | ✅ working (rates default to 0 — see note) |
| Bill Analysis (compare billed kWh with estimate + history) | ✅ working |
| AI Energy Assistant (local rule-based; cloud mode if API key configured) | ✅ working |
| Personalised Recommendations | ✅ working |
| Circuits & Risk Check (estimated current vs breaker) | ✅ working (software estimate only) |
| Smart Notifications (usage sessions, overload warnings, maintenance, tips, bill reminders, centre + settings) | ✅ working |
| Data Export (TXT) | ✅ working |
| Authentication (local demo mode, admin vs user roles) | ✅ working — offline Demo mode only |
| Unit tests (energy, bill, OCR parsing, export, circuits) | ✅ 31 tests, all passing |

**Calculation:** `Monthly kWh = Power(W) × hours/day × days/month ÷ 1000`
(cycling appliances can use a label-based kWh/day mode instead).

**Tariff note:** official STEG rates are **not invented** — every rate defaults
to `0.0` and the UI shows “not configured” until verified rates are entered.

## Building the app

**Toolchain (all verified):**

| Component | Version |
|---|---|
| Android Studio | 2026.1.4 |
| Gradle wrapper | 9.6.0 |
| Android Gradle Plugin (AGP) | 9.4.1 |
| Java | 17 |
| compileSdk / targetSdk / minSdk | 37 / 37 / 26 |
| AndroidX AppCompat / Core / ConstraintLayout / RecyclerView | 1.7.0 / 1.19.1 / 2.2.1 / 1.4.0 |
| Material Components | 1.12.0 |
| ML Kit text recognition | 16.0.1 |
| WorkManager | 2.10.0 |
| JUnit | 4.13.2 |

```powershell
# in 04_Android_App/
.\gradlew.bat assembleDebug          # build the APK  -> app/build/outputs/apk/debug/
.\gradlew.bat testDebugUnitTest      # run the unit tests
```

Open the project in Android Studio: **File → Open → `04_Android_App`** → Sync → Run.

### Authentication (demo mode)

Out of the box the app runs in a clearly-labelled **Demo mode**: accounts are
stored on the device only (salted SHA-256 hashes — never plain-text passwords),
and no email is ever sent. Every auth screen shows a small “Demo mode” note.

### Cloud AI (optional)

The assistant runs in local mode by default. To enable a cloud LLM, see
[`AI_SETUP.md`](AI_SETUP.md) (add `AI_API_KEY=...` to `local.properties` and
rebuild). No key is ever hardcoded.

### Demo credentials (demo mode)

| Role | Email | Password |
|---|---|---|
| Simple user | `demo@wattwise.ai` | `demo1234` |
| **Admin** (sees the Admin tab) | `admin@wattwise.ai` | `admin1234` |

Both accounts live on the device only. Every newly registered account gets
the **simple user** role; the demo admin is created once on first launch.

---

## Team

| Name | Role |
|---|---|
| Mohamed Amine Klila | Product Owner |
| Bara Whibi | Scrum Master |
| Eya Rbaii | Developer |
| Nour Mediouni | Developer |
| Yasmine Mejri | Developer |

Supervisors: **Sourour Belhadj Rhouma**, **Mohamed Amine Laribi**, **Abir ZAWALI**