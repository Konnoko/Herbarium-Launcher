# Herbarium

A minimalist Android launcher built with **Kotlin** and **Jetpack Compose**, featuring a warm paper-and-ink aesthetic (*Paper & Slate*), independent portrait and landscape customization, built-in music widgets, a depth-effect clock, and Bluetooth battery monitoring.

---

## Key Features

- **Orientation-Aware Home Screen**
  - Configure home grids independently for portrait and landscape modes (or keep them synced).
  - Customize pages and choose your default home screen per orientation.
  - Use custom wallpapers with built-in crop/zoom framing, optional separate landscape wallpapers, adjustable darkening, and a smooth blur transition when returning home (*elements only* or *full screen*).

- **Dynamic Dock**
  - Preset visual styles (*Card*, *Floating glass*, *Minimal outline*) with customizable opacity, corner radius, border width, elevation, and frost effect.
  - Independent dimensions, width, bottom offset, and alignment for portrait and landscape.
  - Pin separator folders directly inside the dock, plus an optional double-tap gesture to hide desktop icons.

- **Depth Clock Widget**
  - Editorial clock widget that can tuck naturally behind foreground subjects of your wallpaper.
  - Automatic depth cutout with an on-device manual **Edit eraser mask** tool for fine-tuning edges.
  - Configurable font styles, opacity, 12/24-hour format, and custom tap shortcuts for time and date.

- **Built-In & System Widgets**
  - **Music Widgets:** Wide, shelf, slim bar, cover art, controls, cover + info, and a customizable transparent widget (*Style & layout* with text alignment and a *Now playing...* indicator).
  - **Bluetooth Widget:** Displays connected audio devices and wearables with their battery level, plus custom names and device icons.
  - **Android App Widgets:** Resize system widgets and layer them behind or in front of icons.

- **App Drawer & Icons**
  - Alphabetical A–Z or custom ordering, folders in both Home and Drawer, and instant search (including hidden apps).
  - Third-party icon pack support, adaptive icon shapes globally or per zone (*Home* / *Dock* / *Drawer*), label controls, and customizable notification count badges (color & position).

- **Thoughtful Experience**
  - Guided moss-green **Setup Guide** for permissions, wallpaper framing, depth clock configuration, and initial app selection.
  - Optional floating action notifications (*Top* or emerging smoothly from behind the dock).
  - Full **English** and **Spanish** localization, with **Light**, **Dark**, and **Auto** themes.

---

## Optional Permissions

Herbarium keeps permissions strictly optional; each one only enables its corresponding feature:

- **Notification Access:** Album art and playback controls for music widgets, plus notification count badges on app icons.
- **Nearby Devices (Bluetooth):** Detecting connected headphones, speakers, or watches and reading their battery percentage.
- **Accessibility:** Double-tap to lock the screen, swipe down to expand notifications, and clean screen capture while editing the clock eraser mask.

---

## Building

### Requirements
- JDK 21
- Android SDK (`compileSdk` 37 / `minSdk` 24)
- Included Gradle Wrapper (`./gradlew`)

### Build a Release APK Locally
```bash
./gradlew :app:assembleRelease
```
