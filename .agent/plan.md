# Project Plan

Create a project brief for a Screen Dimmer / Night Shift Android application. Key features requested:
1. Intensity slider to control overlay opacity / screen dimming level.
2. Color input (RGB inputs / color picker) to select the filter tint (e.g., warm amber, red, or custom RGB).
3. System Night Mode integration: automatic ramping / activation of screen dimming overlay when the device switches to night mode / dark theme.
4. Overlay service (SYSTEM_ALERT_WINDOW permission) and Kotlin + Jetpack Compose UI for modern Android.

## Project Brief

# Project Brief: Screen Dimmer / Night Shift

## Features
- **Screen Dimming Overlay Service**: Foreground service leveraging the `SYSTEM_ALERT_WINDOW` permission to render a system-wide overlay with an intensity slider controlling opacity.
- **Custom Color Filter & Tinting**: Color selection via RGB inputs and presets (e.g., warm amber, deep red, custom RGB) to tune overlay filter temperature.
- **System Night Mode Auto-Trigger**: Automatic activation and ramping of the screen dimming filter when the device transitions to System Dark Theme / Night Mode.
- **Main Control Dashboard**: Clean controls for switching the overlay service on/off, adjusting dimming parameters, and requesting required overlay permissions.

## High-Level Tech Stack
- **Language**: Kotlin
- **UI Framework**: Jetpack Compose (Material 3)
- **Navigation**: Jetpack Navigation 3 (state-driven navigation)
- **Adaptive Strategy**: Compose Material Adaptive (`androidx.compose.material3.adaptive`)
- **Concurrency & Reactive State**: Kotlin Coroutines & Flow
- **Core Android Services**: Android Foreground Service, `WindowManager` API (`SYSTEM_ALERT_WINDOW`), and `UiModeManager` / System Configuration listeners

## Implementation Steps
**Total Duration:** 24m 54s

### Task_1_OverlayServiceSetup: Implement the Screen Dimmer Foreground Service and WindowManager overlay layer using SYSTEM_ALERT_WINDOW, including permission management and dynamic opacity/tint updates.
- **Status:** COMPLETED
- **Updates:** ScreenDimmerService implemented with WindowManager overlay (TYPE_APPLICATION_OVERLAY), SYSTEM_ALERT_WINDOW permission check/request helper created, DimmerRepository DataStore state management set up, and unit tests passed cleanly.
- **Acceptance Criteria:**
  - SYSTEM_ALERT_WINDOW permission handling and status check
  - Foreground service successfully manages system overlay view
  - Overlay reacts to opacity slider and RGB color updates
- **Duration:** 12m 10s

### Task_2_SettingsAndAutoTrigger: Implement data persistence repository and System Night Mode auto-trigger listener to dynamically control dimming service state.
- **Status:** COMPLETED
- **Updates:** NightModeObserver created using ComponentCallbacks2 and ACTION_CONFIGURATION_CHANGED broadcast receiver. Persisted settings with DataStore preferences. DimmerConfig updated with auto-ramping effective intensity calculation. ValueAnimator smooth color transitions added in ScreenDimmerService. Unit tests created and passed.
- **Acceptance Criteria:**
  - Dimmer settings (intensity, color, auto-trigger) persisted reliably
  - System Dark Theme / Night Mode transition listener triggers overlay adjust when active
- **Duration:** 12m 44s

### Task_3_DashboardUIAndNavigation: Build Jetpack Compose Material 3 Dashboard UI with controls for service toggle, intensity slider, RGB color filter inputs/presets, auto-trigger switch, and permission banner.
- **Status:** IN_PROGRESS
- **Acceptance Criteria:**
  - Dashboard UI renders smoothly using Jetpack Compose Material 3
  - Controls real-time sync with overlay service state
  - Permission requested gracefully when service toggle clicked without permission
- **StartTime:** 2026-12-22 19:57:33 CET

### Task_4_RunAndVerify: Run and verify application stability, confirm alignment with user requirements, verify no crashes, and ensure overlay service and dashboard interact properly.
- **Status:** PENDING
- **Acceptance Criteria:**
  - make sure all existing tests pass
  - build pass
  - app does not crash
  - Screen dimmer overlay and dashboard UI verified working properly

