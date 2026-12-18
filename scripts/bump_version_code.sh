#!/usr/bin/env bash
set -euo pipefail

# Safely increments Android versionCode (and optionally updates versionName)
# in app/build.gradle.kts and synchronizes version.json if present.

GRADLE_FILE="${GRADLE_FILE:-app/build.gradle.kts}"
VERSION_JSON="${VERSION_JSON:-version.json}"
MIN_CODE=0
NEW_VERSION_NAME=""
OFFSET=0

while [[ $# -gt 0 ]]; do
  case "$1" in
    --gradle-file)
      GRADLE_FILE="$2"
      shift 2
      ;;
    --min-code)
      MIN_CODE="$2"
      shift 2
      ;;
    --offset)
      OFFSET="$2"
      shift 2
      ;;
    --version-name)
      NEW_VERSION_NAME="$2"
      shift 2
      ;;
    *)
      echo "Unknown argument: $1" >&2
      exit 1
      ;;
  esac
done

if [[ ! -f "$GRADLE_FILE" ]]; then
  echo "Error: Gradle file not found at '$GRADLE_FILE'" >&2
  exit 1
fi

CURRENT_CODE=$(sed -nE 's/^[[:space:]]*versionCode[[:space:]]*=[[:space:]]*([0-9]+).*/\1/p' "$GRADLE_FILE" | head -n 1)
CURRENT_NAME=$(sed -nE 's/^[[:space:]]*versionName[[:space:]]*=[[:space:]]*"([^"]+)".*/\1/p' "$GRADLE_FILE" | head -n 1)

if [[ -z "$CURRENT_CODE" ]]; then
  echo "Error: Could not parse versionCode from $GRADLE_FILE" >&2
  exit 1
fi

NEXT_CODE=$((CURRENT_CODE + 1 + OFFSET))
if [[ "$MIN_CODE" -ge "$NEXT_CODE" ]]; then
  NEXT_CODE=$((MIN_CODE + 1))
fi

TARGET_NAME="${NEW_VERSION_NAME:-$CURRENT_NAME}"

python3 - "$GRADLE_FILE" "$CURRENT_CODE" "$NEXT_CODE" "$TARGET_NAME" <<'PY'
import re
import sys

gradle_path, current_code, next_code, target_name = sys.argv[1:5]
with open(gradle_path, "r", encoding="utf-8") as f:
    content = f.read()

new_content, code_count = re.subn(
    r'(\bversionCode\s*=\s*)\d+',
    rf'\g<1>{next_code}',
    content,
    count=1
)
if code_count != 1:
    raise SystemExit("Failed to update versionCode uniquely.")

if target_name:
    new_content, name_count = re.subn(
        r'(\bversionName\s*=\s*)"[^"]+"',
        rf'\g<1>"{target_name}"',
        new_content,
        count=1
    )
    if name_count != 1:
        raise SystemExit("Failed to update versionName uniquely.")

with open(gradle_path, "w", encoding="utf-8") as f:
    f.write(new_content)
PY

if [[ -f "$VERSION_JSON" ]]; then
  python3 - "$VERSION_JSON" "$NEXT_CODE" "$TARGET_NAME" <<'PY'
import json
import sys

json_path, next_code, target_name = sys.argv[1:4]
with open(json_path, "r", encoding="utf-8") as f:
    data = json.load(f)

data["versionCode"] = int(next_code)
if target_name:
    data["versionName"] = target_name

with open(json_path, "w", encoding="utf-8") as f:
    json.dump(data, f, indent=2)
    f.write("\n")
PY
fi

echo "Updated versionCode: $CURRENT_CODE -> $NEXT_CODE"
echo "Active versionName: $TARGET_NAME"
