# Releasing Phone Usage

Source and releases are public under the MIT license. The shared website is
https://usage.jerrylusato.com; it discovers published release packages automatically.

## Checks and versioning

Pull requests and pushes to `main` run unit tests, Android lint, and a debug build on
Ubuntu with Java 21, explicitly provisioned Android SDK 36, and Build Tools 36.1.0.
Actions are pinned to commit revisions, including Gradle wrapper validation. Dependabot maintains action dependencies.
Signing secrets are only used by the tag release workflow, never by pull requests.

Update `versionName` and increment `versionCode` in `app/build.gradle.kts`, start the changelog with
`## 1.2.0 (build 4)` using the new values and 1–1024 characters of plain text notes, and merge the verified change before tagging. The initial public version is
1.1.1 (build 3); earlier build numbers are not represented as invented release entries.

```sh
python3 scripts/release.py --validate-only
git tag v1.2.0
git push origin v1.2.0
```

Use the new version's tag for later releases. Tags must match the configured version.
Do not move published tags or replace released assets. A failed run before publication
can be rerun on the same tag. `workflow_dispatch` also supports rerunning a tag; selecting
a branch deliberately skips the release job. Existing published releases cause a rerun
to fail rather than overwrite downloads. Publish fixes as new versions/build codes.

## Signing credentials

Keep the existing Android signing key: replacing it prevents normal upgrades of installed
copies. Local release builds still read gitignored `keystore.properties` and the keystore.
A release build now fails when signing configuration is missing; it no longer silently
produces an unsigned package. CI accepts environment variables with the same values.

The `release` GitHub environment holds the signing secrets and requires approval from
`jerrylusato` before its job can start. Only `v*` tags may use this environment; branches
and pull requests cannot. The owner may approve their own release, but administrator
bypass is disabled. Review the tagged commit and workflow before approving a deployment.

Configure these encrypted environment secrets through `gh secret set --env release` or
GitHub Settings → Environments → release:

- `ANDROID_KEYSTORE_BASE64`: base64 of the existing keystore.
- `ANDROID_STORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.

The workflow restores the keystore under the runner's temporary directory with restricted
permissions and removes it in an always-run cleanup step. Keep a separate secure backup.
Never commit signing files or paste their contents into issues, logs, or release notes.
Review changes to release workflows carefully because they can access these secrets.

## Release outputs

The release reruns tests/lint, builds the signed APK, verifies its signing certificate,
checks the actual package version/application ID against Gradle metadata and the tag,
requires the v1.1.1 signing certificate fingerprint, and checks for both
`android.permission.INTERNET` and `android.permission.REQUEST_INSTALL_PACKAGES`.
These permissions are for the direct APK distribution channel. Exclude the self-updater
and use Play-managed updates if a Play build is introduced.

Published assets are `phone-usage-<version>.apk`, `SHA256SUMS`, and
`release-manifest.json` (version, build number, source commit, release notes, filenames, sizes, SHA-256).
GitHub issues a build provenance attestation for the APK. Verify downloaded assets with:

```sh
sha256sum -c SHA256SUMS
gh attestation verify phone-usage-1.2.0.apk --repo jerrylusato/phone-usage-tracker
```

## Update contract

GitHub Releases provide permanent download URLs. The website exposes stable releases through
`GET https://usage.jerrylusato.com/api/releases`. The app uses the phone entry only, ignores
builds at or below its version code and treats unavailable metadata as a failed check.
Deploy the updated website before publishing 1.2.0. Existing 1.1.1 users upgrade manually once.

The updater downloads from the expected versioned GitHub URL into private cache after user
approval. It verifies size, SHA-256, package ID, version, build and the current signing
certificate before granting the installer read access to the APK. Test upgrades over the
previous release, including declined permission, cancelled install and retained history.
Do not uninstall to fix a signature mismatch. Check the release key and ship a corrected build.

## Repository protections

`main` requires a pull request and a successful `android` check, including for administrators.
Force pushes and deletion are disabled. Workflow and signing configuration changes have
`jerrylusato` as code owner. A solo maintainer can merge their own verified pull request;
the separate release approval remains mandatory.
