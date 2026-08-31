# FlipFinder — No PC Setup Guide

You only need your **Android tablet** (and optionally your **iPhone**). No Mac, no Windows PC.

## What runs where

| Device | Role |
|--------|------|
| **Android tablet** | FlipFinder app — auto-scans Marketplace, scores deals |
| **iPhone** | Optional — browse Facebook, copy/share listing text to tablet |
| **PC** | **Not required** |

The separate **flipfinder-api** server (Playwright on a VPS/PC) is **optional**. Everything works on the tablet alone.

---

## Step 1 — Install FlipFinder on your tablet (no PC)

### Option A — GitHub Actions (from phone browser)

1. Upload this project to a **GitHub** repo (GitHub mobile app or [github.com](https://github.com)).
2. Open the repo → **Actions** → **Build APK** → **Run workflow**.
3. When finished, download **`flipfinder-debug-apk`** artifact.
4. Open the APK on your tablet → install (allow unknown apps if prompted).

### Option B — Ask someone with a PC

They run Android Studio once and send you `app-debug.apk`.

---

## Step 2 — Daily workflow (tablet only)

1. Open FlipFinder → **Scan**.
2. Tap **Auto-Scan Marketplace**.
3. **Log into Facebook** in the built-in browser (first time only).
4. Pick **Cars**, **Trucks**, or **Boats** tab.
5. Tap **Auto-Scan This Category** (scrolls the page and imports listings).
6. Repeat for other categories if you want.
7. Go back → tap **Rank Imported Listings**.
8. Open **Deals** tab for best flip opportunities.

**Repair costs:** open any deal → adjust the repair slider → profit updates.

---

## Step 3 — Using your iPhone (optional)

Facebook’s iPhone app doesn’t connect to FlipFinder directly, but you can:

1. Find a listing on your iPhone.
2. Copy the description or link.
3. On the tablet: **Scan** → **Import from Clipboard**.

Or message/AirDrop the text to yourself and paste on the tablet.

---

## Optional: VPS API (still no PC)

If you want 24/7 scanning without opening the app:

1. Create a **$5/month VPS** (Oracle free tier, Hetzner, DigitalOcean) using their **mobile website**.
2. Install the API via SSH from your tablet using **Termux** + `ssh` or **JuiceSSH**.
3. Facebook login on the server is tricky without a desktop — easiest path:
   - Log into Facebook in **Kiwi Browser** on your tablet.
   - Export cookies (advanced) or use a VPS with a web desktop (noVNC) from the phone browser.

For most people, **tablet auto-scan is simpler** than running a server.

---

## Troubleshooting

| Problem | Fix |
|---------|-----|
| Auto-scan finds 0 listings | Log into Facebook in the browser first |
| Facebook asks to open app | Stay in the WebView; use “Continue in browser” |
| Prices not detected | Tap **Auto-Scan** again after results load |
| APK won’t install | Settings → allow installs from your file manager |

---

## Summary

**You do not need a PC.** Your tablet scans Marketplace inside the app, compares mileage/hours, subtracts repairs, and shows projected profit — all locally on the device.
