# Verifying Luma

See the [offline privacy policy](PRIVACY.md) for data handling, deletion and contact information. GitHub issues are public. Keep personal information, credentials, logs and vulnerability details out of them.

For the first install, start at [Nikhil-4404/luma-launcher](https://github.com/Nikhil-4404/luma-launcher/releases). If the maintainer has not published a signed APK there, avoid copies on other sites. Public source, package names and icons can be reused. R8 shrinks and obfuscates the code. It cannot prevent someone building a modified copy.

The official Android package is `app.cineproj.luma`. The SHA-256 fingerprint of its original signing certificate is

```text
cc6bb1bedbe2e46e16cf22de0a0effe7097cc60a64c1a8ea69d637f30ed9d4bb
```

For v1.0.0, use PowerShell and Android SDK Build Tools on the computer holding the APK.

```powershell
apksigner.bat verify --verbose --print-certs .\Luma-1.0.0.apk
Get-FileHash .\Luma-1.0.0.apk -Algorithm SHA256
```

Require [successful signature verification](https://developer.android.com/tools/apksigner), one signer matching the fingerprint above, and the APK hash from the trusted release. Compare the certificate with your own trusted earlier copy when possible. The file hash changes with each build. Someone controlling an untrusted mirror can replace its checksum too. Keep Play Protect enabled. If Android rejects an update, keep the trusted installation and check the source and [signing identity](https://developer.android.com/studio/publish/app-signing).

## Maintainer checks

1. Review all changes to sources, scripts, rule files, [locks](https://docs.gradle.org/current/userguide/dependency_locking.html) and [verification metadata](https://docs.gradle.org/current/userguide/dependency_verification.html) on a trusted checkout. Keep unreviewed code away from the signing account. Build dependencies run with the build user's access. Independent builds use `.\build.ps1 -Personal`.
2. For dependency updates, generate new locks and SHA-256 metadata in an isolated checkout with `gradle.bat --write-locks --write-verification-metadata sha256 :app:testDebugUnitTest :app:assembleRelease`. Remove obsolete entries only after checking the resolved graph. Independently compare artifacts and metadata with Google Maven and Maven Central before accepting the changes. Verify tool archives against publisher information, including [Gradle checksums](https://gradle.org/release-checksums/). Setup verifies downloaded archives before extraction. It assumes previously installed local tools are trusted.
3. Run `.\tools\Check-Advisories.ps1`. This maintainer command sends Maven names and versions of JARs and AARs in the reviewed manifest to [OSV](https://google.github.io/osv.dev/post-v1-querybatch/). Review matches before proceeding. No result can rule out undisclosed flaws or cover the JDK, SDK and Gradle distribution themselves. Luma on the phone makes no advisory requests.
4. Keep `.local/signing` private. `.\tools\SigningBackup.ps1` creates or verifies a [Windows user-protected](https://learn.microsoft.com/en-us/dotnet/api/system.security.cryptography.dataprotectionscope) recovery file in `Recovery`. With the original Windows profile, `-Restore` restores missing files only and checks the official identity. Loss of this drive or Windows profile can also lose access to the backup. Maintain separate offline recovery under the owner's control. Never share keys, recovery files, passwords, internal logs or R8 mappings.
5. Update the Gradle version fields and independent expectations in `tools/ReleaseChecks.ps1` together. Review the final manifest, backup rules and executable entries against `tools/release-policy.txt`. Investigate every difference before approving any policy change. Run `.\build.ps1`, then `.\tools\Test-ReleaseChecks.ps1` and `.\tools\Verify-Release.ps1`. Keep the exact tested APK. Record clean installs, rejected test-key updates, real upgrades and retained Home and settings on Android 10 and 16. Use only disposable emulators for the test-key APK.

## Signing key recovery

Use a trusted Windows PowerShell 7.4 or later session in the project root. `.\tools\SigningBackup.ps1 -Portable` creates and verifies `Recovery\Luma-signing-v1.lumabackup`. It encrypts the original keystore and password together with [AES-GCM](https://learn.microsoft.com/en-us/dotnet/api/system.security.cryptography.aesgcm) and a separate random 256-bit recovery code. Existing archives are checked in place. Neither this command nor the app sends recovery data anywhere.

1. Run `.\tools\SigningBackup.ps1 -ShowRecoveryCode` privately. The window displays the code in eight groups. Store it separately from the archive. Anyone with both can sign an update. Never paste the code into chat or a terminal command.
2. Keep a protected offline copy of the archive when storage outside the project is available. Until then, a failed drive can destroy all copies. The local code file is protected by your Windows profile and cannot replace a separately saved code.
3. On a replacement machine, use a reviewed copy of these tools and JDK 21. Put the archive at the same relative path. Run `.\tools\SigningBackup.ps1 -Portable -Restore` and enter the saved code at the masked prompt. The restore verifies the archive, refuses conflicting files and checks the certificate. Run `.\tools\SigningBackup.ps1` to create a new same-profile backup.

## Publishing an approved release

Protect the GitHub account with strong two-factor authentication and limit publishing rights. Before publishing, confirm that secret scanning, [push protection](https://docs.github.com/en/code-security/concepts/secret-security/push-protection) and [immutable releases](https://docs.github.com/en/code-security/concepts/supply-chain-security/immutable-releases) remain enabled. The main branch rule prohibits deletion and force-pushes, including by administrators. Ordinary fast-forward pushes remain available.

After an authorized source push, run `.\tools\Verify-Release.ps1 -ForPublication` from the same checkout. It checks the approved bytes, certificate, release policy and source input digest, requires a clean tree with HEAD matching the version tag and remote main, and repeats the advisory check. It writes a verification record with the commit. It performs no upload. The maintainer supplies the record. It does not independently prove how the APK was built.

Create a draft at the reviewed tag. Attach only `Luma-1.0.0.apk`, `Luma-1.0.0.apk.sha256` and `Luma-1.0.0-verification.json`. Check the draft assets before publishing. Then [verify release integrity](https://docs.github.com/en/code-security/how-tos/secure-your-supply-chain/secure-your-dependencies/verify-release-integrity) and run `.\tools\Verify-Release.ps1 -Downloaded <path-to-downloaded-apk>` against the approved local copy. Stop distribution on any mismatch.
