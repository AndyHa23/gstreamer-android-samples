# gstreamer-android-samples

## About the Project 💡

This project collects all GStreamer android tutorials from the **[GStreamer official site](https://gstreamer.freedesktop.org/documentation/tutorials/android/index.html?gi-language=c#)**, updates them to support newer Android SDK versions, and fully rewrites the sample code in **[Kotlin](https://developer.android.com/kotlin/first)**.

🚀**Technical Specifications**:
* Gradle distribution and build tool version: **[8.13](https://docs.gradle.org/8.13/release-notes.html)**
* NDK version: **[21.4.7075529](https://github.com/android/ndk/wiki/Unsupported-Downloads#r21e)**
* GStreamer version: **[gstreamer-1.0-android-universal-1.20.7](https://gstreamer.freedesktop.org/releases/1.20/)**


## Build instructions ⛏
### 1. Install the required NDK
Open Android Studio → SDK Manager → SDK Tools, then install NDK 21.4.7075529.
   
<img src="screenshots/ndk-download.png" alt="ndk-download">

### 2. Download GStreamer Android 
Download **[GStreamer Android 1.20.7](https://gstreamer.freedesktop.org/data/pkg/android/1.20.7/gstreamer-1.0-android-universal-1.20.7.tar.xz)** binaries from the official GStreamer website.


### 3. Configure GStreamer path
Extract the downloaded package and update the GSTREAMER_ROOT_ANDROID variable in each tutorial module's jni/Android.mk file to point to the extracted directory.

<img src="screenshots/update-makefile.png" alt="update-makefile">

And update the gstAndroidRoot variable in gradle.properties also.

<img src="screenshots/update-gradle-properties.png" alt="update-gradle-properties">

### 4. Build and Run
Select any tutorial module from the Android Studio run configurations and launch it.

<img src="screenshots/run.png" alt="run">

⚠**Note**: The first run for each module usually takes longer for compiling the native libraries. Stay tuned!🙂

## Screenshots 🖼️

<img src="screenshots/tutorial-1.png" width=280 alt="tutorial-1"> <img src="screenshots/tutorial-2.png" width=280 alt="tutorial-2"> <img src="screenshots/tutorial-3.png" width=280 alt="tutorial-3"> <img src="screenshots/tutorial-4.png" width=280 alt="tutorial-4"> <img src="screenshots/tutorial-5.png" width=280 alt="tutorial-5">

