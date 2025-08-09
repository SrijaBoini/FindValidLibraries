# Makefile for building and running the Android project

.PHONY: build clean install run

build:
	./gradlew assembleDebug

clean:
	./gradlew clean

install:
	adb install -r app/build/outputs/apk/debug/app-debug.apk

run:
	adb shell am start -n com.example.findvalidlibraries/.MainActivity
