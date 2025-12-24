# gstreamer-android-samples

## About the Project 💡

This project collects all Gstreamer android tutorials from **[Gstreamer official site](https://gstreamer.freedesktop.org/documentation/tutorials/android/index.html?gi-language=c#)** and add support for newer SDK version and fully translate into **[Kotlin](https://developer.android.com/kotlin/first)**.

🚀**Technical specification**:
* Gradle distribution and build tool version: **[8.13](https://docs.gradle.org/8.13/release-notes.html)**
* Gstreamer version: **[gstreamer-1.0-android-universal-1.26.8](https://gstreamer.freedesktop.org/data/pkg/android/1.26.8)**


## Build instruction ⛏
1. Open this [link](https://gstreamer.freedesktop.org/data/pkg/android/1.26.8) and download the binaries for Gstreamer android 1.26.8

<img src="screenshots/gstreamer-download.png" alt="gstreamer-download">

2. Copy the path to the downloaded Gstreamer root folder and replace the GSTREAMER_ROOT_ANDROID property in jni/Android.mk files in every tutorial module

<img src="screenshots/update-makefile.png" alt="gstreamer-download">

3. Now select one from the configurations list and run it!

<img src="screenshots/run.png" alt="run">

⚠**Note**: The first run for each module usually takes longer for building the native libraries. Stay tuned!🙂

## Screenshots 🖼️

<img src="screenshots/tutorial-1.png" width=280 alt="tutorial-1"> <img src="screenshots/tutorial-2.png" width=280 alt="tutorial-2"> <img src="screenshots/tutorial-3.png" width=280 alt="tutorial-3"> <img src="screenshots/tutorial-4.png" width=280 alt="tutorial-4"> <img src="screenshots/tutorial-5.png" width=280 alt="tutorial-5">

