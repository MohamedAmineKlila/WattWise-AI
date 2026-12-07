# WattWise AI

**Integrated Project PI « 3LBC-BIS » — Design and Development of a Mobile Application**
Academic year 2026–2027 · Validation week: 07 December 2026

WattWise AI is an offline Android application written in pure Java that helps a
Tunisian household understand its electricity consumption: rooms and
appliances, monthly kWh estimates, a STEG bill estimator with progressive
tranches, energy-saving tips, an assistant, circuits with overload warnings,
and a notification subsystem. OCR of appliance labels runs on-device with
ML Kit.

## Team
| Member | Role |
|---|---|
| Mohamed Amine Klila | Product Owner |
| Bara Whibi | Scrum Master |
| Yasmine Mejri | Developer |
| Nour Mediouni | Developer |
| Eya Rbaii | Developer |

**Supervisors:** Sourour Belhadj Rhouma — Mohamed Amine Laribi — Abir ZAWALI

## Repository layout
| Folder | Contents |
|---|---|
| `01_Report` | Final integrated project report (Word, the submitted version, and its PDF export) |
| `02_Requirements` | Requirements specification |
| `03_Design` | Detailed design (UML diagrams, textual use cases) |
| `04_Scrum` | Scrum planning and sprint progress tracker |
| `05_Presentation` | Defense presentation |
| `06_Application/WattWise_AI_Android` | Android application source (Java, Gradle) |
| `07_Screenshots` | Screenshots of the running application |
| `08_Trello` | Trello Scrum board evidence |
| `09_Web_Pages` | Web (HTML) versions of the report, requirements, design and Scrum documents with all linked images (Step 3 deliverable) |

## Build the application
```bash
cd 06_Application/WattWise_AI_Android
./gradlew assembleDebug        # APK in app/build/outputs/apk/debug/
./gradlew testDebugUnitTest     # 31 unit tests
```
Requirements: JDK 17, Android SDK (compileSdk 37), Gradle wrapper included.
The installable debug APK is part of the submission package, not stored in
this repository.

## Notes
- Minimum Android version: 8.0 (API 26).
- Demo accounts: `demo@wattwise.ai` / `demo1234` · `admin@wattwise.ai` / `admin1234`.
- The STEG tariff is configured by the user; no official price is hard-coded and
  every result is labelled as an estimate.
- The cloud AI assistant is optional; without an API key it runs in local mode.

## Trello board
https://trello.com/b/Hw6kDPsG/mon-tableau-trello

## GitHub repository
https://github.com/MohamedAmineKlila/WattWise-AI
