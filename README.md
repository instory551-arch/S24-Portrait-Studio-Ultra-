# S24 Portrait Studio V2 Ultra (experimental)
Root-free Android Camera2 source project. No internet permission, paid APIs or ads.

## Build
Upload the CONTENTS of this ZIP to a GitHub repository, including `.github/workflows/build.yml`. The repository root must contain `app`, `settings.gradle`, `build.gradle` and `.github`. In Actions select Build Android APK > Run workflow. Download the artifact, extract app-debug.apk and install. Alternatively open the project in Android Studio with SDK 35 and Java 17.

## Features
Black/gold interface; photo/portrait/midnight/pro shortcuts; six colour presets with TextureView colour preview (device-dependent); six simulated bokeh styles and intensity; tap to choose blur centre; front/rear switch; 1x–3x digital crop; flash; manual ISO and shutter when both selected and camera advertises manual sensor capability; normal and max resolution JPEG request; review and save to gallery.

## Important limitations
Not built or tested on a phone. No genuine ZEISS optics or processing, AI segmentation, RAW, video, live bokeh, night stacking, actual telephoto switching, or manual focus. Bokeh is radial software blur, not depth-aware. Max requests the largest supported JPEG up to 52 MP but processing downsamples by 2; normal requests up to 13 MP. Live colour preview depends on TextureView layer support; saved photo uses the colour matrix regardless. Pro exposure uses device-supported ranges and needs both ISO and shutter set; otherwise auto. Flash depends on hardware and manual exposure can disable flash. Camera2 access depends on device. Test with noncritical photos first.
