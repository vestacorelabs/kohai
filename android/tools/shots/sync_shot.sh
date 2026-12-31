#!/bin/sh
# Copies the app into the scratch shot project and adds the test harness (Shots.kt, Flow.kt and their libraries).
set -e
. "$(dirname "$0")/env.sh"
R="$KOHAI_APP"; S="$KOHAI_WORK/shotapp"
mkdir -p "$S/app/src/test/java/labs/vestacore/kohai"
cp -r "$R/build.gradle.kts" "$R/settings.gradle.kts" "$R/gradle.properties" "$R/gradle" "$S/"; cp "$R/app/proguard-rules.pro" "$S/app/"
rm -rf "$S/app/src/main"; cp -r "$R/app/src/main" "$S/app/src/"
cp "$HERE/Shots.kt" "$HERE/Flow.kt" "$HERE/CheckTable.kt" "$HERE/StartTest.kt" "$HERE/TagTest.kt" "$HERE/KeyboardTest.kt" "$HERE/Crawl.kt" "$HERE/TwinTest.kt" "$HERE/LearnTest.kt" "$S/app/src/test/java/labs/vestacore/kohai/"
echo "sdk.dir=$ANDROID_SDK" > "$S/local.properties"
python3 - "$R/app/build.gradle.kts" "$S/app/build.gradle.kts" "$KOHAI_WORK/shots" <<'PY'
import sys
src=open(sys.argv[1]).read()
src=src.replace('    packaging {', '    testOptions { unitTests.isIncludeAndroidResources = true; unitTests.all { it.systemProperty("roborazzi.test.record", "true"); it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2"); it.systemProperty("robolectric.dependency.repo.id", "gmirror"); it.systemProperty("shotsDir", "%s"); it.systemProperty("robolectric.conscryptMode", "OFF"); it.maxHeapSize = "3g"; listOf("shotsLang","shotsLooks","shotsOnly","shotsServer","shotsUser","shotsEnd","shotsTap","shotsPass","shotsPub","checkTexts","checkOut").forEach { p -> (project.findProperty(p) as String?)?.let { v -> it.systemProperty(p, v) } } } }\n    packaging {' % sys.argv[3])
src=src.rstrip()[:-1] + '''    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.32.2")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.32.2")
}
'''
open(sys.argv[2],'w').write(src)
PY
