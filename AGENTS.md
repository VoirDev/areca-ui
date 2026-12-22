# Repository Instructions

Areca is a public Compose Multiplatform design system. Its users are apps you cannot see: every
public name, default and document is a promise to them.

## Before changing code

- Read [CONTRIBUTING.md](CONTRIBUTING.md) for how a change is agreed, building, verification, API
  dumps, docs coverage and the contract each part of the tree follows, and
  [docs/maintainers/architecture.md](docs/maintainers/architecture.md) for the repository layout and
  namespaces. Releasing is [docs/maintainers/releasing.md](docs/maintainers/releasing.md).
- Read [TODO.md](TODO.md): the work may already be described there.
- Ask before deciding anything a user of Areca would see: a public name, a default, a look, a new
  component, module or dependency, a removal. Decide internal details yourself and list them.
- Do what was agreed and no more. Other problems you find go to `TODO.md`.
- Run `./ci/verify` before proposing a change; CI runs exactly it.
- Push, or open a pull request, only when asked.

## Stage

**Released.** Apps depend on the published modules, so public API is deprecated in one minor release
and removed in the next minor release at the earliest (`areca-component`), and a released look
changes only as `areca-design` describes.

## Skills

Load the skill that fits the work; most changes to a component need all three contributor skills.

| Skill | Applies to | Lives in |
| --- | --- | --- |
| `areca-design` | Deciding whether Areca needs something, and how it looks | `.claude/skills/` |
| `areca-component` | Kotlin code: component model, public API, tests, playground pages | `.claude/skills/` |
| `areca-docs` | READMEs, `docs/`, the shipped skills, the changelog | `.claude/skills/` |
| `areca-ui-v1` | Showcase and screen pages under `playground/`, which build UI from the published modules as an app does; apply it with `playground/SHOWCASES.md` | `skills/` |
| `areca-viewmodel-v1` | Code that consumes `dev.voir.areca:viewmodel`. Nothing in this repository does; the skill describes how apps use `standalone/viewmodel` | `skills/` |

- `skills/` ships to users as the `areca` Claude Code plugin; `.claude/skills/` is for work in this
  repository and never goes there. Each folder is edited where it lives: `.agents/skills/` holds
  symlinks to all five, and `.claude/skills/` symlinks to the two shipped ones.
- `.claude/settings.json` enables two plugins: `context7` for current library documentation, and
  `frontend-design` for exploring a visual direction. Areca's skills win over both.

## Keeping the Areca skills current

- A change to a published module's public API or behaviour updates the affected files in `skills/`,
  the module's README and, for a foundation component, `docs/components.md` in the same change.
  `areca-docs` has the full table and how to check the text against the source.
- `ui/foundation/AGENTS.md` is only a pointer to the `areca-ui-v1` skill; never add API detail to
  it.
- `./ci/check-docs-coverage`, run by `./ci/verify`, fails when a public composable is not named in
  its module's README, in `skills/areca-ui-v1/` or, for foundation, in `docs/components.md`.
- `.claude-plugin/plugin.json` has its own `version`, separate from every `VERSION`. Every library release
  raises it (Prepare Release); a skills-only release raises it alone (Prepare Skills Release). Only
  those two workflows change it, and installs update only when it changes.
