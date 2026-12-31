#!/usr/bin/env python3
"""Read-only diary smoke check via ADB. Requires an unlocked test device with the installed app.
Starts the launcher and taps only the three navigation controls; does not alter records,
permissions, schedules or trigger a report export. Raw UI and health records are never printed.
Usage: python3 tools/check-device-ui.py [--serial ADB_SERIAL] [--package PACKAGE]
"""
import argparse
import re
import subprocess
import sys
import time
from xml.etree import ElementTree as ET

PACKAGE = "com.harurhythm.app"

def get_root(text):
    a, b = text.find("<hierarchy"), text.rfind("</hierarchy>")
    if a < 0 or b < a:
        raise ValueError("No accessibility hierarchy available; unlock the test device.")
    return ET.fromstring(text[a:b+len("</hierarchy>")])

def matches(tree, label, *, button=False):
    out = []
    for node in tree.iter("node"):
        attr = node.attrib
        if attr.get("package") != PACKAGE or attr.get("enabled") != "true":
            continue
        if label not in (attr.get("text"), attr.get("content-desc")):
            continue
        if button and attr.get("clickable") != "true":
            continue
        out.append(node)
    return out

def target(tree, label):
    nodes = matches(tree, label, button=True)
    if len(nodes) != 1:
        raise ValueError("Expected a unique visible app navigation button.")
    coords = re.fullmatch(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]", nodes[0].get("bounds", ""))
    if not coords:
        raise ValueError("Target bounds not available.")
    x1,y1,x2,y2 = map(int,coords.groups())
    if min(x1,y1)<0 or x1>=x2 or y1>=y2:
        raise ValueError("Navigation target is off-screen.")
    return str((x1+x2)//2), str((y1+y2)//2)

def main():
    global PACKAGE
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", help="Select one authorized test phone or emulator")
    parser.add_argument("--self-test", action="store_true", help="Test parser on synthetic navigation controls only")
    parser.add_argument("--package", choices=["com.harurhythm.app", "com.harurhythm.app.preview"], default=PACKAGE)
    args = parser.parse_args()
    PACKAGE = args.package
    if args.self_test:
        example = '<hierarchy><node text="알림 설정" package="com.harurhythm.app" enabled="true" clickable="true" bounds="[2,4][12,20]"/><node text="알림 설정" package="another.app" enabled="true" clickable="true" bounds="[1,2][9,10]"/></hierarchy>'
        assert target(get_root(example),"알림 설정") == ("7","12")
        print("Synthetic UI parser checks passed (not an Android device run).")
        return
    adb = ["adb"] + (["-s", args.serial] if args.serial else [])
    def run(*cmd):
        result = subprocess.run(adb+list(cmd),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=25)
        if result.returncode:
            raise ValueError("ADB command failed. Select one unlocked, authorized test device with --serial.")
        return result.stdout.decode("utf-8",errors="replace")
    def screen():
        return get_root(run("exec-out", "uiautomator", "dump", "/dev/tty"))
    def wait_for(label, button=False):
        for _ in range(4):
            try:
                tree = screen()
                if matches(tree,label,button=button):
                    return tree
            except (ValueError, ET.ParseError):
                pass
            time.sleep(0.35)
        raise ValueError("Expected screen is not visible. Do not tap other apps or unlock automatically.")
    def press(label):
        x,y=target(wait_for(label,button=True),label)
        run("shell","input","tap",x,y)
    if not run("shell","pm","path",PACKAGE).strip().startswith("package:"):
        raise ValueError("Install the app on the test device first.")
    run("shell","am","start","-W","-a","android.intent.action.MAIN","-c","android.intent.category.LAUNCHER","-n",PACKAGE+"/com.harurhythm.app.MainActivity")
    press("알림 설정");wait_for("알림 설정, 현재 화면");print("PASS: settings navigation")
    press("진료 보고서");wait_for("나의 리듬 보고서");print("PASS: report navigation (no PDF shared)")
    run("shell","input","keyevent","4")
    press("하루 기록");wait_for("하루 기록, 현재 화면");print("PASS: diary navigation (no records written)")

if __name__ == "__main__":
    try:
        main()
    except (ValueError,OSError,subprocess.TimeoutExpired,ET.ParseError) as err:
        print("FAIL:", str(err),file=sys.stderr)
        sys.exit(1)
