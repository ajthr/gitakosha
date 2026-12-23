#!/usr/bin/env bash
set -euo pipefail

input_apk=${1:?Pass the unsigned Android APK}
output_dir=${2:?Pass the output directory}
: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK path}"
: "${VERSION_CODE:?Set the expected Android version code}"
: "${VERSION_NAME:?Set the expected Android version name}"
: "${ANDROID_KEYSTORE_BASE64:?Configure the Android release keystore}"
: "${ANDROID_KEYSTORE_PASSWORD:?Configure the Android release keystore password}"
: "${ANDROID_KEY_ALIAS:?Configure the Android release key alias}"
: "${ANDROID_KEY_PASSWORD:?Configure the Android release key password}"

tools="$ANDROID_HOME/build-tools/35.0.0"
package_id=org.gitakosha.android
manifest=$("$tools/aapt" dump badging "$input_apk")
expected="package: name='$package_id' versionCode='$VERSION_CODE' versionName='$VERSION_NAME'"
[[ "$manifest" == "$expected"* ]] || { echo 'Unexpected APK application ID or version.' >&2; exit 1; }
if [[ "$manifest" == *application-debuggable* ]]; then
  echo 'A debuggable APK cannot be published as a release.' >&2
  exit 1
fi

key_dir=$(mktemp -d)
trap 'rm -rf -- "$key_dir"' EXIT
printf '%s' "$ANDROID_KEYSTORE_BASE64" | base64 --decode > "$key_dir/keystore"
unset ANDROID_KEYSTORE_BASE64

mkdir -p "$output_dir"
filename="${package_id}_${VERSION_CODE}.apk"
"$tools/zipalign" -P 16 -f 4 "$input_apk" "$key_dir/aligned.apk"
"$tools/apksigner" sign --ks "$key_dir/keystore" --ks-key-alias "$ANDROID_KEY_ALIAS" \
  --ks-pass env:ANDROID_KEYSTORE_PASSWORD --key-pass env:ANDROID_KEY_PASSWORD \
  --out "$key_dir/$filename" "$key_dir/aligned.apk"
"$tools/apksigner" verify --verbose "$key_dir/$filename"
"$tools/zipalign" -c -P 16 4 "$key_dir/$filename"
mv -- "$key_dir/$filename" "$output_dir/$filename"
(cd "$output_dir" && sha256sum "$filename" > "$filename.sha256")
