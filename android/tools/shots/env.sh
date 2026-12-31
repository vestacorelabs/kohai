#!/usr/bin/env bash
# Paths for the shot tools. Override any of them in the environment.
HERE="$(cd "$(dirname "$0")" && pwd)"
: "${KOHAI_APP:=$(cd "$HERE/../.." && pwd)}"        # the android folder of the repository
: "${KOHAI_WORK:=/tmp/kohai-shots}"                  # scratch: the shot project, the pictures, the logs
: "${ANDROID_SDK:=${ANDROID_HOME:-$HOME/Android/Sdk}}"
export KOHAI_APP KOHAI_WORK ANDROID_SDK
mkdir -p "$KOHAI_WORK/shots"
# Maven Central through Google's mirror (Central answers 429 behind some proxies)
if [ ! -f "$KOHAI_WORK/mirror.gradle" ]; then cat > "$KOHAI_WORK/mirror.gradle" <<'G'
def M = "https://maven-central.storage-download.googleapis.com/maven2/"
def swap = { repos -> repos.all { r -> if (r instanceof MavenArtifactRepository && r.url.toString().contains("repo.maven.apache.org")) r.url = uri(M) } }
settingsEvaluated { s ->
    swap(s.pluginManagement.repositories)
    swap(s.dependencyResolutionManagement.repositories)
}
allprojects { swap(buildscript.repositories); swap(repositories) }
G
fi
