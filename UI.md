# WiFi Snap — UI Guide

## Purpose
Single-screen Android app for photographing restaurant WiFi signs, extracting SSID/password, scanning nearby networks, and initiating connection.

## Colors
| Role | Hex | Usage |
|------|-----|--------|
| Primary | `#1B6B4A` | Main actions (Connect, Take Photo) |
| Primary Dark | `#0F4A32` | Title, status bar |
| Primary Light | `#2D9B6A` | Secondary actions (Scan WiFi) |
| Background | `#F5F7F6` | Screen background |
| Surface | `#FFFFFF` | Cards |
| On Surface | `#1A1C1B` | Primary text |
| On Surface Variant | `#5C5F5E` | Hints, secondary text |
| Success | `#2E7D32` | Matched network in scan list |
| Error | `#C62828` | Failure states |

## Layout Flow
1. **Header** — App title + status line (guides user through scan → parse → connect).
2. **Scan card** — Take Photo / Gallery buttons, optional image preview.
3. **Credentials card** — Editable SSID, password, and raw OCR text (manual correction).
4. **Networks card** — Scan WiFi button + list of nearby SSIDs (matched network highlighted).
5. **Connect** — Full-width primary button at bottom.

## Interaction
- Photo triggers OCR automatically; credentials populate editable fields.
- After OCR, WiFi scan runs automatically if permission is granted.
- User can tap a scanned network to fill SSID.
- Connect uses Android system WiFi connection flow (`WifiNetworkSpecifier`).

## Typography
- Title: 28sp bold
- Section headers: 18sp bold
- Body / inputs: 15sp
- Network list secondary: 13sp

## Cards
- 16dp corner radius, 2dp elevation, 16dp inner padding.
