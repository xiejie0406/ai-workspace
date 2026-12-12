#!/usr/bin/env python3
from pathlib import Path

from playwright.sync_api import sync_playwright


SCRIPT_DIR = Path(__file__).resolve().parent
USER_DATA_DIR = SCRIPT_DIR / "output" / "browser_profile"


def main() -> None:
    USER_DATA_DIR.mkdir(parents=True, exist_ok=True)
    with sync_playwright() as p:
        context = p.chromium.launch_persistent_context(
            str(USER_DATA_DIR),
            headless=False,
            locale="zh-CN",
            viewport={"width": 1366, "height": 900},
        )
        page = context.new_page()
        page.goto("https://passport.jd.com/new/login.aspx", wait_until="domcontentloaded")
        print("Browser opened. Please log in manually, then close the browser window.")
        page.wait_for_timeout(30 * 60 * 1000)
        context.close()


if __name__ == "__main__":
    main()
