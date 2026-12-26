#!/usr/bin/env bash

set -euo pipefail

# requirements on Fastlane documentation
export LC_ALL=en_US.UTF-8
export LANG=en_US.UTF-8

origin=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd) || exit

# Fastlane has its own bundle: jekyll (website) and fastlane pin conflicting terminal-table versions.
export BUNDLE_GEMFILE="${origin}/../fastlane/Gemfile"

# shellcheck disable=SC1091
. "${origin}/utils.sh"

# order is a "low-risk" priority
available_tracks=("internal" "alpha" "beta" "production")
default_track="${available_tracks[0]}"

# none: not sent to Fastlane; feature: 1, bugfix: 3, hotfix: 5 (Play's in-app update priority scale).
in_app_update_level=("none" "feature" "bugfix" "hotfix")
default_in_app_update_level="${in_app_update_level[0]}"

build_type="release"

check_track() {
  # shellcheck disable=SC2076
  if [[ ! " ${available_tracks[*]} " =~ " ${1} " ]]; then
    if [ -n "${2:-}" ]; then
      echo -e "${2}"
    fi
    local available_tracks_str="${available_tracks[*]}"
    # quick & dirty array join by ',' surrounded with quotes
    step_error "You must specify the track among: '${GREEN}${available_tracks_str// /${RESET}', '${GREEN}}${RESET}'"
  fi
}

check_in_app_level() {
  # shellcheck disable=SC2076
  if [[ ! " ${in_app_update_level[*]} " =~ " ${1} " ]]; then
    if [ -n "${2:-}" ]; then
      echo -e "${2}"
    fi
    local in_app_update_level_str="${in_app_update_level[*]}"
    # quick & dirty array join by ',' surrounded with quotes
    step_error "You must specify the in-app level among: '${GREEN}${in_app_update_level_str// /${RESET}', '${GREEN}}${RESET}'"
  fi
}

# aapt2 reads APKs, not AABs; bundletool dumps the bundle's manifest instead. Fall back to a
# pinned, cached jar so a fresh runner needs no global install (only java + curl).
if ! command -v bundletool &> /dev/null; then
  bundletool() {
    local bundletool_version="1.17.1"
    local bundletool_jar="${origin}/bundletool-all-${bundletool_version}.jar"
    if [ ! -f "${bundletool_jar}" ]; then
      curl -s -L -o "${bundletool_jar}" "https://github.com/google/bundletool/releases/download/${bundletool_version}/bundletool-all-${bundletool_version}.jar"
    fi
    java -jar "${bundletool_jar}" "${@}"
  }
fi

# none: not sent to Fastlane; feature: 1, bugfix: 3, hotfix: 5 (Play's in-app update priority scale).
in_app_update_priority_digit() {
  case "${1}" in
    feature) echo 1 ;;
    bugfix) echo 3 ;;
    hotfix) echo 5 ;;
    *) echo -1 ;;
  esac
}

publish_aab() {
  local aab="${1:-}"
  [ -f "${aab}" ] || step_error "No App Bundle (AAB) found '${YELLOW}${aab}${RESET}'"

  local track="${2:-"${default_track}"}"
  check_track "${track}" "Invalid track '${YELLOW}${track}${RESET}'"

  local update_level="${3:-"${default_in_app_update_level}"}"
  check_in_app_level "${update_level}"

  metadata_path="${origin}/../fastlane/metadata/store"

  # The bundle manifest is the single source for the identity we publish: it already carries the
  # applicationId and the CI-driven versionCode, so nothing is recomputed here.
  step "Reading App Bundle (using ${YELLOW}bundletool${RESET} $(bundletool version))"
  local manifest_file
  manifest_file=$(mktemp)
  trap 'rm -f "${manifest_file}"' RETURN
  bundletool dump manifest --bundle="${aab}" > "${manifest_file}"

  app_package=$(xmllint --xpath 'string(//manifest/@*[local-name()="package"])' "${manifest_file}")
  version_name=$(xmllint --xpath 'string(//manifest/@*[local-name()="versionName"])' "${manifest_file}")
  version_code=$(xmllint --xpath 'string(//manifest/@*[local-name()="versionCode"])' "${manifest_file}")
  step_done

  step "Publishing '${YELLOW}${aab##"${origin}/../"}${RESET}' (${BLUE_BOLD}${app_package}${RESET} '${MAGENTA_BOLD}${version_name}${RESET}' #${GREEN_BOLD}${version_code}${RESET}) to '${MAGENTA}${track}${RESET}' track"

  local update_level_digit
  update_level_digit=$(in_app_update_priority_digit "${update_level}")

  supply_args=(
    --package_name "${app_package}"
    --track "${track}"
    --metadata_path "${metadata_path}"
  )

  if [ "${update_level_digit}" -ge 0 ]; then
    supply_args+=(--in_app_update_priority "${update_level_digit}")
  fi

  if [ "${upload_binary}" = true ]; then
    supply_args+=(--aab "${aab}")
  else
    supply_args+=(
      --skip_upload_aab true
      --skip_upload_changelogs true
    )
  fi

  if [ "${upload_store_assets}" = false ]; then
    supply_args+=(
      --skip_upload_metadata true
      --skip_upload_images true
      --skip_upload_screenshots true
    )
  fi

  bundle exec fastlane supply "${supply_args[@]}"

  step_done
}

# assisted mode when called on dev machine with fzf installed
if [ $# -eq 0 ] && [ -z "${CI:-}" ] && command -v fzf &> /dev/null; then
  echo -e "🚀 Play Store publish\n"

  track=$(printf "%s\n" "${available_tracks[@]}" \
            | fzf --prompt "Choose the track to use" \
                  --height ~7 \
                  --layout=reverse-list \
                  || true)
  check_track "${track}"

  upload_binary=$(ask_yn_choice "${MAGENTA_BOLD}Publish App Bundle (AAB) (including associated changelog)?${RESET}")
  upload_store_assets=$(ask_yn_choice "${MAGENTA_BOLD}Publish Store assets (descriptions, images & screenshots)?${RESET}")

  update_level=$(printf "%s\n" "${in_app_update_level[@]}" \
            | fzf --prompt "Choose the in-app update priority: " \
                  --height ~6 \
                  --layout=reverse-list \
                  || true)
  check_in_app_level "${update_level}"
else
  track="${1:-"${default_track}"}"
  check_track "${track}"

  upload_binary="${2:-false}"
  upload_store_assets="${3:-false}"

  update_level="${4:-"${default_in_app_update_level}"}"
  check_in_app_level "${update_level}"
fi

# The priority is a property of the release being uploaded: without a binary there is no release to carry it.
if [ "${update_level}" != "${default_in_app_update_level}" ] && [ "${upload_binary}" != true ]; then
  step_error "In-app update level '${YELLOW}${update_level}${RESET}' needs the App Bundle (AAB) to be published: the priority is set on the uploaded release"
fi

aab="${origin}/../h2go-app/build/outputs/bundle/${build_type}/h2go-app-${build_type}.aab"

if [ -z "${CI:-}" ] && [ "${upload_binary}" = true ]; then
  warn "Publishing from a dev machine: this AAB carries the default 'versionCode' 1 (the published"
  warn "one is CI's, computed from its run counter and passed via -Pci.version.code). Prefer the workflow."
  if [ -f "${aab}" ]; then
    info "${aab##"${origin}/../"} last modification date: ${GREEN}$(date -r "${aab}")${RESET}"
  else
    warn "No AAB at ${aab##"${origin}/../"} — build it first: ./gradlew :h2go-app:bundleRelease"
  fi
fi

if [ "${upload_binary}" = false ] && [ "${upload_store_assets}" = false ]; then
  warn "Neither binary nor assets will be published"
fi

cd "${origin}/.."

step "Validating Play Store service-account key"
bundle exec fastlane run validate_play_store_json_key
step_done

"${origin}/check_playstore_requirements.sh"

publish_aab "${aab}" "${track}" "${update_level}"
