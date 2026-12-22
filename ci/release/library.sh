# shellcheck shell=bash
#
# The libraries this repository releases, each at its own version. Sourced from the repository root
# by the release scripts; the one place that says what a library is made of.
#
# select_library NAME sets, for `areca`, `icons` or `viewmodel`:
#   library        its name
#   version_file   the file that states its version
#   changelog      its changelog
#   tag_prefix     what precedes the version in its tag and its release branch: `v`, `icons-v`
#   release_name   what precedes the version in titles: `v`, `icons v`
#   modules        the directories of the modules it publishes
#
# library_of_version_file FILE prints the name of the library whose version FILE states.
# library_of_branch BRANCH prints the name of the library a release branch releases.

libraries=(areca icons viewmodel)

select_library() {
  library="$1"
  case "$library" in
    areca)
      version_file=VERSION
      changelog=CHANGELOG.md
      tag_prefix=v
      release_name=v
      modules=()
      local build
      for build in ui/*/build.gradle.kts flow/*/build.gradle.kts; do
        modules+=("$(dirname "$build")")
      done
      ;;
    icons | viewmodel)
      version_file="standalone/$library/VERSION"
      changelog="standalone/$library/CHANGELOG.md"
      tag_prefix="$library-v"
      release_name="$library v"
      modules=("standalone/$library")
      ;;
    *)
      echo "The library must be one of ${libraries[*]}, not '$library'." >&2
      return 1
      ;;
  esac
}

library_of_version_file() {
  local name
  for name in "${libraries[@]}"; do
    if (select_library "$name" && [ "$version_file" = "$1" ]); then
      echo "$name"
      return
    fi
  done
  echo "$1 states no library's version." >&2
  return 1
}

library_of_branch() {
  local name
  for name in "${libraries[@]}"; do
    if (select_library "$name" && [[ "$1" =~ ^release/${tag_prefix}[0-9]+\.[0-9]+\.[0-9]+$ ]]); then
      echo "$name"
      return
    fi
  done
  echo "'$1' is not a release branch, such as release/v1.2.3 or release/icons-v1.2.3." >&2
  return 1
}

# The artifact a module publishes: its directory's name, which a flow module's group precedes.
artifact_of_module() {
  case "$1" in
    flow/*) echo "flow-${1#flow/}" ;;
    *) basename "$1" ;;
  esac
}
