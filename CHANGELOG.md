# Changelog

All notable changes to this project will be documented in this file.

## [2.2.0](https://github.com/Paubox/paubox-java/compare/v2.1.0...v2.2.0) (2027-01-01)


### Features

* **forms:** submit to forms that require hCaptcha with the API key ([#52](https://github.com/Paubox/paubox-java/issues/52)) ([63bf4c6](https://github.com/Paubox/paubox-java/commit/63bf4c6a607ec512f50770595f7351ad46e85933))


### Bug Fixes

* **forms:** send submissions as UTF-8, so characters such as the ʻokina are kept ([63bf4c6](https://github.com/Paubox/paubox-java/commit/63bf4c6a607ec512f50770595f7351ad46e85933))

## [2.1.0](https://github.com/Paubox/paubox-java/compare/v2.0.0...v2.1.0) (2026-12-15)


### Features

* add the Email API's Marketing endpoints (MarketingService) ([#50](https://github.com/Paubox/paubox-java/issues/50)) ([e6b7e71](https://github.com/Paubox/paubox-java/commit/e6b7e71ae6b7e16f70a1c0a726f9ed534e80a698))

## [2.0.0](https://github.com/Paubox/paubox-java/compare/v1.3.1...v2.0.0) (2026-10-14)


### ⚠ BREAKING CHANGES

* manage webhook subscriptions on the Paubox webhooks service ([#47](https://github.com/Paubox/paubox-java/issues/47))

### Features

* manage webhook subscriptions on the Paubox webhooks service ([#47](https://github.com/Paubox/paubox-java/issues/47)) ([032c1f0](https://github.com/Paubox/paubox-java/commit/032c1f05479462ede2ec0fd2cccc2af6cfa1c8d2))

## [1.3.1](https://github.com/Paubox/paubox-java/compare/v1.3.0...v1.3.1) (2026-10-02)


### Bug Fixes

* **receiving:** use the /v1/email base and attachment UUIDs ([#45](https://github.com/Paubox/paubox-java/issues/45)) ([51d7ada](https://github.com/Paubox/paubox-java/commit/51d7ada61599dc4977a957e5e465c71f8ab928dc))

## [1.3.0](https://github.com/Paubox/paubox-java/compare/v1.2.0...v1.3.0) (2026-09-17)


### Features

* webhook endpoint CRUD support ([#43](https://github.com/Paubox/paubox-java/issues/43)) ([0dd522a](https://github.com/Paubox/paubox-java/commit/0dd522a6349387c2ae9a262d41c72182a41bd533))

## [1.2.0](https://github.com/Paubox/paubox-java/compare/v1.1.1...v1.2.0) (2026-09-16)


### Features

* add receiving (inbound email) endpoints ([#41](https://github.com/Paubox/paubox-java/issues/41)) ([23bf289](https://github.com/Paubox/paubox-java/commit/23bf2893f57cfb9acfe3861a44e0fcb3c28c2e86))

## [1.1.1](https://github.com/Paubox/paubox-java/compare/v1.1.0...v1.1.1) (2026-09-10)


### Bug Fixes

* omit null fields from message JSON payload ([#39](https://github.com/Paubox/paubox-java/issues/39)) ([effaf35](https://github.com/Paubox/paubox-java/commit/effaf35d3076b9c9d43f4c8dc452f573a796f31c))

## [1.1.0](https://github.com/Paubox/paubox-java/compare/v1.0.0...v1.1.0) (2026-09-09)


### Features

* add scheduled send support ([#36](https://github.com/Paubox/paubox-java/issues/36)) ([3a0dd80](https://github.com/Paubox/paubox-java/commit/3a0dd80828c7900a7c5c6fadec468e0af9c8f392))

## 1.0.0 (2026-08-21)

First tagged release. This SDK had never been published to a registry and had
never carried a git tag, so the notes below describe the state of the source at
`1.0.0` rather than a diff against a previously shipped artifact — there isn't
one.

### 🚀 Features

- **Transactional Email** via `EmailService` / `EmailInterface`: send messages, send bulk messages, and retrieve delivery disposition
- **Paubox Forms** via `FormsService` / `FormsInterface`
  - Public endpoints, no credential attached: retrieve a form, submit a form with attachments
  - Form management with a scoped API key (`forms` scope, sent as a Bearer token): list, create, update, archive, unarchive, copy, and form statistics
  - Submissions: list submissions, and CSV and PDF export
- Request and response models under `com.paubox.data` for every endpoint

### ⚠️ Notes for consumers

- The `Paubox.Email.API.jar` committed under `stable-jar-file/` was last rebuilt in **November 2019** and predates all of the Forms work above. Releases from `1.0.0` onward attach a freshly built jar to the GitHub release; prefer that over the committed file
- The SDK is not on Maven Central. Publishing is deliberately out of scope for now
