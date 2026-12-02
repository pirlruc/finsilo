# AI Agent Handoff — finsilo

## Identity

| Field | Value |
| --- | --- |
| **App** | FinSilo |
| **Package** | `com.pirlruc.finsilo` |
| **Type** | Native Android (Kotlin, Compose), offline-first portfolio tracker |
| **Docs** | `docs/ai-agent-handoff.md`, `docs/issues.yml`, `docs/limitations.md` |
| **Methodology** | [github-issue-adr](https://github.com/pirlruc/methodologies/tree/1.12.2/github-issue-adr) (Epic = decision record, Y-statement on new Epics, no ADR markdown files) |

## Current slice

Product phases through wave 7 are implemented. The published tag is **0.7.0** (versionCode **8**, [release 0.7.0](https://github.com/pirlruc/finsilo/releases/tag/0.7.0)), [FS-046](issues.yml). Version **0.6.1** (versionCode **7**) is [release 0.6.1](https://github.com/pirlruc/finsilo/releases/tag/0.6.1). Version **0.6.0** (versionCode **6**) is [FS-045](issues.yml). Do not move the **0.2.0**, **0.3.0**, **0.4.0**, **0.5.0**, **0.6.0**, **0.6.1**, or **0.7.0** tags. Tag 0.6.0 has no APK. `:domain` stays at the org 95/95 Kover floor. `:app` stays on the FS-041 floors (87 line / 75 branch). Untracked limits: [docs/limitations.md](limitations.md).

| Module | Path | Notes |
| --- | --- | --- |
| domain | `domain/` | JVM. FIFO ledger, valuator, history, TWR, YOC, signals, alerts, free-API parsers, broker CSV import, `RecordLedgerEntryUseCase`, `SaveTargetAllocationUseCase`, `RebuildNavHistoryUseCase`, `QuoteCurrency` (USD feeds × FX → EUR), `AppLockCrypto`, `PremiumFeature` / `FlagEntitlements` (MULTI_PORTFOLIO, REBALANCE, FIRE_DRIP only; XIRR, IRS, and the dividend calendar stay free), `VaultRegistry` (default file stays `finsilo.db`), `RebalanceSimulator`, `FirePlanner`. `Asset.locallyValued` covers CT/deposit and unlisted PPR. No Android APIs. |
| app | `app/` | Compose dashboard (split screens, holdings list, dual-currency quotes, **per-holding rating alert prefs + instrument edit**, **signed P&L colours**, **capital card with money-in vs cash interest vs gain/loss per broker**), ledger form (templates + manual close; **buys auto-fund a same-day cash deposit when cash is short**; **mark-to-market new buys probe the feed before persist**), PIN/biometric lock with recovery code (**overlay relock, process lifecycle**; **hybrid: overlay immediately, SQLCipher session evicted after 15 minutes in the background**; **biometric Keystore wrap of the SQLCipher key for cold start**, PIN fallback), settings (targets, tax CSV/PDF, encrypted backup), watchlist (**quote probe on add**, rating prefs), NAV home-screen widget, **broker CSV import** (T212 / DEGIRO / Revolut; **repeatable**, localized DEGIRO/Revolut headers, split cash columns) with **quote-symbol review** (lots always persist), Vico charts (**full pie for a single 100% slice**), encrypted Room **v11** (schema exported; **`fundamental_cache`** for seven days; v10 **`withholding_eur`** nullable, null means unknown; v9 **`broker_source`**; v8 unread nav columns still apply), OkHttp GET-only feed (**Stooq `stooq.pl/q/d/l/`** with allowlisted redirects), WorkManager 23:00 one-shot reschedule + notifications, sample seeder. Single-row ledger writes go through `saveLedgerEntry`; funded buys persist via `persistImport` so deposit+buy stay one Room transaction without extra repository methods (KT-CPLX-002). Dashboard loads quotes for the selected NAV chip; stored daily bars start at first purchase. |

## How to run checks

```bash
bash scripts/ci-local.sh
./gradlew :domain:koverVerify
./gradlew :app:testDebugUnitTest :app:koverVerifyDebug
bash scripts/issues-sync.sh --validate-only
bash scripts/check-analog-pins.sh
```

`:app` Kover verify reads `docs/guardrail-deviations.yml` (FS-041): 87% lines and 75% branches. Do not raise those floors. Measured above the floor on 2026-11-13 after wave 4. `:domain` still uses the org 95/95 floor from `config/kotlin.profile.thresholds.yml`. KT-TEST-002 excludes are `*_Impl`, `*_Impl$*`, `ComposableSingletons*`, `BuildConfig`, and `R` only. Do not exclude `*Kt$*` or restart groups. Room `viewModelScope` work does not finish before the next line under `UnconfinedTestDispatcher`; poll with a short sleep. Robolectric has no AndroidKeyStore — `AppContainer` has an internal constructor that takes prefs and a `MarketFeed` factory so unit tests skip the keystore. `PdfDocument` native code does not load under Robolectric. Composer dirty-flag branches inside composable bodies stay partly uncovered. Review the deviation on 2027-02-12.

`GUARDRAILS_READ_TOKEN` must be a fine-grained PAT that can read `pirlruc/guardrails` and that expires within 90 days. A classic PAT has no `github-authentication-token-expiration` header, so `tokens / audit` fails, and `drift` / `scaffold` then cannot check out the private pin. The same secret name on mat-aventuras already passes those jobs. Do not pass `GITHUB_TOKEN` as `checkout_token` into `common-token-audit`.

CI: `.github/workflows/quality.yml`, `domain-tests.yml` (tests + Kover verify), `android.yml`, `docs.yml`, `security.yml`, `dco.yml`. Actions are SHA-pinned. The `default-branch` ruleset requires `pins / pins`, `drift / drift`, `scaffold / verify`, `guardrails-analog`, `docs / verify`, `domain / gradle`, `infra / lint`, `secrets / secrets-sast`, `tokens / audit`, `gradle / gradle`, `codeql / analyze`, `mobsf / mobsf`, `sbom / sbom`, `scorecard / scorecard`, `supply-chain / supply-chain`, `dependency-review / review`, and `DCO`. `tokens`, `supply-chain`, `secrets`, `infra`, and `scorecard` skip when the author is dependabot[bot]. DCO skips Dependabot commits and merge commits. A human commit in a pull request must contain `Signed-off-by`. Numeric gates read analog `docs/guardrails/kotlin/profile.thresholds.yml` after `scripts/ci-init-guardrails.sh` (`GUARDRAILS_READ_TOKEN`); clone failure or an unset token uses the consumer copy `config/kotlin.profile.thresholds.yml`. Android jobs pin `android-actions/setup-android` **v4.0.4** (`be39fa83…`; v4.0.1 fails on runner cmdline-tools 20). Do not clone `.github/scaffold` in CI.

Toolchain: AGP **9.5.2**, Kotlin **2.4.21**, KSP **2.3.14**, Room **2.8.5** (stay on Room 2 / `SupportOpenHelperFactory`), SQLCipher **4.20.0**, Compose BOM **2026.09.00**, Robolectric **4.18**, OkHttp **5.5.1**, Gradle **9.9.1**, compileSdk **37**, targetSdk **37**, minSdk **26**, versionName **0.7.0** (versionCode 8). `gradle/kover-visibility/install.sh` builds a gitignored Java agent and `gradlew` attaches it, because Gradle 9.9.1 still emits `Configuration.setVisible` from Kover, AGP, KSP, and Detekt. `scripts/check-hardcoded-ui.py` fails on a Compose `Text("` literal. Schema migration tests read Room schemas from the debug asset source set. `org.gradle.warning.mode=fail` (KT-BUILD-005). Gradle: `JAVA_HOME=/opt/android-studio/jbr`, `ANDROID_HOME` set, `./gradlew --max-workers=6 -Dorg.gradle.jvmargs=-Xmx3g`. Stop the Gradle daemon before a Docker-heavy step. `premiumUnlocked` Gradle property defaults to unlocked; only the literal `false` sets `BuildConfig.PREMIUM_UNLOCKED` false. No billing SDK. Do not jump to Room 3. Release signing reads `ANDROID_KEYSTORE_*` and `RELEASE_TOKEN` from the `release` environment. Annotated tag **0.2.0** is merge commit `03eaff09ac5e905b417f9ee3a4bbb085cf1e56f8` ([release](https://github.com/pirlruc/finsilo/releases/tag/0.2.0), workflow run 43248307465). Dispatch or push from the tag ref; `main` cannot deploy to that environment. `:app:koverVerifyDebug` uses the FS-041 floors, not 95/95. Lint ignores the three version-available checks (Dependabot owns bumps). PIN and key writes call `commit()` in one helper so the caller observes failure. There is no API 37 system image; unit tests and lint are the check. Adaptive icons stay in `mipmap-anydpi-v26` because aapt only reads them there (`app/lint.xml`). Do not set `jvmToolchain(17)` on this image (JDK 21 only); target 17 via `compilerOptions`. OkHttp **5.5.0** (`Response.body` is non-null; do not implement `Interceptor.Chain` in tests; ECH/DoH is opt-in — keep the default system DNS). JUnit 6 needs `junit-platform-launcher` on `testRuntimeOnly`. Prefs use Keystore AES-256-GCM. The alias is per build type and migrates from `com.pirlruc.finsilo.prefs_aes256_gcm`. Debug does not read the release alias. Do not add `security-crypto` / EncryptedSharedPreferences. Robolectric’s JVM has no `AndroidKeyStore` provider — unit tests inject a software AES-GCM AEAD; production `open()` constructs the Keystore AEAD eagerly so the widget still fail-closes. Vico **3.3.1** pie API is `pieModel { series(...) }` (`pieSeries` is deprecated). ktlint uses `android_studio` via `.editorconfig`. detekt is **2.0.0-alpha.6** (`dev.detekt`; do not apply `io.gitlab.arturbosch.detekt` — 1.23.8 calls deprecated `ReportingExtension.file`, and there is no 1.23.9). `CyclomaticComplexMethod` max is 10 (`allowedComplexity: 10`; 2.x is inclusive). Fail on Warning+ (`failOnSeverity`), not the 2.x Error default. CI pins `actions/setup-java` **v6.0.1**, `gradle/actions/wrapper-validation` **v6.3.0**, and `github/codeql-action` **v4.37.9**.

## Analog pins (TOOL-001 / O14)

| Companion | How it is pinned |
| --- | --- |
| `pirlruc/guardrails` | Git submodule at `docs/guardrails/` tag **1.17.1** (`8508e93691aa3c4f769ecc215ddc83ecf26e70b2`) |
| `pirlruc/github-scaffold` | Git submodule at `.github/scaffold/` tag **1.14.3** (`1fca8a3b79c10d38d5b39747d2363070a07503da`) |
| `pirlruc/commondevops` | Reusable workflows at peeled tag **v6.12.0** (`ff65e7efbb7eea67bd659f886db0adb399f3a3f5`). Not a submodule |
| `pirlruc/androiddevops` | Reusable workflows at peeled tag **1.12.2** (`ba380335ef20e4e8546e1b3112157c1c47cc09b9`). Not a submodule |
| `pirlruc/methodologies` | Cited by tag **1.12.2** where a repo-owned file already names a methodologies tag. Not a submodule |

Private clones need `CURSOR_REPO_READ_TOKEN` (GitHub PAT) at VM start. `git submodule update --init` uses the public HTTPS URLs in `.gitmodules`.

Heimdall ([NjordLabs/heimdall](https://github.com/NjordLabs/heimdall)) is an Android SDK stack (app, kit, core). FinSilo stays two Gradle modules (`:domain`, `:app`) with constructor injection.

## github-issue-adr

Authored backlog: [`docs/issues.yml`](issues.yml). Targets: [`docs/issues-sync-targets.yml`](issues-sync-targets.yml). Deviations: [`docs/guardrail-deviations.yml`](guardrail-deviations.yml). KT-TEST-002 on `:app` stays 87 line / 75 branch (FS-041, review 2027-02-12). APP-ENT-001 records that nothing is sold, the app is offline, billing is deferred, and premium is a client `BuildConfig` flag (FS-PRO-001, review 2027-05-24). Do not lower either gate. Kotlin thresholds match analog 1.8.0, including `doc_coverage` and `lint_exception_max_days`. There is no `min_maintainability_index` (KT-CPLX-002). Android thresholds match `android/profile.thresholds.yml`. KT-SEC-004 is checksum-pinned **grype** on the Gradle CycloneDX BOM (OSV Scanner stays complementary).

Root wrappers call the submodule (do not vendor cppdevops CI):

```bash
bash scripts/setup-issue-scaffold.sh
bash scripts/issues-sync.sh --repo pirlruc/finsilo --yaml docs/issues.yml --dry-run
bash scripts/sync-templates.sh
```

Issue content lives only in `docs/issues.yml`. Changing an `id` orphans the GitHub issue.

GitHub publish is **blocked in this VM**: `CURSOR_REPO_READ_TOKEN` is a fine-grained PAT with `issues=read` (`X-Accepted-GitHub-Permissions: issues=read; pull_requests=read`). `setup-issue-scaffold.sh` and `issues-sync.py` therefore 403 on label/milestone/issue create. Tracked as [TOOL-003](issues.yml). After the owner grants **Issues: Read and write** (and Contents remains as today), run:

```bash
bash scripts/setup-issue-scaffold.sh
bash scripts/issues-sync.sh --repo pirlruc/finsilo --yaml docs/issues.yml --dry-run
bash scripts/issues-sync.sh --repo pirlruc/finsilo --yaml docs/issues.yml
```

Then `--update` if rewriting bodies. Do not hand-create issues the manifest owns.

## What is still open after phases 1–6

Product leftovers (do not block calling 1–6 “shipped” except as noted):

- [FS-008](issues.yml) — kotlinx.serialization when a **third** JSON feed lands. Regex stays while the set is Frankfurter + AV + CoinGecko JSON plus Stooq CSV.
- Open value backlog: [FS-008](issues.yml) (typed JSON parsers, deferred), [FS-034](issues.yml) market TLS pinning, [FS-PRO-001](issues.yml) T4 and T6 (T9 and T10 deferred; T5, T7, T8, T11, T12 done), [FS-043](issues.yml) done, [TOOL-003](issues.yml) GitHub issue publish. [FS-026](issues.yml), [FS-042](issues.yml), [FS-PRO-001](issues.yml) T1–T3, and [GATE-007](issues.yml) are done in the manifest (not closed on GitHub until sync). Analog pins are annotated tags **1.8.0 / 1.7.0** ([TOOL-004](issues.yml)). Earlier pins were 1.6.0 / 1.5.0. Merged in [PR #15](https://github.com/pirlruc/finsilo/pull/15) (`bd0ddb1`): analog bump [TOOL-002](issues.yml), CI 1.4–1.6 gaps [GATE-005](issues.yml), analog-clone fallback and setup-android 4.0.4 [GATE-006](issues.yml), dead-code and lock/HTTP hardening [FS-032](issues.yml), picker privacy cover [FS-033-T1](issues.yml). Merged in [PR #18](https://github.com/pirlruc/finsilo/pull/18): lock hash/wrap unify [FS-033-T2](issues.yml), dashboard report fields [FS-033-T4](issues.yml), Room v8 unread nav columns [FS-035](issues.yml). Merged in [PR #20](https://github.com/pirlruc/finsilo/pull/20): manual capital, shared statement/AES-GCM paths, and hashed alert keys [FS-036-T1](issues.yml). Earlier leftovers already done: backup [FS-017](issues.yml), FIFO CSV/PDF [FS-018](issues.yml), NAV widget [FS-019](issues.yml), threshold alerts [FS-020](issues.yml), dual-currency holdings [FS-021](issues.yml), manual closes [FS-022](issues.yml), templates [FS-023](issues.yml), watchlist [FS-024](issues.yml), PIN-wrapped SQLCipher [FS-027-T2](issues.yml), Keystore AES-GCM prefs [FS-028](issues.yml), quote probe / biometric DB wrap / rating prefs / backup export [FS-030](issues.yml), first-purchase daily history / range dashboard loads / hybrid lock [FS-031](issues.yml). CSV import [FS-025](issues.yml) was already done. Do not reopen [FS-DEC-001](issues.yml). GitHub still has **zero issues** until [TOOL-003](issues.yml) (LIM-GH).

FS-030 follow-up in this branch: rating alerts ignore `NONE` priors; overlapping pickers keep `FLAG_SECURE` until depth 0; tax/backup CreateDocument writes tax CSV/PDF even when no backup name is pending; restore/quote HTTP bodies are size-capped; quote probes use compact AV/Stooq/CoinGecko windows and reuse a ticker cache on CSV review.

FS-031 in this branch: daily closes from first purchase are stored in full (about 0.06–0.1 MB/holding/year; not pruned or stepped — tens of MB for a 20-name decade is not material, and SMA-200/NAV need consecutive dailies). Charts draw every daily in the selected range; dashboard loads the selected HistoryRange; hybrid lock evicts SQLCipher after 15 minutes in the background.

Phase 7 quality/coverage/security gates are [GATE-001](issues.yml) (done, including Kover 95/95). Analog clone and detekt `@Composable` ignore leftovers are [GATE-003](issues.yml) (done). Gradle 9 `ReportingExtension.file` deprecation is [GATE-004](issues.yml) (done; detekt 2.x). Guardrails 1.6.0 CI alignment is [GATE-005](issues.yml) (done: ShellCheck, doc-links, analog pins, grype, SPDX license gate). Runner analog-clone fallback and setup-android 4.0.4 are [GATE-006](issues.yml) (done). Analog-versus-consumer key matching still waits on a renewed PAT ([GATE-007](issues.yml)).

Untracked limits (Semgrep registry, signing/release, emulator/SQLCipher, AV quota, GitHub Issues write): [limitations.md](limitations.md).

- Room `@Insert(OnConflictStrategy.REPLACE)` on `assets` is DELETE+INSERT, so SQLite CASCADE wipes lots, quotes, and price alerts. Asset writes use `@Upsert`.

## Market feed (GET only)

| Asset | Source | Key |
| --- | --- | --- |
| FX EUR/USD | Frankfurter latest + `from..to` history, then Alpha Vantage `CURRENCY_EXCHANGE_RATE` | AV optional |
| Crypto | CoinGecko `market_chart` | none |
| EU listings (`.DE`, …) | Stooq daily CSV, then AV | AV optional |
| Commodities | Stooq `https://stooq.pl/q/d/l/?s=xauusd` (trailing slash; `stooq.com` still allowlisted for 301); AV `WTI`/`BRENT`/… or XAU FX (spot-only does not replace a stored series) | AV for non-XAU |
| US stocks / ratings | AV `TIME_SERIES_DAILY` (full) + `OVERVIEW` (skipped if rating is newer than 7 days) | AV |
| Unlisted PPR | Local NAV (buy + interest); skipped on sync | — |
| Listed PPR | `quoteSymbol` / exchange suffix; routed like an ETF | — |

Sync skips names whose last stored bar date is already `asOf` and requests the rest oldest-first (never-quoted first) so one Alpha Vantage key is not wasted on fresh symbols. Watchlist `OVERVIEW` runs when the effective rating-alert set is non-empty (defaults are Buy / Strong Buy). Holding daily bars persist from the first BUY (else first lot date) and are not pruned (about 0.06–0.1 MB per holding per year). Dashboard reads only the selected `HistoryRange` window plus the latest bar per asset. Charts draw every daily in that window.

The OkHttp client refuses non-GET, non-allowlisted HTTPS hosts, and non-443 ports. Quote IOException text is host-only when the cause might include an Alpha Vantage query string. SMA is computed locally in `SyncMarketDataUseCase`. Quotes use `Asset.feedSymbol`. USD feeds (CoinGecko, AV US/commodities, Stooq XAU) stay USD and convert with stored EUR-per-USD even when the instrument is booked in EUR (`QuoteCurrency`). Execution FX on a USD trade does **not** overwrite `currency_history` when that date already has a row ([FS-014](issues.yml)). Empty FX history omits USD-quoted holdings from NAV and surfaces a dashboard warning ([FS-005](issues.yml)).

## Security

- SQLCipher wraps, optional Alpha Vantage key, PIN hashes, and widget NAV in Keystore AES-256-GCM SharedPreferences (`SecurePreferences`). PIN hashes and SQLCipher wraps share `finsilo_credentials` so setup, recovery PIN reset, wrap upgrade, and recovery rotation are one `commit()` ([FS-033-T2](issues.yml)). Fake lock tests still use the two-step path with `rollbackLastWrap`.
- First-launch PIN (4–8 digits), optional biometrics, and a one-time recovery code that resets the PIN. Recovery cannot reconstruct the PIN. PIN/recovery hashes use PBKDF2-HMAC-SHA256 at 210k iterations (off the main thread). Five failed PIN/recovery attempts start a 30s lockout that doubles, cap 15 minutes. Settings changes to biometrics or the recovery code require the current PIN. The session re-locks when the **process** goes to the background (`ProcessLifecycleOwner` `ON_STOP`; skipped while the biometric prompt or an external picker is showing). Relock overlays the PIN screen so in-progress ledger fields are kept. After **15 minutes** still in the background, Room is closed and the SQLCipher session key is wiped even if the overlay was skipped for a picker or biometric sheet; returning to the PIN screen before that keeps the session. A wrap-upgrade confirm that is still open is aborted on that eviction so the user is not stuck without a session. Night sync no-ops when the session is closed. An empty Unlock tap does not count as a failed attempt. Recovery code screens show a copy icon beside the code; the clipboard is cleared after 60s via a main-looper `Handler` (`FLAG_SECURE` stays on the activity except while a document picker is open).
- SQLCipher passphrase parsing uses the same hex decoder as the lock (corrupt prefs fail closed; they do not throw `NumberFormatException`). PIN and recovery wrap the 32-byte key; a third wrap is Keystore AES-GCM with per-use `AUTH_BIOMETRIC_STRONG` (`setUserAuthenticationParameters(0, …)` on API 30+, validity `-1` below), `setUserAuthenticationRequired(true)`, and `setInvalidatedByBiometricEnrollment(true)`. Cold start can unwrap with biometrics; **Use PIN** or failure falls back to PIN. Biometric unwrap copies the key before the prompt callback zeros it. Enrollment change shows “Biometrics changed. Enter PIN.” then reseals. Backup files are FSILO-LEDGER-3 (rating alert rows); decode still accepts v1/v2. Backup TSV unescape is left-to-right so `\\n` in a name is not turned into a newline.
- Room v2→v10 schema changes are `AutoMigration` (no `execSQL` in `src/main`). v9 adds optional `broker_source` on `transactions`. v10 adds nullable `withholding_eur` (null is unknown, not zero). Family vaults use `finsilo-vaults.txt` beside the database; the original vault stays `finsilo.db` with unprefixed preference keys. Extra vaults use `finsilo-<id>.db` and `vault.<id>.*` keys. Scanner scope filters are listed in [`docs/scanner-exceptions.md`](scanner-exceptions.md); there are no finding-level ignores.
- `FLAG_SECURE` and `filterTouchesWhenObscured` on the main activity (no screenshots of the ledger/PIN; ignore overlay taps). While a document picker is open the flag is cleared after an opaque cover is composed; it is restored before the cover is removed. Ledger nodes are hidden from accessibility while that cover is up. Alert dedup keys in `finsilo-alerts` are SHA-256 digests (`AlertPublishKey`); the lock-screen public version says “Portfolio alert” with no symbol or price. Shade text while the in-app overlay is up is [FS-036-T4](issues.yml).
- Hash/wrap dual-write uses compensating rollback (`rollbackLastWrap`) only on the fake/two-store test path. Production uses one `finsilo_credentials` file ([FS-033-T2](issues.yml)).
- `android:allowBackup="false"` and backup exclusion rules.
- INTERNET permission for GET-only sync; cleartext disabled; quote URLs built with `HttpUrl.Builder` and restricted to Frankfurter / Alpha Vantage / CoinGecko / Stooq.
- `POST_NOTIFICATIONS` for Phase 5 alerts; skipped at runtime if denied (API 33+).

## Security scanners vs tools already in place

None of CodeQL, OSV Scanner, or Mobile Security Framework were in the repo before GATE-001-T6. They **complement** the existing CI-012 jobs; they do not replace them.

| Tool | Role | Overlap |
| --- | --- | --- |
| **gitleaks** (already in `security.yml`) | Secrets in git history | Not replaced. CodeQL/MobSF may also flag hardcoded secrets; gitleaks is the secret-scan gate (KT-SEC-003). |
| **semgrep** `r/kotlin` + `r/generic.secrets` (already) | Pattern SAST, ERROR+ | Complementary to **CodeQL** (interprocedural dataflow) and **mobsfscan** (Android/MobSF rules). Kotlin pack default is semgrep-only; CodeQL is extra. |
| **dependency-review-action** (already, PRs only) | GitHub Advisory on the PR diff | Complementary to **OSV Scanner**, which scans the full tree / version catalog and the CycloneDX SBOM against OSV.dev on every push. |
| **syft** CycloneDX (already in `android.yml`) | SBOM inventory, not a vuln gate | OSV can consume that SBOM when it exists. |
| **Android lint / detekt** | API/quality | Not MobSF. lint may catch some manifest issues; mobsfscan is MASVS-oriented. |
| **CodeQL** (new) | Interprocedural SAST (`java-kotlin`, `security-extended`) | Not previously included. CI-only (`github/codeql-action`). |
| **OSV Scanner** (new) | Dependency vulns (OSV.dev) against the Gradle CycloneDX BOM (`cyclonedxBom`, runtime classpaths) | Complements PR-only dependency-review. Local: `scripts/run-osv-scanner.sh`. |
| **grype** (GATE-005) | KT-SEC-004 dependency vuln scan on the same CycloneDX BOM | Named org tool; OSV stays complementary. Local: `scripts/run-grype.sh`. |
| **SPDX license gate** (GATE-005) | SC-LIC-001 against analog `license_deny_list` / `license_allow_list` | Org defaults are empty lists (gate runs, denies nothing) until a release allow-list is filled. |
| **MobSF mobsfscan** (new) | Mobile Security Framework source SAST | Not previously included. Full MobSF Docker APK analysis is not in CI (no Docker in this flow); mobsfscan is the CI-practical MobSF gate. |

## Sample data

`SamplePortfolioFactory` is deterministic synthetic data (not market data). Includes AAPL (USD), VWCE.DE, BTC, unlisted PPR (ISIN on the asset row, interest stays in NAV), CT, deposit, XAU commodity, and three AAPL dividends for YOC. Loaded only from the empty-state button. AAPL’s last sample bar is forced through a golden cross for demo only ([FS-011](issues.yml)). Unlisted PPR has no invented daily quotes. Live sync and notifications use stored SMAs only.

## Ops workflow reuse

FinSilo follows the commondevops submodule strategy: `docs/guardrails` and `.github/scaffold` only. Methodologies stays a tag citation. The ops repos are reusable-workflow hosts, not libraries to vendor. Treat them as private: they are being turned private again.

| Repo | Jobs that fit this app | Wired here? |
| --- | --- | --- |
| commondevops | `common-infra-lint`, `common-doc-verify`, `common-secrets-sast`, `common-supply-chain`, `common-scaffold-verify`, `common-scorecard` | Yes, in `.github/workflows/ops-reuse.yml`, tag **5.1.2** `b3c462be`. FinSilo does not checkout the ops repos. The reusable workflow checkouts commondevops for its scripts, with `COMMONDEVOPS_READ_TOKEN`. Scorecard `repo_token` is the same secret and must also read this repo. When commondevops is private, its Actions access setting must allow this repository. Local ShellCheck, link lint, `p/kotlin` semgrep, and Gradle CycloneDX grype stay. [CMN-PIN-002](https://github.com/pirlruc/commondevops/issues/159), [CMN-PUB-001](https://github.com/pirlruc/commondevops/issues/160). Scans of `.` also see the callee checkout: [CMN-SCAN-001](https://github.com/pirlruc/commondevops/issues/166). |
| commondevops | `common-release`, `artifact-sweep` | No. This app does not publish GHCR images or cut that release workflow. |
| containerdevops | lint/build/scan/publish/IaC | No. There is no production Dockerfile. Pin follow-up [CDO-PIN-002](https://github.com/pirlruc/containerdevops/issues/124). |
| cppdevops | `cpp-quality`, tests, docs, CodeQL, dynamic, `cpp-mobile-matrix` | No. Those jobs are CMake/clang/NDK, not AGP. [CPPD-PIN-002](https://github.com/pirlruc/cppdevops/issues/82). |
| pydevops | `python-quality` | No. Python here is CI helpers, not a uv package. [PDO-PIN-002](https://github.com/pirlruc/pydevops/issues/161). |

Cross-repo issues that are not ops pins: [GR-KT-SUP](https://github.com/pirlruc/guardrails/issues/182) (platform `@Suppress` vs the 14-day clock), [GS-PIN-LAG](https://github.com/pirlruc/github-scaffold/issues/147) (scaffold 1.7.0 defaults lag the tags), [MTH-PUB-OPS](https://github.com/pirlruc/methodologies/issues/118) (public app does not submodule private ops repos). Those issues were opened directly because contents write was not available to push `docs/issues.yml` on the private repos. Append the epics there before the next issues-sync so the manifest owns the bodies.

## Recent history

Review pass (merged in [PR #20](https://github.com/pirlruc/finsilo/pull/20)): manual ledger rows show on the capital card as `BrokerSource.MANUAL` (not stored on transactions). Trading 212 and Revolut statement rows, DEGIRO holding drafts, CSV header lookup, Alpha Vantage GETs, ledger dropdowns, and capital-card lines share helpers. SQLCipher wraps and backups share `AesGcmPassphrase`. Alert dedup prefs store a SHA-256 digest, and the lock-screen public notification has no holding text. Guardrails pin stays **1.6.0** (latest annotated tag); `docs/guardrail-deviations.yml` stays empty. Scanner finding suppressions stay empty; scope filters in [scanner-exceptions.md](scanner-exceptions.md) were not widened. Medium fail bars remain [FS-033-T3](issues.yml).

Broker CSV follow-up (main, PR #19): DEGIRO/Revolut locale + split cash columns so later imports work; cash-sweep `INTEREST` vs deposits; dashboard capital card (money put in, leftover cash, interest, signed gain/loss per `BrokerSource`); Room v9 `broker_source`; Stooq daily CSV on `stooq.pl/q/d/l/` with redirects for XAU 301s. Per-broker leftover cash/lots come from a **global FIFO walk** (`CapitalAttributor`) so a later import that spends another broker’s EUR-CASH does not invent a phantom gain. Import fingerprints include `BrokerSource` (v8 untagged deposits still match a later interest row). Kover still 95/95 on `:domain`. Android UI was not emulator-checked in this pass.

Unlock crash fix: biometric Keystore keys now require per-use `AUTH_BIOMETRIC_STRONG` (`setUserAuthenticationParameters(0, …)` on API 30+, validity `-1` below). A key that throws `UserNotAuthenticatedException` or `KeyPermanentlyInvalidatedException` is deleted; decrypt then asks for PIN and drops the wrap so the next PIN reseals. `BiometricPrompt.authenticate` and lock actions catch failures instead of killing the process. A stale biometric key drops the wrap and sets PIN fallback so the unlock screen does not auto-prompt in a loop. `openLedger` opens the SQLCipher database before the UI is marked unlocked and does not zero the passphrase array SQLCipher retains.

Analog bump ([TOOL-004](issues.yml)): guardrails **1.8.0** (`aa5184ce`) and github-scaffold **1.7.0** (`e76bb3fd`). Methodologies citations in repo-owned docs are **1.7.0**. The SEI maintainability job is gone. ViewModel factories use `viewModelFactory`. One `@Suppress("DEPRECATION")` remains for the API 26–29 biometric key spec. `docs/guardrail-deviations.yml` stays empty.

Dependabot and ops callers ([TOOL-004-T4](issues.yml)): gradle, pre-commit, github-actions, and gitsubmodule are in the monthly group. `github-private` is `DEPENDABOT_GITHUB_TOKEN` on github-actions and gitsubmodule. `ops-reuse.yml` calls six commondevops workflows at **5.1.2**. FinSilo workflows and scripts do not checkout ops repos. `COMMONDEVOPS_READ_TOKEN` is the callee checkout token and the Scorecard PAT.

Cross-repo follow-ups opened because private-repo contents write was unavailable: commondevops #159, #160, and #166, guardrails #182, github-scaffold #147, containerdevops #124, cppdevops #82, pydevops #161, methodologies #118. Each body says to add that epic to the target repo's `docs/issues.yml` before the next issues-sync, matching the `[ID]` already in the title.

Open issues that stay open: FS-PRO-001-T4 (IBKR/Kraken/Coinbase) and T6 (zero-knowledge sync). T9 and T10 are retitled deferred: the entitlement gate is the only switch, and billing or tax-season work is not in this release. FS-PRO-001-T5, T7, T8, T11, and T12 are done in the manifest. FS-043 (Trading 212 status, withholding, XIRR bound, dividend months, ISIN country) is done. FS-026, FS-042, FS-033, GATE-007, and FS-PRO-001-T1 through T3 are closed on GitHub. FS-038, FS-039, and FS-040 are done. gitsubmodule is outside the Dependabot `all-dependencies` group. Workflows call androiddevops 1.7.0 and commondevops v6.2.0. API 37 (`mat_api37`, `system-images;android-37.0;google_apis;x86_64`) is installed. The debug APK installed. The headless emulator then dropped the activity service, so that launch is not a clean smoke. Navigation is covered by Robolectric. Jazzer regression targets run inside `:domain:test` with a bounded seed; `.github/workflows/jazzer.yml` is `workflow_dispatch` or monthly only.

Wave 4 (this branch): Pro screens sit behind `PremiumFeature` and `BuildConfig.PREMIUM_UNLOCKED` (default unlocked, no billing SDK and no secret in the APK). The default vault is still `finsilo.db`. Broker CSV fuzz targets are `BrokerCsvFuzzTest`. `scripts/check-threshold-drift.sh` treats a non-empty consumer `license_allow_list` as stricter when the analog list is empty, and fails if an allowed SPDX id is also denied. GPL-3.0-only stays off the allow list.

Wave 6 ([FS-045](issues.yml)): BigDecimal fundamentals (P/E, PEG, FCF yield, ROE, ROIC, D/E, EV/EBIT, interest coverage) return null when undefined. Alpha Vantage OVERVIEW, INCOME_STATEMENT, BALANCE_SHEET, and CASH_FLOW share the 25/day budget. Equities only; ETF and crypto are not applicable. OpenBB is off until the vault stores an https base URL and token. The valuation card is on the holding and the watchlist. WebDAV create uses `If-None-Match: *`; a conflict offers download or keep local. Prefs keystore aliases are per build type and migrate from `com.pirlruc.finsilo.prefs_aes256_gcm`. CoinGecko prices parse as `BigDecimal`. Material You dynamic color defaults off. Locales: en, pt-PT, pt-BR, es, fr. ClusterFuzzLite `build.sh` builds Jazzer JVM targets. `scripts/check-ci-local.sh` was green on 2026-11-24 (`:domain:koverVerify` 95/95, `:app:koverVerifyDebug` at the FS-041 floors, lint, assembleDebug, gitleaks, syft, osv, grype, licenses, mobsfscan). Emulator smoke on `mat_api36` and `mat_api37` did not run in this session; do not boot an emulator while Gradle is running. FS-PRO-001-T9, T10, and T13 stay open. `docs/continuous-improvement.md` is not in this repo.

`dco.yml` calls `common-dco.yml` and then a local job named `DCO`, because the ruleset requires the check `DCO` and the reusable job is reported as `signoff / dco`. androiddevops 1.12.0 reusable workflows set concurrency to `{caller workflow name}-{ref}`, so Gradle, CodeQL, and MobSF each have their own workflow file. `android-apk-sbom.yml` and `android-release-apk.yml` at 1.12.0 exit because `run-osv-sbom.sh` requires `COMMONDEVOPS_SCRIPTS` and that tag never sets it. Tag 1.12.1 checks the helper out. Callers pin `ba380335ef20e4e8546e1b3112157c1c47cc09b9` (androiddevops 1.12.2). The pull-request SBOM check stays `sbom / sbom` via `.github/workflows/sbom-reusable.yml`, which runs the repo syft, OSV, grype, and license scripts. The 0.6.0 tag workflow assembled the signed APK and stopped before upload, so release 0.6.0 has no APK and no attestation. Do not move that tag. Do not edit the ruleset.

*Last updated: 2026-12-02 — published tag is [0.7.0](https://github.com/pirlruc/finsilo/releases/tag/0.7.0) (versionCode 8). Do not move tags 0.2.0 through 0.7.0. Tag 0.6.0 has no APK. Google Drive and billing stay deferred.*
