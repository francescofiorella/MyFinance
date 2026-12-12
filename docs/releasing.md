# Releasing

A release is one command. Once CI has passed on the commit, the [Release workflow](../.github/workflows/release.yml) computes the version and the release notes from the commits since the last release, generates the baseline profile on an emulator, commits it with the new version and the updated changelog as "chore(release): X.Y.Z" on `main`, tags that commit `vX.Y.Z`, builds the signed APK, publishes the GitHub Release and posts it to Telegram.

```
git push                                        # GitHub's main must have everything you want to ship
gh workflow run release.yml
gh run watch                                    # pick the run; shows each step live
git pull                                        # brings back the "chore(release): X.Y.Z" commit and the tag
```

Don't edit the version by hand: the workflow computes it, writes it to `app/version.properties`, and `app/build.gradle.kts` derives the version code from it.

## What the workflow does

| Job | What it does | Typical time |
| --- | --- | --- |
| Check the version | Computes the version and writes the release notes from the commits since the last release tag. Fails if there are no such commits or any of them isn't a conventional commit (they are listed), if the run isn't on `main`, or if the version isn't `MAJOR.MINOR.PATCH`, newer than the last release tag and not tagged yet | under a minute |
| Wait for CI | Fails unless the CI run of the same commit (lint, JVM and screenshot tests, device tests) passed; waits for it while it's still running, so a release can be started right after the push | seconds, or until CI finishes |
| Generate the baseline profile | Runs `BaselineProfileGenerator` on an API 36 emulator, signed in with the test account, and checks that both profile files came out with `startup-prof.txt` smaller than `baseline-prof.txt` | 20–40 minutes |
| Build and publish | Commits the version, the profile and the changelog with the notes under `## X.Y.Z` as `chore(release): X.Y.Z`, tags the commit, builds and verifies the signed APK, pushes commit and tag together, then creates the GitHub Release | about 10 minutes |
| Post to Telegram | Sends one message: the APK as a file, with the notes and a link to the GitHub Release as its caption | under a minute |

Nothing is pushed or published until the APK is built and signed, and the commit and tag are pushed in one atomic step: if `main` moved since the run started, neither lands.

**Release notes** come from the same commits, as configured in [cliff.toml](../cliff.toml), so write commit subjects as you'd like users to read them. Following the usual practice for changelogs, only what users notice is listed, in this order: Breaking changes (the `BREAKING CHANGE:` footer if there is one, otherwise the subject), Features (`feat`), Bug fixes (`fix`) and Performance (`perf`); `refactor`, `test`, `ci`, `docs`, `build`, `chore` and `style` commits are left out. Each entry is the subject without type and scope, capitalised, oldest first. A release with none of the listed types says "Maintenance and internal improvements". The notes appear in three places:

- **GitHub Release:** "MyFinance X.Y.Z" with the APK, the notes rendered as Markdown and a "Full changelog" link comparing with the previous release.
- **Telegram:** the APK as a file, captioned with the notes in Telegram's HTML: bold headings, `•` entries and a link to the GitHub Release. A caption holds 1024 characters: entries that don't fit are dropped from the end, the last one shown ends with "…", and the link is always there.
- **CHANGELOG.md:** the release commit adds them on top under `## X.Y.Z`. The file is written only by the workflow.

To preview the version and the notes, start a dry run (below): the `release-notes` artifact of the run holds `notes.md`, `release.md` (the GitHub body) and `telegram.html` (the caption).

**Version rules:** the version follows [SemVer](https://semver.org) and comes from the [Conventional Commits](https://www.conventionalcommits.org) since the last release tag `vX.Y.Z`, as configured in [cliff.toml](../cliff.toml): a breaking change (`feat!:`, `fix!:`, … or a `BREAKING CHANGE:` footer) bumps MAJOR, otherwise any `feat` bumps MINOR, otherwise PATCH (5.2.8 → 6.0.0, 5.3.0 or 5.2.9). Merge commits and the release commits themselves don't count. MINOR and PATCH stay below 1000. The version code is MAJOR × 1,000,000 + MINOR × 1,000 + PATCH (5.2.0 → 5002000).

## Trying it without publishing

```
gh workflow run release.yml -f dry_run=true
```

A dry run does everything except touch `main` and Telegram: with 5.2.0 as the computed version, the commit goes to the branch `release-dry/5.2.0`, the tag is `v5.2.0-dry.<run number>` and the release is a pre-release. Dry-run tags never count as the last release. Delete it afterwards:

```
gh release delete v5.2.0-dry.<run number> --cleanup-tag --yes
git push origin --delete release-dry/5.2.0
```

## When a run fails

| Where it failed | What's already done | What to do |
| --- | --- | --- |
| Wait for CI | Nothing | Fix what CI reported, push, and run the same command again; for a flaky test, `gh run rerun <CI run id> --failed`, then start the release again |
| Check the version, Generate the baseline profile, or Build and publish before the push | Nothing | Read the error, fix it, run the same command again |
| Build and publish after the push, or Post to Telegram | Commit and tag are on GitHub | `gh run rerun <run id> --failed` re-runs only what failed |
| You want to see why | — | `gh run view <run id> --log-failed`; the generator's reports are in the run's `baseline-profile-reports` artifact |
| A release went out wrong | Release, tag, commit | `gh release delete vX.Y.Z --yes`, keeping the tag so the next computed version goes past it; push a `fix:` commit and release again; never reuse a version |

The profile generation is described step by step, with its failure messages, in [baselineProfile/README.md](../baselineProfile/README.md).

## Secrets

The workflow reads eight repository secrets, set with `gh secret set <NAME>`:

| Secret | What it is |
| --- | --- |
| `KEYSTORE_BASE64` | The release keystore (`.jks`), base64-encoded |
| `KEYSTORE_PASSWORD` | The keystore's password |
| `KEY_ALIAS` | The alias of the signing key in the keystore |
| `KEY_PASSWORD` | The signing key's password |
| `BP_EMAIL` | Email of the test account the profile generator signs in with |
| `BP_PASSWORD` | That account's password |
| `TELEGRAM_BOT_TOKEN` | The token @BotFather gave the bot, which is an admin of the channel |
| `TELEGRAM_CHAT_ID` | The channel id (`-100…`, or `@channel` for a public channel) |

The release keystore must be the key the published app is signed with, or users can't update over their installed version. Keep a copy of it and its passwords off this PC.

## Building a signed release locally

`app/build.gradle.kts` signs release builds only when the key comes from the environment; without it, `assembleRelease` produces an unsigned APK as before. In PowerShell:

```
$env:RELEASE_KEYSTORE_FILE = "C:\path\to\release.jks"
$env:RELEASE_KEYSTORE_PASSWORD = "…"
$env:RELEASE_KEY_ALIAS = "…"
$env:RELEASE_KEY_PASSWORD = "…"
.\gradlew :app:assembleRelease
```
