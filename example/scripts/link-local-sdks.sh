#!/usr/bin/env bash
# Packages locally built Upshot SDKs so the example app can use them before they are published.
#
#   example/scripts/link-local-sdks.sh <android-sdk.aar> <Upshot.framework>
#
# Android: build the AAR in the androidsdk repo with `./gradlew :BrandKinesis:assembleDevDebug`
#          (BrandKinesis/build/outputs/aar/BrandKinesis-dev-debug-V2.0.0.aar).
# iOS:     build Upshot.framework for the simulator, e.g.
#          xcodebuild -project Upshot.xcodeproj -scheme Upshot -configuration Debug \
#            -sdk iphonesimulator -derivedDataPath /tmp/upshot-ios build
#
# Outputs (gitignored):
#   example/android/local-maven/com/brandkinesis/final/2.0/   -> com.brandkinesis:final:2.0
#   example/ios/LocalPods/Upshot.framework + Upshot.podspec   -> pod 'Upshot', :path => 'LocalPods'
set -euo pipefail

AAR="${1:?path to the Upshot Android SDK .aar}"
FRAMEWORK="${2:?path to Upshot.framework}"
EXAMPLE_DIR="$(cd "$(dirname "$0")/.." && pwd)"

# Android: a one-artifact local Maven repository.
MAVEN_DIR="$EXAMPLE_DIR/android/local-maven/com/brandkinesis/final/2.0"
mkdir -p "$MAVEN_DIR"
cp "$AAR" "$MAVEN_DIR/final-2.0.aar"
cat > "$MAVEN_DIR/final-2.0.pom" <<'POM'
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>com.brandkinesis</groupId>
  <artifactId>final</artifactId>
  <version>2.0</version>
  <packaging>aar</packaging>
  <dependencies>
    <dependency><groupId>com.google.android.gms</groupId><artifactId>play-services-location</artifactId><version>21.2.0</version><scope>runtime</scope></dependency>
    <dependency><groupId>androidx.appcompat</groupId><artifactId>appcompat</artifactId><version>1.0.0</version><scope>runtime</scope></dependency>
    <dependency><groupId>androidx.activity</groupId><artifactId>activity</artifactId><version>1.8.2</version><scope>runtime</scope></dependency>
    <dependency><groupId>androidx.recyclerview</groupId><artifactId>recyclerview</artifactId><version>1.0.0</version><scope>runtime</scope></dependency>
    <dependency><groupId>androidx.core</groupId><artifactId>core</artifactId><version>1.3.2</version><scope>runtime</scope></dependency>
    <dependency><groupId>androidx.cardview</groupId><artifactId>cardview</artifactId><version>1.0.0</version><scope>runtime</scope></dependency>
    <dependency><groupId>com.github.bumptech.glide</groupId><artifactId>glide</artifactId><version>4.9.0</version><scope>runtime</scope></dependency>
    <dependency><groupId>androidx.work</groupId><artifactId>work-runtime</artifactId><version>2.7.1</version><scope>runtime</scope></dependency>
    <dependency><groupId>androidx.localbroadcastmanager</groupId><artifactId>localbroadcastmanager</artifactId><version>1.0.0</version><scope>runtime</scope></dependency>
    <dependency><groupId>androidx.swiperefreshlayout</groupId><artifactId>swiperefreshlayout</artifactId><version>1.0.0</version><scope>runtime</scope></dependency>
    <dependency><groupId>androidx.constraintlayout</groupId><artifactId>constraintlayout</artifactId><version>2.1.4</version><scope>runtime</scope></dependency>
    <dependency><groupId>androidx.webkit</groupId><artifactId>webkit</artifactId><version>1.11.0</version><scope>runtime</scope></dependency>
    <dependency><groupId>com.google.android.play</groupId><artifactId>review</artifactId><version>2.0.2</version><scope>runtime</scope></dependency>
    <dependency><groupId>androidx.lifecycle</groupId><artifactId>lifecycle-process</artifactId><version>2.8.7</version><scope>runtime</scope></dependency>
  </dependencies>
</project>
POM
echo "Android SDK -> $MAVEN_DIR"

# iOS: a local pod named Upshot (version 1.7 satisfies the plugin's dependency).
PODS_DIR="$EXAMPLE_DIR/ios/LocalPods"
mkdir -p "$PODS_DIR"
rm -rf "$PODS_DIR/Upshot.framework"
cp -R "$FRAMEWORK" "$PODS_DIR/Upshot.framework"
cat > "$PODS_DIR/Upshot.podspec" <<'SPEC'
Pod::Spec.new do |s|
  s.name                = "Upshot"
  s.version             = "1.7"
  s.summary             = "Locally built Upshot iOS SDK (example app only)."
  s.homepage            = "https://upshot.ai"
  s.license             = { :type => "Proprietary" }
  s.author              = "Upshot"
  s.source              = { :path => "." }
  s.platform            = :ios, "13.4"
  s.vendored_frameworks = "Upshot.framework"
end
SPEC
echo "iOS SDK -> $PODS_DIR"
