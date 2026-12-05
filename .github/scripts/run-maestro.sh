#!/usr/bin/env bash
set -euo pipefail

APP_ID="io.appfactory.labelray"
mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n .maestro/maestro-artifacts/buttons

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
if [ -z "$APK" ]; then
  echo "ERROR: Could not locate fossDebug APK"
  exit 1
fi
echo "Installing $APK..."
adb install -r "$APK"

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 -name '*.yaml' -o -name '*.yml')" ]; then
  mkdir -p maestro-artifacts/debug
  for flow in $(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \) | sort); do
    flow_name=$(basename "$flow" .yaml)
    echo "=== Running Maestro flow: $flow ==="
    mkdir -p "maestro-artifacts/debug/${flow_name}"
    maestro test "$flow" \
      --format junit \
      --output "maestro-artifacts/maestro-${flow_name}.xml" \
      --debug-output "maestro-artifacts/debug/${flow_name}" || MAESTRO_EXIT=1
  done
else
  echo "No .maestro/*.yaml flows found; capturing launch screenshot only."
  adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1
  sleep 4
fi

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
# Collect all named button screenshots regardless of where Maestro wrote them (excluding failure step-* dumps)
echo "Debug PNG locations:"
find . "$HOME/.maestro" -type f -name "*.png" ! -path "./maestro-artifacts/i18n/*" 2>/dev/null | head -n 30 || true
find . "$HOME/.maestro" -type f -name "[0-9][0-9]*.png" ! -path "./maestro-artifacts/buttons/*" ! -path "./maestro-artifacts/i18n/*" ! -path "./fastlane/*" ! -path "*/res/*" -exec cp {} maestro-artifacts/buttons/ \; 2>/dev/null || true
echo "Collected button screenshots: $(ls -1 maestro-artifacts/buttons | wc -l)"
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# 13-language real emulator screenshot sweep (with LTR + RTL nav tap & logcat crash check)
echo "=== Starting 13-language real emulator screenshot sweep ==="
LOCALES="en es pt-BR fr de it ja ko zh-CN hi id tr ar"
I18N_FAIL=0

for LOCALE in $LOCALES; do
  echo "--- Testing locale: $LOCALE ---"
  adb logcat -c
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb shell am force-stop "$APP_ID"
  adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  sleep 4
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png" || true

  # Locate Settings tab dynamically in UI hierarchy (handles LTR & RTL mirroring)
  adb shell uiautomator dump /sdcard/ui_dump.xml >/dev/null 2>&1 || true
  adb pull /sdcard/ui_dump.xml /tmp/ui_dump.xml >/dev/null 2>&1 || true
  TAP_COORDS=$(python3 - "$LOCALE" /tmp/ui_dump.xml << 'PYEOF'
import re, sys, xml.etree.ElementTree as ET
from pathlib import Path

loc = sys.argv[1]
dump_path = Path(sys.argv[2])
qual_map = {
    "en": "values", "es": "values-es", "pt-BR": "values-pt-rBR", "fr": "values-fr",
    "de": "values-de", "it": "values-it", "ja": "values-ja", "ko": "values-ko",
    "zh-CN": "values-zh-rCN", "hi": "values-hi", "id": "values-in", "tr": "values-tr",
    "ar": "values-ar",
}
res_file = Path("app/src/main/res") / qual_map[loc] / "strings.xml"
target_label = ""
for e in ET.parse(res_file).getroot().findall("string"):
    if e.attrib.get("name") == "nav_settings":
        target_label = "".join(e.itertext()).strip()
        break

if dump_path.exists() and target_label:
    tree = ET.parse(dump_path)
    for node in tree.iter("node"):
        if node.attrib.get("text", "").strip() == target_label:
            m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.attrib.get("bounds", ""))
            if m:
                x = (int(m.group(1)) + int(m.group(3))) // 2
                y = (int(m.group(2)) + int(m.group(4))) // 2
                print(f"{x} {y}")
                sys.exit(0)
PYEOF
)
  if [ -n "$TAP_COORDS" ]; then
    adb shell input tap $TAP_COORDS
    sleep 2
    adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png" || true
  else
    echo "WARNING: Could not resolve Settings tab coordinates for $LOCALE"
  fi

  if adb logcat -d | grep -q "FATAL EXCEPTION"; then
    echo "ERROR: FATAL EXCEPTION detected in logcat for locale $LOCALE"
    adb logcat -d | grep -A 25 "FATAL EXCEPTION" > "maestro-artifacts/i18n/${LOCALE}_crash.txt" || true
    I18N_FAIL=1
  fi
done

adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

# Install Pillow if missing before contact sheet generation
python3 -c "import PIL" 2>/dev/null || \
  python3 -m pip install --quiet --break-system-packages pillow || \
  python3 -m pip install --quiet pillow || \
  (sudo apt-get update -qq && sudo apt-get install -y -qq python3-pil) || true

# Build contact sheets while preserving all individual full-res PNGs
python3 - << 'PYEOF'
import math
from pathlib import Path
from PIL import Image, ImageDraw

def make_contact_sheet(src_dir: Path, out_path: Path, cols: int = 5):
    imgs = sorted(src_dir.glob("*.png"))
    if not imgs:
        print(f"No PNGs found in {src_dir}")
        return
    thumb_w, thumb_h, label_h = 360, 780, 36
    rows = math.ceil(len(imgs) / cols)
    sheet = Image.new("RGB", (cols * thumb_w, rows * (thumb_h + label_h)), (24, 24, 24))
    draw = ImageDraw.Draw(sheet)
    for idx, p in enumerate(imgs):
        try:
            im = Image.open(p).convert("RGB")
            im.thumbnail((thumb_w - 12, thumb_h - 12))
            r, c = divmod(idx, cols)
            x0, y0 = c * thumb_w, r * (thumb_h + label_h)
            sheet.paste(im, (x0 + 6, y0 + 6))
            draw.text((x0 + 8, y0 + thumb_h + 6), p.stem[:42], fill=(240, 240, 240))
        except Exception as exc:
            print(f"Skipping {p}: {exc}")
    sheet.save(out_path)
    print(f"Generated {out_path} ({len(imgs)} images)")

make_contact_sheet(Path("maestro-artifacts/buttons"), Path("maestro-artifacts/buttons_contact_sheet.png"), cols=5)
make_contact_sheet(Path("maestro-artifacts/i18n"), Path("maestro-artifacts/i18n_contact_sheet.png"), cols=6)
PYEOF

if [ "$MAESTRO_EXIT" -ne 0 ] || [ "$I18N_FAIL" -ne 0 ]; then
  exit 1
fi
exit 0
