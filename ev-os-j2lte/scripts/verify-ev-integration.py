#!/usr/bin/env python3
"""Static integration checks for the E.V. J2 launcher before packaging."""
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
ANDROID = "{http://schemas.android.com/apk/res/android}"

def main():
    manifest = ROOT / "vendor/ev/apps/EVModeManager/AndroidManifest.xml"
    product = ROOT / "vendor/ev/product/ev_j2lte.mk"
    activity = ROOT / "vendor/ev/apps/EVModeManager/src/org/ev/os/manager/EVHomeActivity.java"
    for path in (manifest, product, activity):
        if not path.is_file():
            raise SystemExit(f"Missing required integration file: {path}")

    tree = ET.parse(manifest)
    home = []
    for node in tree.findall("./application/activity"):
        for filt in node.findall("intent-filter"):
            actions = {x.get(ANDROID + "name") for x in filt.findall("action")}
            categories = {x.get(ANDROID + "name") for x in filt.findall("category")}
            if "android.intent.action.MAIN" in actions and "android.intent.category.HOME" in categories:
                home.append(node.get(ANDROID + "name"))
    if home != [".EVHomeActivity"]:
        raise SystemExit(f"Expected exactly one E.V. HOME activity, found: {home}")

    text = product.read_text(encoding="utf-8")
    if "PRODUCT_PACKAGES -= Trebuchet" not in text or "EVModeManager" not in text:
        raise SystemExit("Product fragment does not replace Trebuchet with EVModeManager")

    source = activity.read_text(encoding="utf-8")
    for marker in ("renderAppGrid", "renderServerDashboard", "setMode"):
        if marker not in source:
            raise SystemExit(f"Launcher implementation is missing {marker}")
    print("E.V. J2 integration checks passed.")

if __name__ == "__main__":
    main()
