# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.7.0] - 2026-12-02

- User-visible text lives in the five locale files. A blank OpenBB token no longer clears the stored token. Alpha Vantage calls stay inside the saved daily budget. WebDAV reports a conflict without matching error text. Gradle is 9.9.1.

## [0.6.1] - 2026-11-24

- Pin the release APK workflow to androiddevops 1.12.1 so the CycloneDX bill can find `fetch-verified.sh`. Tag 0.6.0 stays as published and has no APK.

## [0.5.0] - 2026-11-18

- Broker credentials and the biometric key are stored per vault. The default vault keeps the existing key names.
- FIRE expenses, savings, withdrawal rate, and return can be edited and are kept with the vault. Rebalance trades are named by instrument.
- IBKR Flex, Kraken ledgers, and Coinbase fills can sync read-only. WebDAV or Nextcloud can store the encrypted backup and will not overwrite a different ETag. Google Drive stays out. There is no billing SDK.

## [0.4.0] - 2026-11-13

- Pro features sit behind an entitlement gate and ship unlocked. There is no billing SDK. XIRR, the IRS annual report, and the dividend calendar stay free.
- More than one vault can live on the device. Each vault has its own SQLCipher database, Keystore wrap, and PIN. The original database stays `finsilo.db`.
- Insights can show a rebalancing simulator and FIRE / DRIP projections. Those notes are not financial advice.
- Broker CSV parsers have seeded Jazzer regression targets. The longer run is a monthly or manual workflow.
- Settings shows Trading 212 HTTP 401, 403, and 429. Unknown withholding tax is not booked as EUR 0. XIRR search reaches the existing Newton cap. Dividend cadence uses calendar months. A ticker with no suffix takes its country from the ISIN prefix.

## [0.3.0] - 2026-11-12

- Skip commodity buys that have no EUR amount, and skip a non-zero fee when its currency or FX rate is missing. A USD invert band is no longer applied to other currencies. Holdings before the first FX bar are omitted, and cash that would go negative is refused.
- Optional Trading 212 read-only sync (HTTP Basic, history only) from Settings, after unlock.
- Overview shows XIRR and a VWCE / S&P 500 comparison when stored history exists. The comparison is not a promised return.
- Insights shows a dividend calendar with forward 12-month income, and an IRS Anexo J/G annual summary as CSV and PDF. That report is not tax advice and not the official XML.

## [0.2.0] - 2026-11-12

- License the app as GPL-3.0-only and reserve EU text-and-data-mining rights in NOTICE.
- Value GBP, GBX, CHF, DKK, SEK, and NOK with Frankfurter crosses and a stored-rate fallback.
- Read CoinGecko prices with a typed JSON parser.
- Split the home screen into Overview, Holdings, Activity, and Insights.
- Call shared Android and common CI workflows. Release signing fails closed without a keystore.

## [Unreleased]

- Fix broker CSV import for DEGIRO transactions and account statements,
  Revolut commodity and crypto files, and Trading 212 USD buys (conversion
  fee, FX from total, IE `.DE` / DK `.CO` suffixes).
- Read CoinGecko closes from the `prices` array only.
- Round auto-funded buy notionals before the cash check, and value a TWR
  sub-period from the transaction prefix when stored NAV is end-of-day.
- Pin guardrails 1.8.0 and github-scaffold 1.7.0. Cite methodologies 1.7.0.
- Drop the Kotlin SEI maintainability-index gate (KT-CPLX-002). Match
  `lint_exception_max_days` and the Android lint error floor.
- Replace unchecked ViewModel factory casts with `viewModelFactory`.
