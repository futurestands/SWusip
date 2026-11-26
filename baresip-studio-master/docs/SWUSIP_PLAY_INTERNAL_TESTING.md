# SWUSIP Google Play Internal Testing

## Release gates

- Keep the Play application ID `ug.go.mwe.swusip`. The proposed build is 593 (1.0.7-internal). Check the highest version code in every Play track before building.
- Confirm ownership of the Play Console app record and its Play App Signing enrollment. If it already exists, use the registered upload key. For a first release, have the organisation's release owner provision a dedicated upload key in approved storage and choose the Play app-signing key in Play Console. Keep the keystore, credentials, recovery copies and private keys outside the repository and GitHub.
- Resolve and review the actual release dependency graph and merged manifest. Inventory the native archives and record upstream revisions and checksums, including OpenSSL, baresip, re and codecs. The local OpenSSL headers identify 4.0.4-dev. Verify the linked archive's provenance, check upstream advisories and replace any unapproved development or affected builds with compatible, pinned releases before distribution. Review MMS library and transitive dependencies alongside native components.
- Restricted SMS/MMS and call-log permissions require a supported default-handler use or a policy exception. Exercise the default Phone and SMS roles on a physical device, including denial and revocation. Prepare the Permissions Declaration with demonstrations of each core use, including why system call-log writes are needed. If Play does not accept the use, review the feature and permission scope with the owner before altering distribution. [Google Play sensitive permissions policy](https://support.google.com/googleplay/android-developer/answer/16558241)
- Prepare the Play foreground-service declaration for SIP registration, ongoing calls and microphone use. Demonstrate incoming calls with the screen locked and explain the full-screen intent use. Review direct battery exemption, overlay, boot startup and legacy storage permissions against their actual call sites and test the app with optional permissions denied.
- Verify release startup, JNI, SIP transport, permissions, authentication, role loss and restore behavior with shrinking enabled. Verify AAB configuration shows `PAGE_ALIGNMENT_16K`, check ELF LOAD alignments for every packaged native library, and run a Play-equivalent build on an Android 15+ 16 KB device. Validate arm64 pilot coverage against the device roster. [Android 16 KB guidance](https://developer.android.com/guide/practices/page-sizes)

## Build and signing

Use JDK 21, the checked-in Gradle wrapper, SDK 37, and the NDK and CMake versions pinned in the app build. Provision native archives per the native build instructions and record their provenance. Inject these process environment variables using the organisation's approved secret mechanism.

| Variable | Value |
| --- | --- |
| `SWUSIP_UPLOAD_KEYSTORE` | Absolute local path outside the checkout |
| `SWUSIP_UPLOAD_STORE_PASSWORD` | Keystore password |
| `SWUSIP_UPLOAD_KEY_ALIAS` | Upload key alias |
| `SWUSIP_UPLOAD_KEY_PASSWORD` | Upload key password |

From the Android project directory, run:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintRelease
.\gradlew.bat --no-daemon --no-configuration-cache :app:bundleRelease
jarsigner -verify -verbose -certs app/build/outputs/bundle/release/app-release.aab
keytool -printcert -jarfile app/build/outputs/bundle/release/app-release.aab
Get-FileHash -Algorithm SHA256 app/build/outputs/bundle/release/app-release.aab
```

Compare the certificate SHA-256 fingerprint with the approved upload certificate. Run `bundletool validate` and `bundletool dump config` against that same bundle. Retain the AAB, checksum, release mapping and any native symbols in restricted artifact storage. Play generates and signs the delivered APKs with the app-signing key. [Play App Signing](https://support.google.com/googleplay/android-developer/answer/9842756)

## Play Console listing draft

| Field | Draft |
| --- | --- |
| App name | SWUSIP |
| Short description | SIP calling and customer workflows for authorised SWUSIP agents. |
| Full description | SWUSIP supports authorised agents handling inbound and outbound calls through their organisation's SIP service. Agents can look up customer records, review call history and record follow-up notes. Access requires organisational authorisation and service configuration. |
| Category | Business, subject to owner review |
| Support | Confirm a monitored organisational support email and feedback address |
| Graphics | Capture icon, feature graphic and screenshots from a release build using synthetic records and test numbers |
| App access | Supply review instructions, an authorised test account and working test SIP configuration through Console's reviewer access fields |

Complete content rating, target audience and ads answers with the app owner. Describe verified SMS/default Phone workflows in the listing and declarations if retained for Play.

## Privacy policy and Data Safety worksheet

Publish an organisation-approved SWUSIP privacy policy at a public, accessible web URL. Replace the upstream baresip privacy link in the app's About resources with the approved SWUSIP URL and use that URL in Play Console. Identify SWUSIP, the listing entity, the responsible operator, the privacy contact, purposes, recipient classes, retention, deletion procedures and safeguards. Describe optional permissions, who can access authorised customer data, and how to request correction or deletion. Verify whether app-account deletion requirements apply based on how users obtain accounts. [Google Play User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311)

| Data or operation | Verify before answering |
| --- | --- |
| SIP identity, numbers, call audio and signalling | Operator, PBX and carrier recipients, use, TLS and media encryption, recordings, logs and retention |
| SMS/MMS, attachments and contacts | Default-role scope, carrier and recipient flows, device storage and access, and any sharing exemptions |
| Customer names, phone numbers, identifiers and notes | On-device directory, PBX lookup or routing, who supplies records, any export destination and operator retention |
| App activation and diagnostics | Any off-device identifiers, entitlements, diagnostics, user-initiated logs and infrastructure that receives them |
| Encrypted backup and directory export | Where the picker can save files, including managed storage or cloud providers, and retention/deletion ownership |

For each off-device flow, confirm required versus optional collection, purpose, sharing or applicable exemption, ephemeral processing and encryption in transit. Treat local-only processing separately. Verify production PBX and carrier configurations before asserting encryption. Internal-only apps are exempt from the Play Data Safety section. Complete and review this worksheet before any broader track. [Google Play Data Safety guidance](https://support.google.com/googleplay/android-developer/answer/10787469)

## Pilot migration

1. Inventory each pilot device's package, version and signer. While the debug installation still works, inventory customer records, notes, SIP accounts, local call/message history and any remaining device-only data. Test an exact-signer pilot APK upgrade with `adb install -r` only on an authorised engineering device as needed. Stop on a signer mismatch, downgrade or policy refusal.
2. From the current app, create both an encrypted customer directory export and the app's separate password-protected SIP backup. Store them in approved storage separate from the app and keep passwords separately. The SIP archive has an explicit file list, including `accounts` and `config`. Reprovision any credentials or activation grants the restore does not recover. Android automatic backup is disabled.
3. Rehearse restoring on a separate test device with synthetic data. Validate the SIP account settings and registration, compare directory counts and representative fields, and verify calling. The current directory export omits interaction notes. Capture those through an approved workflow or ship and verify a portable notes migration before clearing any pilot that holds them. Inventory other data outside both backup formats and obtain owner acceptance for its disposition.
4. Play's app-signing certificate normally differs from the debug certificate. A differently signed build requires uninstall and fresh install. Gate each uninstall on verified backups, a tested restore, approved handling of device-only information and recorded agent/owner authorisation. Keep devices that cannot satisfy these checks on the existing pilot while the blocker is resolved.
5. After approved Play rollout, opt in, install from Play, restore SIP and directory data, validate record counts and registration, and test inbound/outbound calls. Keep encrypted backups under the organisation's retention policy until the migration is signed off.

## Register approximately 15 authorised agents

- Obtain the approved roster and each agent's exact Google account used in the Play Store. Keep the roster in restricted organisational storage.
- In Play Console under **Testing → Internal testing → Testers**, create and select a dedicated email list with the approved accounts. Set a monitored feedback channel. Internal testing supports up to 100 testers.
- After explicit approval to upload and roll out, share the opt-in link privately. Ask each agent to use the approved Google account, join the test and install from Play after their migration gate is cleared. Keep device installation safeguards enabled.
- Record opt-in, package/version, restore verification and test result for each agent. Test first with a small subset, then work through the rest of the roster. Remove access for departing agents and revoke institution-side entitlements as appropriate.
- Test incoming/outgoing SIP, audio and Bluetooth, locked-screen and background delivery, reboot, network changes, permissions denied or revoked, SMS/default dialer workflows where applicable, customer search and follow-up, backup/restore and an actual Play update. Use synthetic data for screenshots and redact diagnostic feedback. [Google Play internal testing](https://support.google.com/googleplay/android-developer/answer/9845334)

## Future Play updates

Increment the version code above all previously used codes and preserve the application ID. Confirm the registered upload key and rebuild with the same release checks. After approval, create an Internal testing release, upload the signed bundle and add release notes. Review Play's warnings, declarations and device compatibility before rollout. Testers update through Play using the enrolled account. Verify the upgrade from the prior Play build keeps local data and SIP configuration. If a release regresses, stop rollout where available and issue a corrected build with a higher version code. [Google Play release workflow](https://support.google.com/googleplay/android-developer/answer/9859348)
