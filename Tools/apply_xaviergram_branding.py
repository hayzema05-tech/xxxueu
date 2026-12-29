#!/usr/bin/env python3
"""Apply Xaviergram's user-visible branding after upstream sources are restored."""
from pathlib import Path
import re
import subprocess

ROOT = Path(".")
gradle = ROOT / "TMessagesProj/build.gradle"
source = gradle.read_text(encoding="utf-8")
source = source.replace('config/exteraGram.jks', 'config/xaviergram.jks')
source = source.replace('"exteraGram-${appTypeFlavorName}', '"Xaviergram-${appTypeFlavorName}')
gradle.write_text(source, encoding="utf-8")

brand_strings = ROOT / "TMessagesProj/src/main/res/values/extera.xml"
strings = brand_strings.read_text(encoding="utf-8")
replacements = {
    '<string name="exteraAppName" translatable="false">exteraGram</string>':
        '<string name="exteraAppName" translatable="false">Xaviergram</string>',
    '<string name="Preferences">exteraGram Preferences</string>':
        '<string name="Preferences">Xaviergram Preferences</string>',
}
# Replace upstream product-name mentions only inside user-visible string values.
strings = re.sub(
    r'(<string\\b[^>]*>)([\\s\\S]*?)(</string>)',
    lambda match: match.group(1) + match.group(2).replace("exteraGram", "Xaviergram").replace("ExteraGram", "Xaviergram") + match.group(3),
    strings,
)
strings = strings.replace("You can find plugins in @exteraPlugins.", "You can find plugins in the Xaviergram plugin catalog.")
strings = strings.replace("Pick plugins in the catalog or find more in @exteraPlugins.", "Pick plugins in the catalog to discover Xaviergram plugins.")
strings = strings.replace("If the badge didn't appear, message **@exteraOwner**.", "If the badge didn't appear, contact Xaviergram support.")
brand_strings.write_text(strings, encoding="utf-8")

# Make the custom launcher mark explicit at the application level.
manifest = ROOT / "TMessagesProj/src/main/AndroidManifest.xml"
manifest_source = manifest.read_text(encoding="utf-8")
app_match = re.search(r"<application\b[^>]*>", manifest_source, re.DOTALL)
if not app_match:
    raise SystemExit("Could not locate the application element in AndroidManifest.xml.")
app_tag = app_match.group(0)
if "tools:replace=" not in app_tag:
    app_tag = app_tag[:-1] + ' tools:replace="android:icon,android:roundIcon">'
if "android:icon=" not in app_tag:
    app_tag = app_tag[:-1] + ' android:icon="@mipmap/ic_launcher">'
if "android:roundIcon=" not in app_tag:
    app_tag = app_tag[:-1] + ' android:roundIcon="@mipmap/ic_launcher_round">'
manifest_source = manifest_source[:app_match.start()] + app_tag + manifest_source[app_match.end():]
manifest.write_text(manifest_source, encoding="utf-8")

# The settings screen's version footer is the app's visible version/about area.
settings = ROOT / "TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java"
settings_source = settings.read_text(encoding="utf-8")
version_anchor = "        versionView.setText(AppUtils.getVersionText());"
version_replacement = """        versionView.setText(AppUtils.getVersionText() + "\\n" + getString(R.string.xaviergram_based_on_notice));"""
if version_source := ("xaviergram_based_on_notice" not in settings_source):
    if settings_source.count(version_anchor) != 1:
        raise SystemExit("Could not locate the Settings version footer for upstream attribution.")
    settings_source = settings_source.replace(version_anchor, version_replacement, 1)
    settings.write_text(settings_source, encoding="utf-8")

# Keep the upstream attribution requirement visible in the app's branding
# resources.
notice = ROOT / "TMessagesProj/src/main/res/values/xaviergram_brand.xml"
notice.write_text("""<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="xaviergram_based_on_notice">Xaviergram is a modified version based on exteraGram. Original project: https://github.com/exteraSquad/exteraGram</string>
</resources>
""", encoding="utf-8")

# Distinctive monochrome X mark on black, used by adaptive and legacy launchers.
from PIL import Image, ImageDraw
for density, size in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96),
                      ("xxhdpi", 144), ("xxxhdpi", 192)):
    folder = ROOT / f"TMessagesProj/src/main/res-appicons/mipmap-{density}"
    folder.mkdir(parents=True, exist_ok=True)
    im = Image.new("RGB", (size, size), (5, 7, 12))
    d = ImageDraw.Draw(im)
    # Geometric X: two broad diagonal ribbons with a narrow central negative space.
    s = size
    points = [
        (int(.17*s), int(.12*s)), (int(.36*s), int(.12*s)),
        (int(.50*s), int(.36*s)), (int(.64*s), int(.12*s)),
        (int(.83*s), int(.12*s)), (int(.60*s), int(.50*s)),
        (int(.83*s), int(.88*s)), (int(.64*s), int(.88*s)),
        (int(.50*s), int(.64*s)), (int(.36*s), int(.88*s)),
        (int(.17*s), int(.88*s)), (int(.40*s), int(.50*s)),
    ]
    d.polygon(points, fill=(245, 247, 252))
    for name in ("ic_launcher.webp", "ic_launcher_round.webp"):
        im.save(folder / name, "WEBP", quality=96, method=6)

adaptive = ROOT / "TMessagesProj/src/main/res-appicons/mipmap-anydpi-v26/ic_launcher.xml"
adaptive.write_text("""<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/xaviergram_icon_background" />
    <foreground android:drawable="@drawable/xaviergram_icon_foreground" />
    <monochrome android:drawable="@drawable/xaviergram_icon_foreground" />
</adaptive-icon>
""", encoding="utf-8")
colors = ROOT / "TMessagesProj/src/main/res-appicons/values/xaviergram_brand_colors.xml"
colors.parent.mkdir(parents=True, exist_ok=True)
colors.write_text("""<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="xaviergram_icon_background">#05070C</color>
</resources>
""", encoding="utf-8")
vector = ROOT / "TMessagesProj/src/main/res-appicons/drawable/xaviergram_icon_foreground.xml"
vector.parent.mkdir(parents=True, exist_ok=True)
vector.write_text("""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#F5F7FC"
        android:pathData="M18,13 L39,13 L54,39 L69,13 L90,13 L65,54 L90,95 L69,95 L54,69 L39,95 L18,95 L43,54 Z" />
</vector>
""", encoding="utf-8")

print("Xaviergram branding applied: app label, preferences, APK name, keystore path and launcher icons.")
