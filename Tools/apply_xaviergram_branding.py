#!/usr/bin/env python3
"""Apply Xaviergram's user-visible branding after upstream sources are restored."""
from pathlib import Path
import io
import re
import subprocess
import zipfile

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
    r'(<string\b[^>]*>)([\s\S]*?)(</string>)',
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


# Xaviergram's supplied launcher icon pack. These are app icons, not profile avatars.
from PIL import Image, ImageDraw

ICON_PACK = ROOT / "Tools/xaviergram-icons.zip"
ICONS = [
    ("pixel_cat", "pixel_cat", "XaviergramPixelCatIcon", "Пиксельный кот"),
    ("pixel_x", "pixel_x", "XaviergramPixelXIcon", "Пиксельный X"),
    ("comic_x", "comic_x", "XaviergramComicIcon", "Комикс"),
    ("sponge_x", "sponge_x", "XaviergramSpongeIcon", "Губка"),
    ("wood_x", "wood_x", "XaviergramWoodIcon", "Дерево"),
    ("orange_x", "orange_x", "XaviergramOrangeIcon", "Оранжевый X"),
    ("red_x", "red_x", "XaviergramRedIcon", "Красный X"),
    ("stone_x", "stone_x", "XaviergramStoneIcon", "Камень"),
    ("space_x", "space_x", "XaviergramSpaceIcon", "Космос"),
    ("winter_x", "winter_x", "XaviergramWinterIcon", "Зима"),
    ("default", "base", "XaviergramDefaultIcon", "Xaviergram"),
]
DENSITIES = (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96),
             ("xxhdpi", 144), ("xxxhdpi", 192))

with zipfile.ZipFile(ICON_PACK, "r") as pack:
    atlas = Image.open(io.BytesIO(pack.read("xaviergram_icons_atlas.webp"))).convert("RGBA")
    cell = atlas.width // 4
    if atlas.width != 384 or atlas.height != 288:
        raise SystemExit(f"Unexpected Xaviergram icon atlas dimensions: {atlas.size}")
    for index, (icon_id, asset_name, component_name, title) in enumerate(ICONS):
        x, y = (index % 4) * cell, (index // 4) * cell
        original = atlas.crop((x, y, x + cell, y + cell))
        for density, size in DENSITIES:
            folder = ROOT / f"TMessagesProj/src/main/res-appicons/mipmap-{density}"
            folder.mkdir(parents=True, exist_ok=True)
            full = original.resize((size, size), Image.Resampling.LANCZOS)
            full.save(folder / f"xg_icon_{asset_name}.webp", "WEBP", quality=94, method=6)
            if icon_id == "default":
                full.save(folder / "ic_launcher.webp", "WEBP", quality=94, method=6)
                full.save(folder / "ic_launcher_round.webp", "WEBP", quality=94, method=6)

            safe_size = max(1, int(size * 0.90))
            artwork = original.resize((safe_size, safe_size), Image.Resampling.LANCZOS)
            foreground = Image.new("RGBA", (size, size), (0, 0, 0, 0))
            foreground.alpha_composite(artwork, ((size - safe_size) // 2, (size - safe_size) // 2))
            foreground.save(folder / f"xg_icon_{asset_name}_foreground.webp", "WEBP", quality=94, method=6)

    # Adaptive launchers use the supplied full icon as a centered foreground.
    adaptive_dir = ROOT / "TMessagesProj/src/main/res-appicons/mipmap-anydpi-v26"
    adaptive_dir.mkdir(parents=True, exist_ok=True)
    def adaptive_xml(asset_name):
        return f"""<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/xaviergram_icon_background" />
    <foreground android:drawable="@mipmap/xg_icon_{asset_name}_foreground" />
    <monochrome android:drawable="@drawable/xaviergram_icon_foreground" />
</adaptive-icon>
"""
    for icon_id, asset_name, _, _ in ICONS:
        (adaptive_dir / f"xg_icon_{asset_name}.xml").write_text(adaptive_xml(asset_name), encoding="utf-8")
    (adaptive_dir / "ic_launcher.xml").write_text(adaptive_xml("base"), encoding="utf-8")
    (adaptive_dir / "ic_launcher_round.xml").write_text(adaptive_xml("base"), encoding="utf-8")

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

# The workflow adds LAUNCHER to LaunchActivity to guarantee one launcher entry.
# Move that category to Xaviergram's selectable activity-alias components.
launch_match = re.search(
    r'(<activity\b(?=[^>]*android:name="org\.telegram\.ui\.LaunchActivity")[\s\S]*?</activity>)',
    manifest_source,
)
if not launch_match:
    raise SystemExit("Could not locate LaunchActivity while installing Xaviergram icon aliases.")
launch_block = launch_match.group(1)
main_filters = list(re.finditer(r'<intent-filter\b[^>]*>[\s\S]*?</intent-filter>', launch_block))
main_filter = next((m for m in main_filters if "android.intent.action.MAIN" in m.group(0)), None)
if main_filter is None:
    raise SystemExit("Could not locate LaunchActivity MAIN intent-filter.")
updated_filter, launcher_count = re.subn(
    r'\s*<category\s+android:name="android\.intent\.category\.LAUNCHER"\s*/>',
    "",
    main_filter.group(0),
    count=1,
)
if launcher_count not in (0, 1):
    raise SystemExit("Expected at most one workflow-injected LAUNCHER category on LaunchActivity.")
launch_block = launch_block[:main_filter.start()] + updated_filter + launch_block[main_filter.end():]
manifest_source = manifest_source[:launch_match.start()] + launch_block + manifest_source[launch_match.end():]

# Ensure both app-level icon attributes point at the user-supplied base icon.
app_match = re.search(r"<application\b[^>]*>", manifest_source, re.DOTALL)
if not app_match:
    raise SystemExit("Could not locate the application element in AndroidManifest.xml.")
app_tag = app_match.group(0)
for attribute in ("icon", "roundIcon"):
    app_tag, count = re.subn(
        rf'\s+android:{attribute}="[^"]*"',
        f' android:{attribute}="@mipmap/xg_icon_base"',
        app_tag,
        count=1,
    )
    if count == 0:
        app_tag = app_tag[:-1] + f' android:{attribute}="@mipmap/xg_icon_base">'
manifest_source = manifest_source[:app_match.start()] + app_tag + manifest_source[app_match.end():]

# Replace the generated alias block on every run, keeping the step idempotent.
manifest_source = re.sub(
    r'\s*<!-- Xaviergram app icon aliases -->[\s\S]*?<!-- End Xaviergram app icon aliases -->',
    "",
    manifest_source,
)
alias_parts = ["        <!-- Xaviergram app icon aliases -->"]
for icon_id, asset_name, component_name, _ in ICONS:
    enabled = "true" if icon_id == "default" else "false"
    alias_parts.append(f"""        <activity-alias
            android:name="com.xaviergram.messenger.{component_name}"
            android:enabled="{enabled}"
            android:exported="true"
            android:icon="@mipmap/xg_icon_{asset_name}"
            android:roundIcon="@mipmap/xg_icon_{asset_name}"
            android:targetActivity="org.telegram.ui.LaunchActivity">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
                <category android:name="android.intent.category.MULTIWINDOW_LAUNCHER" />
            </intent-filter>
            <meta-data android:name="android.app.shortcuts" android:resource="@xml/shortcuts" />
        </activity-alias>""")
alias_parts.append("        <!-- End Xaviergram app icon aliases -->")
alias_block = "\n".join(alias_parts)
if "</application>" not in manifest_source:
    raise SystemExit("Could not find application closing tag for Xaviergram icon aliases.")
manifest_source = manifest_source.replace("</application>", alias_block + "\n    </application>", 1)
manifest.write_text(manifest_source, encoding="utf-8")

print("Xaviergram launcher pack installed: 11 original app icons, selectable launcher aliases and base default icon.")
