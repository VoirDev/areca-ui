# Releasing

Four things are released from this repository, each on its own schedule:

| Release | Holds | Version |
| --- | --- | --- |
| `areca` | Every module of `ui/` and `flow/`, at one version | `VERSION` |
| `icons` | `dev.voir.areca:icons` | `standalone/icons/VERSION` |
| `viewmodel` | `dev.voir.areca:viewmodel` | `standalone/viewmodel/VERSION` |
| Skills | The Agent Skills, as the `areca` Claude Code plugin | `version` in `.claude-plugin/plugin.json` |

## Versions

A `VERSION` file holds the version its library builds as — the last release, `X.Y.Z` — and local
builds (`publishToMavenLocal` included) publish as it; `-PreleaseVersion=X.Y.Z` overrides every
version for one build. Only releases change these files; each keeps the released version until the
library's next release.

Choose the kind of release from what `Unreleased` in the library's changelog holds —
`CHANGELOG.md` for `areca`, the one beside the module for `icons` and `viewmodel`:

| Release | May hold |
| --- | --- |
| `patch` | Fixes that keep the public API and documented behaviour |
| `minor` | New API; a change that breaks binaries but not source; a changed default or look; deprecations; removal of API deprecated in an earlier minor release |
| `major` | A change too large for deprecation to carry, such as renamed artifacts or packages |

The `version` of `.claude-plugin/plugin.json` is the skills' own. Installs update only when it
changes, so:

- every library release, `icons` and `viewmodel` included, raises it by the same kind — a `minor`
  library release raises the plugin's minor number — so new library behaviour always reaches the
  skills;
- a skills-only release raises it alone.

`check` fails when the plugin version is not `MAJOR.MINOR.PATCH`. Only the two release workflows
below change it.

Every library is built with the JDK 21 toolchain and published as Java 17 bytecode, for JVM and
Android alike.

## Library release

1. **Prepare Release** (manual, from `main`) asks which library to release — `areca`, `icons` or
   `viewmodel` — and the kind of release. It sets that library's `VERSION` file to the next release,
   gives its `Unreleased` changes that version and today's date (`ci/release/changelog`), raises the
   plugin version by the same kind (`ci/release/bump-plugin-version`), and opens the release pull
   request (`ci/release/prepare-version`, `ci/release/validate-changes`,
   `ci/release/create-pull-request`). The `patch`, `minor` or `major` bump gives the lowest release
   of that kind above the current version: from `1.2.3` they give `1.2.4`, `1.3.0` and `2.0.0`; from
   `1.2.3-SNAPSHOT`, `1.2.3`, `1.3.0` and `2.0.0`. Its optional `version` input sets an exact
   `X.Y.Z` instead, which must be greater than the current one, a release counting as greater than
   its own `-SNAPSHOT`. A version already tagged is rejected,
   and so is a library with nothing under `Unreleased`.
2. On that pull request, Verify runs `ci/verify` (never skipped there) and, at the same time,
   **Build release artifacts** runs `ci/release/build-artifacts` on macOS: it stages the
   publications of the released library alone in `build/release-staging`, checks coordinates and
   files, resolves the result as a Java 17 consumer (`ci/release/consumer`), and keeps it as the
   run's `release-artifacts`.
3. Merging starts **Publish Release**; no further approval is asked. It uploads the kept files
   unchanged to this repository's GitHub Packages Maven registry
   (`ci/release/publish-github-packages`), several components at a time and without checksum files,
   which the registry computes itself; then it tags the release and creates the GitHub Release from
   the changelog. A request that fails is retried. A failed run is re-run; it never
   rebuilds, and a rerun uploads only the files the registry does not yet serve.

| Library | Branch | Pull request | Tag |
| --- | --- | --- | --- |
| `areca` | `release/v1.4.0` | Release v1.4.0 | `v1.4.0` |
| `icons` | `release/icons-v1.3.2` | Release icons v1.3.2 | `icons-v1.3.2` |
| `viewmodel` | `release/viewmodel-v1.3.2` | Release viewmodel v1.3.2 | `viewmodel-v1.3.2` |

What a library is made of is stated once, in `ci/release/library.sh`. Prepare one release at a time:
every one raises the plugin version, so the second of two open release pull requests conflicts with
the first once that merges. Close it, delete its branch and prepare it again.

## Which versions stay published

GitHub Packages keeps the last patch of each minor version. The last job of Publish Release,
**Delete replaced patches**, runs `ci/release/prune-packages`: releasing `1.4.2` deletes `1.4.1` and
`1.4.0` from every package of the released library, its platform variants included, and leaves
`1.3.1`. Tags, GitHub Releases and the changelog keep every version.

The job runs after the release is complete, so when it fails the release stands and the job alone is
re-run. An app on a deleted patch no longer resolves it and moves to the last patch of that minor.
GitHub can restore a deleted version for 30 days.

To see what a release replaces without deleting anything, with a classic token that has
`read:packages` in `GITHUB_TOKEN`:

```bash
GITHUB_REPOSITORY=VoirDev/areca-ui ./ci/release/prune-packages --dry-run release-artifacts 1.4.2
```

`release-artifacts` is what `ci/release/build-artifacts` left, or a Verify run's artifact of that
name.

## Snapshots

Only a release is ever built for publication: `build-artifacts`, `check-staging` and `detect`
reject a `-SNAPSHOT` version.

## Skills release

**Prepare Skills Release** (manual, from `main`, a `patch`, `minor` or `major` bump) raises the
plugin version alone and opens the `Release skills vX.Y.Z` pull request from
`skills-release/vX.Y.Z` (`ci/skills-release/prepare-version`, `ci/skills-release/validate-changes`,
`ci/skills-release/create-pull-request`). Merging it is the release; no library is built or
published.

After either release merges, an install updates with:

```bash
claude plugin marketplace update areca-ui
```

```bash
claude plugin update areca@areca-ui --scope user
```

## Repository settings

`main` requires the `Build and check whole repository` and `Build release artifacts` checks on an
up-to-date branch. Prepare Release uses the `RELEASE_BOT_TOKEN` secret and the `RELEASE_BOT_NAME`
and `RELEASE_BOT_EMAIL` variables. Publication needs no secret: the publishing job's own
`GITHUB_TOKEN` holds `packages: write`. That job runs in the `release` environment, which has no
protection rules; adding required reviewers to it makes every publication wait for their approval.
