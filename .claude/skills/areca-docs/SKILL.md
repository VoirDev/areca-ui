---
name: areca-docs
description: Keeping Areca's documentation true — which file describes what, what to update with each kind of change, how to check shipped Agent Skills, READMEs and docs against the source, how the skills in skills/ are structured, the changelog, and writing style. Use when a change alters public API, behaviour, a default or a token, when editing README files, docs/, skills/, CHANGELOG.md, TODO.md, KDoc or a contributor skill, and when reviewing a pull request for missing documentation.
---

# Areca's documentation

A change and its documentation land in the same pull request. Users copy what the docs say, and
coding agents in other repositories write exactly what the shipped skills say: a renamed parameter
left in a skill becomes code that does not compile.

## Who reads what

| Place | Reader | Holds |
| --- | --- | --- |
| KDoc | Everyone, in the IDE | The contract of one declaration |
| Module `README.md` | People using the module | What it is for, and usage of every component |
| `docs/` | People using Areca | Guides by topic, the component catalogue, recipes |
| `skills/` | Agents in **other** repositories | Rules, component choice, signatures, recipes. Ships as the `areca` plugin |
| `CONTRIBUTING.md`, `docs/maintainers/` | Contributors, maintainers | Building, contracts, architecture, releases |
| `.claude/skills/` | Agents in **this** repository | How to design, write and document Areca. Never ships as a plugin skill |
| `CHANGELOG.md`, one per library | People updating | What changed and what to do about it |
| `TODO.md` | Contributors | Open work |

State a rule once, in the place its reader looks, and link to it from elsewhere. `skills/` is the
exception: it ships alone, so it repeats what an app needs and never depends on a file outside it.

## What to update

| You changed | Update |
| --- | --- |
| A new foundation component | KDoc, `ui/foundation/README.md`, `docs/components.md`, the skill's component table and `reference/signatures.md`, changelog, playground page |
| A new component in another module | KDoc, the module's README, the skill's `reference/<module>.md`, changelog, playground page |
| A parameter, preset or default | KDoc, README, the skill's reference file, every example that uses it, changelog |
| A token or a surface role | `docs/theme.md`, the skill's `reference/theme.md`, changelog |
| The component model | `docs/customising.md`, the skill's rules, `areca-component` |
| A built-in word | `docs/localisation.md`, the module's README |
| Semantics, focus or touch target | `docs/accessibility.md`, KDoc |
| A new module | Its README, the `README.md` and `docs/README.md` tables, `docs/maintainers/architecture.md`, the skill's `reference/modules.md`, the module list in `ci/check-docs-coverage` |
| A deprecation or removal | KDoc, changelog, and every example moved to the replacement |
| `standalone/viewmodel` | Its README and `skills/areca-viewmodel-v1/` |
| A fix that restores documented behaviour | Changelog |

*Example:* `Button` gains a parameter: KDoc, `ui/foundation/README.md`, `reference/signatures.md`,
and an entry under `Added`.

## Check against the source

`./ci/check-docs-coverage` proves only that a component's name appears. It does not notice a wrong
parameter, default or package, so check those by hand in every pull request that changes API:

1. List what changed from the diff of the `api/` dumps and of the `public` declarations.
2. Search for each name, old and new, in everything that ships:

   ```bash
   git grep -n -w 'ChipSize' -- skills docs '*.md'
   ```

3. Compare every hit with the declaration: name, package, parameter names and order, defaults,
   nullability, and what the prose says it does. The dumps hold no parameter names or default
   values, so read the Kotlin source.
4. Fix each hit that is no longer true, including recipes and anti-pattern tables.

Never write a signature from memory. If a sentence cannot be confirmed in the source, remove it.

## The shipped skills

`skills/areca-ui-v1` and `skills/areca-viewmodel-v1` are a product with users of their own.

- **`SKILL.md` holds what every task needs:** the rules, the table that picks a component, and the
  index of reference files. A new component adds one row to that table.
- **`reference/` holds the rest:** signatures, module guides, recipes. Each file starts by saying
  when to open it, and `SKILL.md` lists it with the same condition.
- Write a rule as an instruction with its reason and, where the mistake is easy, a wrong and a right
  example. A rule only explains what an agent would get wrong without it.
- Write for an app, not for this repository: public API only, no build tasks or internals.
- One term for one thing, the same as in KDoc and `docs/`.
- Never rename a skill or remove a reference file without agreeing it first: installs refer to them.
- The `description` in the frontmatter decides when an agent loads the skill. Change it when the
  scope changes, such as a new module.
- Edit in `skills/` only; `.agents/skills/` and `.claude/skills/` hold symlinks. Never change
  `version` in `.claude-plugin/plugin.json`; the release workflows do.

After a larger edit, give an agent a small screen to build with only the skill at hand, and compile
the result. What it gets wrong is what the skill does not say clearly.

## The contributor skills

`areca-design`, `areca-component` and `areca-docs` live in `.claude/skills/`, with symlinks in
`.agents/skills/`. Update them when a rule they state changes. Keep each under 200 lines, link to
`docs/` instead of copying it, and keep them out of `skills/`, which would ship them to users.

## Changelog

Every change a user can notice adds an entry under `## Unreleased` in the same pull request, in the
changelog of its library: `CHANGELOG.md` for `ui/` and `flow/`, `standalone/<module>/CHANGELOG.md`
for `icons` and `viewmodel`. The release gives the section its version and date and copies it to the
GitHub Release, so write for someone deciding whether to update.

- Sections, in this order: `Migrating`, `Added`, `Changed`, `Fixed`, `Deprecated`, `Removed`.
- An entry is one or two sentences: the declaration in bold, its module, what it does for the user,
  and a link to the README section that explains it. Parameters, locals and behaviour in detail
  belong in that README.

  ```markdown
  - **`SuggestionField`** (foundation): a text field that suggests recent and matching values, and
    still accepts any typed text. [Usage](ui/foundation/README.md#fields)
  ```

- A fix says what the user saw go wrong, not how the code was mended.
- Whatever may need a change in an app — a removal, a different `Default`, a binary break — has an
  entry under `Migrating` with the old and the new code. A changed look says how to keep the old one.
- One change, one entry: do not repeat a `Migrating` entry in another section.
- Internal changes, tests and playground pages have no entry.

## TODO.md

Open work, one item each: what is wrong, why it matters, where. Delete an item in the pull request
that ships it. Work found but not done goes here, not into a comment in the code.

## Writing

- English, present tense, short sentences, an example early. Describe Areca as it is: no "now",
  "previously" or "will". Only the changelog and `docs/migration.md` speak of versions.
- Say what to do, then why. Reasoning about the repository belongs in `architecture.md` or KDoc, not
  in usage docs.
- Examples compile, use the current API, and hold realistic, neutral content: an order, an article,
  a workspace. No `foo`, no lorem ipsum.
- Never name a private project, an app that uses Areca, a customer or an internal document in code,
  docs, examples, tests or commits.
- Never commit plans, audits, reports or progress notes.
- Screenshots come from the playground: `./gradlew :playground:renderDocImages`. Render them again
  when the look they show changes.

## Checklist

- [ ] Every row of "What to update" that matches the change was done.
- [ ] Each changed name was searched in `skills/`, `docs/` and the READMEs, and each hit compared
      with the source.
- [ ] `SKILL.md` grew by a table row or a rule; details went to `reference/`.
- [ ] The changelog has the entry, and `Migrating` where an app must act.
- [ ] Relative links resolve; no private name appears; finished `TODO.md` items are gone.
- [ ] `./ci/check-docs-coverage` passes.
