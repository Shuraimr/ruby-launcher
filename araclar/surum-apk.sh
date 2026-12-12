#!/usr/bin/env sh
# Builds the release APK and signs it with the same key every time, so updates install over older versions.
# Sürüm APK'sını derler ve her seferinde aynı anahtarla imzalar; böylece güncellemeler eskisinin üstüne kurulur.
# Kullanım (nix develop içinde): ./araclar/surum-apk.sh 0.1.1
set -eu
SURUM="$1"
BT="$ANDROID_HOME/build-tools/36.0.0"
nice -n 19 ionice -c3 ./gradlew --console=plain testDebugUnitTest :app:assembleRelease
mkdir -p dist
"$BT/zipalign" -f -p 4 app/build/outputs/apk/release/app-release-unsigned.apk dist/hizali.apk
"$BT/apksigner" sign --ks "$HOME/.android/debug.keystore" --ks-pass pass:android \
  --ks-key-alias androiddebugkey --key-pass pass:android --out "dist/ruby-$SURUM.apk" dist/hizali.apk
rm -f dist/hizali.apk "dist/ruby-$SURUM.apk.idsig"
sha256sum "dist/ruby-$SURUM.apk"
