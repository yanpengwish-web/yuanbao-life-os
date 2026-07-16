# Yuanbao Life OS

> Your time. Your care. Your money. One calm, private life system.

![Yuanbao Life OS hero](docs/assets/yuanbao-life-os-hero.png)

**Yuanbao Life OS** is a privacy-first suite of three complete native Android apps: **Yuanbao Schedule**, **Yuanbao Life**, and **Yuanbao Finance**. Together they turn the three most fragmented parts of everyday life—time, care, and money—into a coherent local-first system that is delightful to use, transparent by design, and useful even without an account or cloud connection.

Built for the **OpenAI Build Week — Apps for Your Life** track with **Codex and GPT-5.6**.

Chinese documentation: [README.zh-CN.md](README.zh-CN.md)

## Demo, submission, and APKs

- **2:19 public demo:** [Watch Yuanbao Life OS on YouTube](https://youtu.be/5_hYoubMkB8)
- **OpenAI Build Week entry:** [View the submitted Devpost project](https://devpost.com/software/yuanbao-life-os)
- **Ready-to-install builds:** [Download all three Android APKs](https://github.com/yanpengwish-web/yuanbao-life-os/releases/tag/v1.0.0-build-week)

The narrated demo shows all three real applications running and explains how Codex with GPT-5.6 accelerated product decisions, Kotlin implementation, regression testing, Gradle validation, and APK packaging.

## Why Yuanbao deserves to exist

Most “life super-apps” centralize data by centralizing trust. Yuanbao takes the opposite approach: it provides the breadth of a life platform without turning a person’s schedule, pet-health history, notes, or holdings into cloud exhaust. Each app is independently installable, works locally, exports human-readable JSON, and solves one domain exceptionally well.

This is not a slide-deck prototype. It is a runnable three-app product with Room databases, background work, widgets, alarms, device-side OCR, deterministic financial analysis, import/export flows, adaptive Compose UI, and automated tests.

## The three apps

### Yuanbao Schedule — a calendar that thinks in real life

- Day, week, month, and four-quadrant views for planning at different altitudes.
- Recurrence, date ranges, reminders, alarm delivery, overdue rollover, completion history, and bulk operations.
- A rich free-form notebook with paper categories, grid styles, drawing, images, floating text, layering, locking, undo/redo, and batch management.
- A landscape Pomodoro experience with a five-second animated mascot transition.
- Three Android home-screen widgets and local calendar integration.
- Versioned JSON backup with backward-compatible decoding.

### Yuanbao Life — one gentle record for the beings you care for

- Dedicated timelines for weight, health care, meals, places, and milestones.
- Purpose-built inputs for vaccination, deworming, dental care, meal type, amount, date, and location.
- Fast editing, batch deletion, clear empty states, and local JSON backup.
- Designed around a real family need: pet care is easy to forget precisely because the details are small and distributed.

### Yuanbao Finance — explainable personal-finance intelligence

- Valuation temperature for Nasdaq-100, S&P 500, Hang Seng TECH, CSI 300, and ChiNext 50, with explicit source and model disclosure.
- Device-side Chinese OCR for Alipay and Tonghuashun portfolio screenshots; low-confidence results require human review before import.
- Portfolio allocation visualization plus an explainable risk score based on risk exposure, concentration, diversification, and cash buffer—not opaque investment “advice.”
- Idempotent scheduled contributions using an official 2026 China A-share trading calendar. The ledger simulates planned contributions and never places trades.
- Market/policy news, local Room storage, daily background refresh, and merge-safe JSON backup.

## How Codex + GPT-5.6 changed the build

Codex was not a code-completion accessory; it was the engineering environment for the product. GPT-5.6 helped translate short product conversations into working vertical slices, continuously inspect the existing design language, research authoritative constraints, edit multiple Kotlin layers, run Gradle validation, diagnose regressions, and package APKs.

High-leverage examples:

1. **From ambiguous wish to deterministic behavior.** A natural-language request for “click once for a date, twice for a range” became a small date-selection state machine with regression tests covering single dates, reversed ranges, and restart behavior.
2. **Trustworthy finance instead of impressive-sounding finance.** Codex helped separate “valuation temperature” from licensed historical percentiles, define an auditable portfolio-risk policy, and make planned contributions idempotent with a `(plan, tradingDate)` ledger.
3. **Privacy as architecture.** Screenshot recognition was deliberately implemented on-device with bundled Chinese ML Kit, followed by a human confirmation screen. No brokerage screenshot is silently uploaded.
4. **Fast cross-layer iteration.** A single conversation routinely updated Room entities/DAOs, repositories, ViewModels, Compose screens, tests, resources, version metadata, and build outputs while preserving compatibility across three independent application IDs.
5. **Quality gates as part of the loop.** Codex repeatedly ran unit tests, Lint, Debug/Release builds, APK metadata checks, and signing checks, then used failures to drive the next edit.

The primary Codex session that contains the majority of the core implementation is:

```text
019f4634-d025-72b2-8472-3a83897a6435
```

The focused Yuanbao Finance build session is:

```text
019f6158-e732-7d30-8fd2-fda8d6b83e0c
```

## Architecture

```mermaid
flowchart LR
    UI[Jetpack Compose UI] --> VM[ViewModels + StateFlow]
    VM --> DOMAIN[Deterministic domain rules]
    VM --> REPO[Repositories]
    REPO --> ROOM[(Room / SQLite)]
    REPO --> JSON[Versioned JSON backup]
    FIN[Finance only] --> OCR[On-device ML Kit OCR]
    FIN --> WORK[WorkManager refresh + DCA ledger]
    SCHED[Schedule only] --> ALARM[AlarmManager + widgets + calendar]
```

The apps share a Gradle project and product language, but keep separate package names, databases, resources, workers, and APKs:

| Module | Application ID | Current version | Role |
|---|---|---:|---|
| `app` | `com.yuanbao.schedule` | 1.0.6 (9) | Schedule, notes, focus |
| `life` | `com.yuanbao.life` | 1.0.1 (2) | Care and life records |
| `finance` | `com.yuanbao.finance` | 1.0.0 (1) | Valuation and portfolio insight |

## Run it

### Fastest path for judges

Install the three prebuilt Debug APKs from the GitHub Release attached to this submission. Android 8.0 (API 26) or newer is required. The apps use different application IDs and can be installed side by side.

```bash
adb install -r YuanbaoSchedule-1.0.6-build9-debug.apk
adb install -r YuanbaoLife-1.0.1-build2-debug.apk
adb install -r YuanbaoFinance-1.0.0-build1-debug.apk
```

No account, API key, backend, or test credential is required.

### Build from source

Prerequisites:

- JDK 17
- Android SDK Platform 34 and Build Tools 34
- Android device/emulator running API 26+

Create `local.properties` in the repository root:

```properties
sdk.dir=/absolute/path/to/Android/Sdk
```

Then run:

```bash
./gradlew testDebugUnitTest assembleDebug
```

Windows:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

APK outputs:

- `app/build/outputs/apk/debug/app-debug.apk`
- `life/build/outputs/apk/debug/life-debug.apk`
- `finance/build/outputs/apk/debug/finance-debug.apk`

## Sample data

The [`sample-data`](sample-data) folder contains synthetic, non-sensitive JSON files that can be imported from each app’s backup/settings flow:

- `yuanbao-schedule-sample.json`
- `yuanbao-life-sample.json`
- `yuanbao-finance-sample.json`

The finance values are fictional and exist solely to exercise allocation and risk UI. They are not financial advice.

## Validation

The Build Week submission baseline was verified with:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug --console=plain
```

Result: **BUILD SUCCESSFUL** across all three application modules.

The repository contains unit coverage for recurrence, date/range selection, overdue rollover, completion rules, date filters, focus motion, calendar-event mapping, versioned backups, life-record rendering, finance OCR parsing, trading-calendar scheduling, and portfolio analysis.

## Privacy, safety, and limitations

- Schedule and life records stay in local Room databases unless the user explicitly exports them.
- Portfolio screenshot OCR runs on-device; users review parsed rows before import.
- Finance “temperature” is a documented calibration-band position, not a licensed historical percentile or a prediction.
- Risk analysis is an explainable planning aid, not investment advice or a regulatory rating.
- Planned contributions are local simulations and never place orders or move money.
- Live valuation/news sources may be unavailable; the UI exposes refresh failure and offline/reference states instead of fabricating data.

## What is next

- Optional encrypted device-to-device sync without mandatory accounts.
- A shared Yuanbao dashboard while preserving independent installability.
- Accessibility and localization passes for English-speaking users.
- More import adapters and year-versioned official trading calendars.
- Signed release builds and a reproducible release pipeline.

## License

MIT — see [LICENSE](LICENSE).
