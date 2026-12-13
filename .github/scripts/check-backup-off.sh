#!/usr/bin/env bash
# Checks that the APK lets Android copy none of its data to the cloud or to another phone: it will
# hold this device's CRDT peer id, which no two devices may share.
#   .github/scripts/check-backup-off.sh <apk>
set -euo pipefail

apk="$1"
aapt2=$(find "$ANDROID_HOME/build-tools" -name aapt2 | sort -V | tail -1)

manifest=$("$aapt2" dump xmltree --file AndroidManifest.xml "$apk")
grep -qE ':allowBackup\(0x[0-9a-f]+\)=false' <<<"$manifest" || { echo "allowBackup is not false" >&2; exit 1; }
grep -qE ':dataExtractionRules\(0x[0-9a-f]+\)=@' <<<"$manifest" || { echo "no dataExtractionRules" >&2; exit 1; }

# Every one of Android's domains is excluded whole, in each section, and nothing else is there.
expected=$(
  echo 'E: data-extraction-rules'
  for section in cloud-backup device-transfer; do
    echo "E: $section"
    for domain in root file database sharedpref external device_root device_file device_database device_sharedpref; do
      printf 'E: exclude\nA: domain="%s"\nA: path="."\n' "$domain"
    done
  done
)
rules=$("$aapt2" dump xmltree --file res/xml/data_extraction_rules.xml "$apk")
actual=$(grep -oE 'E: [a-z-]+|A: [a-zA-Z:]+="[^"]*"' <<<"$rules")
[ "$actual" = "$expected" ] ||
  { echo "the data extraction rules aren't the expected ones:" >&2; echo "$rules" >&2; exit 1; }
echo "Backup is off"
