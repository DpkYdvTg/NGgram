#!/usr/bin/env bash
# Runs the Gradle build for one APK:  :app:assembleLatest<Arm64|Arm32|X64><Debug|Release>
#
# Env: NGGRAM_FLAVOR (arm64 = arm64-v8a | arm32 = armeabi-v7a | x64 = x86_64), NGGRAM_BUILD_TYPE (debug|release)
#      NGGRAM_GRADLE_ARGS (optional extra arguments, split on spaces)
# The native part (WebRTC, tgcalls, ffmpeg, libvpx, ...) is built by Gradle itself; expect 35-80 min for the
# CMake part on a cold cache (see docs/nggram/telegram/CI.md). Release builds also download translations
# from translations.telegram.org (FetchLocalizedStringsTask), so they need network access.
set -euo pipefail
# shellcheck source=lib.sh
. "$(dirname "${BASH_SOURCE[0]}")/lib.sh"

require_env NGGRAM_FLAVOR NGGRAM_BUILD_TYPE
case "$NGGRAM_FLAVOR" in
  arm64) flavor=Arm64 ;;
  arm32) flavor=Arm32 ;;
  x64) flavor=X64 ;;
  *) die "NGGRAM_FLAVOR must be arm64, arm32 or x64, got: $NGGRAM_FLAVOR" ;;
esac
case "$NGGRAM_BUILD_TYPE" in
  debug) build_type=Debug ;;
  release) build_type=Release ;;
  *) die "NGGRAM_BUILD_TYPE must be debug or release, got: $NGGRAM_BUILD_TYPE" ;;
esac
task=":app:assembleLatest${flavor}${build_type}"

cd "$NGGRAM_ROOT"
[[ -f local.properties ]] || die "local.properties is missing (run write-local-properties.sh first)."
[[ -x gradlew ]] || chmod +x gradlew

extra=()
if [[ -n "${NGGRAM_GRADLE_ARGS:-}" ]]; then
  read -r -a extra <<< "$NGGRAM_GRADLE_ARGS"
fi

if command -v ccache > /dev/null 2>&1; then
  ccache --zero-stats > /dev/null || true
fi

log "Running ./gradlew $task"
start=$(date +%s)
./gradlew "$task" --stacktrace --console=plain ${extra[@]+"${extra[@]}"}
end=$(date +%s)

minutes=$(((end - start) / 60))
log "Gradle finished in $minutes min."
df -h / >&2 || true
summary "Gradle \`$task\`: $minutes min"
