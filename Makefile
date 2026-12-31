SHELL := /bin/bash
.DEFAULT_GOAL := debug

ROOT_DIR          := $(CURDIR)
BUILD_DIR         := $(ROOT_DIR)/.build
TMP_BASE          := $(BUILD_DIR)/tmp
FAKE_HOME         := $(BUILD_DIR)/user-home
OUT_DIR           := $(BUILD_DIR)/out

JAVA_SRC          := $(ROOT_DIR)/MusicPlayer.java
MANIFEST          := $(ROOT_DIR)/AndroidManifest.xml
CHANGELOG_FILE    := $(ROOT_DIR)/CHANGELOG.md

JDK_DIR           := $(BUILD_DIR)/jdk
JDK_URL           := https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse?project=jdk

ANDROID_HOME      ?= $(BUILD_DIR)/android-sdk
ANDROID_USER_HOME := $(BUILD_DIR)/android-user-home
CMDLINE_DIR       := $(ANDROID_HOME)/cmdline-tools/latest
CMDLINE_URL       := https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
SDKMANAGER        := $(CMDLINE_DIR)/bin/sdkmanager
ADB               := $(ANDROID_HOME)/platform-tools/adb

COMPILE_SDK       := 35
MIN_SDK           := 26
TARGET_SDK        := 35
VERSION_CODE      := 40300
VERSION_NAME      := 4.3.0
BUILD_TOOLS       := 35.0.0

BUILD_TOOLS_DIR   := $(ANDROID_HOME)/build-tools/$(BUILD_TOOLS)
AAPT2             := $(BUILD_TOOLS_DIR)/aapt2
ZIPALIGN          := $(BUILD_TOOLS_DIR)/zipalign
D8_JAR            := $(BUILD_TOOLS_DIR)/lib/d8.jar
APKSIGNER_JAR     := $(BUILD_TOOLS_DIR)/lib/apksigner.jar
ANDROID_JAR       := $(ANDROID_HOME)/platforms/android-$(COMPILE_SDK)/android.jar

MAX_HEAP          := 384m

KEYSTORE          ?= $(BUILD_DIR)/debug.keystore
KEY_ALIAS         ?= androiddebugkey
STORE_PASS        ?= android
KEY_PASS          ?= android

DEBUG_APK         := $(OUT_DIR)/app-debug.apk
RELEASE_APK       := $(OUT_DIR)/app-release.apk

JAVA_HOME_AUTO     = $(shell if [ -x "$(JDK_DIR)/bin/javac" ]; then echo "$(JDK_DIR)"; elif [ -n "$$JAVA_HOME" ] && [ -x "$$JAVA_HOME/bin/javac" ]; then echo "$$JAVA_HOME"; elif command -v javac >/dev/null 2>&1; then dirname $$(dirname $$(readlink -f $$(command -v javac))); fi)

.PHONY: help setup init-dirs install-jdk install-sdk ensure-tools keystore build debug release install log clean distclean

help:
	@echo "Músicas v$(VERSION_NAME) (Diretório plano / sem Gradle)"
	@grep -E '^[a-zA-Z_-]+:$$' $(MAKEFILE_LIST) | awk -F: '{printf "  %s\n", $$1}'

init-dirs:
	@mkdir -p "$(BUILD_DIR)" "$(TMP_BASE)" "$(FAKE_HOME)/.android" "$(ANDROID_HOME)" "$(ANDROID_USER_HOME)" "$(OUT_DIR)"

setup: init-dirs install-jdk install-sdk keystore

install-jdk: init-dirs
	@if [ ! -x "$(JDK_DIR)/bin/javac" ]; then \
		if [ -n "$(JAVA_HOME_AUTO)" ] && [ -x "$(JAVA_HOME_AUTO)/bin/javac" ]; then \
			echo "==> Usando JDK existente em: $(JAVA_HOME_AUTO)"; \
		else \
			TMP_TAR=$$(mktemp -p "$(TMP_BASE)" jdk17-XXXXXX.tar.gz); \
			TMP_EXT=$$(mktemp -d -p "$(TMP_BASE)" jdk17-XXXXXX); \
			trap 'rm -rf "$$TMP_TAR" "$$TMP_EXT"' EXIT; \
			curl -fL --retry 3 -o "$$TMP_TAR" "$(JDK_URL)"; \
			tar -xzf "$$TMP_TAR" -C "$$TMP_EXT"; \
			EXTRACTED=$$(find "$$TMP_EXT" -mindepth 1 -maxdepth 1 -type d | head -n 1); \
			rm -rf "$(JDK_DIR)"; \
			mv "$$EXTRACTED" "$(JDK_DIR)"; \
		fi; \
	fi

install-sdk: init-dirs install-jdk
	@if [ ! -x "$(SDKMANAGER)" ]; then \
		mkdir -p "$(ANDROID_HOME)/cmdline-tools"; \
		TMP_ZIP=$$(mktemp -p "$(TMP_BASE)" cmdline-XXXXXX.zip); \
		TMP_DIR=$$(mktemp -d -p "$(TMP_BASE)" cmdline-XXXXXX); \
		trap 'rm -rf "$$TMP_ZIP" "$$TMP_DIR"' EXIT; \
		curl -fL --retry 3 -o "$$TMP_ZIP" "$(CMDLINE_URL)"; \
		unzip -q -o "$$TMP_ZIP" -d "$$TMP_DIR"; \
		rm -rf "$(CMDLINE_DIR)"; \
		mv "$$TMP_DIR/cmdline-tools" "$(CMDLINE_DIR)"; \
	fi
	@if [ ! -f "$(ANDROID_JAR)" ] || [ ! -x "$(AAPT2)" ]; then \
		JAVA_HOME="$(JAVA_HOME_AUTO)"; \
		export JAVA_HOME HOME="$(FAKE_HOME)" TMPDIR="$(TMP_BASE)" ANDROID_HOME="$(ANDROID_HOME)" ANDROID_SDK_ROOT="$(ANDROID_HOME)" ANDROID_USER_HOME="$(ANDROID_USER_HOME)"; \
		yes | "$(SDKMANAGER)" --sdk_root="$(ANDROID_HOME)" --licenses >/dev/null || true; \
		"$(SDKMANAGER)" --sdk_root="$(ANDROID_HOME)" "platform-tools" "platforms;android-$(COMPILE_SDK)" "build-tools;$(BUILD_TOOLS)"; \
	fi

ensure-tools: install-jdk install-sdk

keystore: ensure-tools
	@if [ ! -f "$(KEYSTORE)" ]; then \
		JAVA_HOME="$(JAVA_HOME_AUTO)"; \
		HOME="$(FAKE_HOME)" TMPDIR="$(TMP_BASE)" "$$JAVA_HOME/bin/keytool" \
			-J-Xmx$(MAX_HEAP) -J-Duser.home="$(FAKE_HOME)" \
			-genkeypair -keystore "$(KEYSTORE)" -storepass "$(STORE_PASS)" -keypass "$(KEY_PASS)" \
			-alias "$(KEY_ALIAS)" -keyalg RSA -keysize 2048 -validity 10000 \
			-dname "CN=Músicas Debug,O=Músicas,C=BR"; \
	fi

build: debug

define write_res
	@mkdir -p "$(1)/values" "$(1)/drawable" "$(1)/xml" "$(1)/raw"
	@printf '%s\n' \
		'<?xml version="1.0" encoding="utf-8"?>' \
		'<resources>' \
		'    <string name="app_name">Músicas</string>' \
		'    <style name="Theme.MusicPlayer" parent="@android:style/Theme.DeviceDefault.NoActionBar">' \
		'        <item name="android:windowBackground">#19181A</item>' \
		'        <item name="android:windowNoTitle">true</item>' \
		'        <item name="android:windowActionBar">false</item>' \
		'    </style>' \
		'</resources>' \
		> "$(1)/values/app.xml"
	@printf '%s\n' \
		'<?xml version="1.0" encoding="utf-8"?>' \
		'<vector xmlns:android="http://schemas.android.com/apk/res/android"' \
		'    android:width="108dp"' \
		'    android:height="108dp"' \
		'    android:viewportWidth="108"' \
		'    android:viewportHeight="108">' \
		'    <path android:fillColor="#19181A" android:pathData="M0,0h108v108h-108z" />' \
		'    <path android:fillColor="#2D2A2E" android:pathData="M24,18h60a6,6 0 0 1 6,6v60a6,6 0 0 1 -6,6h-60a6,6 0 0 1 -6,-6v-60a6,6 0 0 1 6,-6z" />' \
		'    <path android:fillColor="#FFD866" android:pathData="M46,34v29.2c-2.1,-1.1 -4.6,-1.7 -7.2,-1.4 -5.7,0.7 -10,5.6 -9.8,11.3 0.2,6.1 5.3,10.9 11.4,10.9 6.3,0 11.4,-5.1 11.4,-11.4v-24.4l21,-5.2v15.2c-2.1,-1.1 -4.6,-1.7 -7.2,-1.4 -5.7,0.7 -10,5.6 -9.8,11.3 0.2,6.1 5.3,10.9 11.4,10.9 6.3,0 11.4,-5.1 11.4,-11.4v-39.6z" />' \
		'</vector>' \
		> "$(1)/drawable/ic_launcher.xml"
	@printf '%s\n' \
		'<?xml version="1.0" encoding="utf-8"?>' \
		'<vector xmlns:android="http://schemas.android.com/apk/res/android"' \
		'    android:width="24dp"' \
		'    android:height="24dp"' \
		'    android:viewportWidth="24"' \
		'    android:viewportHeight="24">' \
		'    <path android:fillColor="#FFFFFF" android:pathData="M12,3v10.55c-0.59,-0.34 -1.27,-0.55 -2,-0.55 -2.21,0 -4,1.79 -4,4s1.79,4 4,4 4,-1.79 4,-4V7h4V3h-6z" />' \
		'</vector>' \
		> "$(1)/drawable/ic_notification.xml"
	@printf '%s\n' \
		'<?xml version="1.0" encoding="utf-8"?>' \
		'<full-backup-content>' \
		'    <include domain="sharedpref" path="musicplayer_prefs.xml" />' \
		'</full-backup-content>' \
		> "$(1)/xml/backup_rules.xml"
	@printf '%s\n' \
		'<?xml version="1.0" encoding="utf-8"?>' \
		'<data-extraction-rules>' \
		'    <cloud-backup>' \
		'        <include domain="sharedpref" path="musicplayer_prefs.xml" />' \
		'    </cloud-backup>' \
		'    <device-transfer>' \
		'        <include domain="sharedpref" path="musicplayer_prefs.xml" />' \
		'    </device-transfer>' \
		'</data-extraction-rules>' \
		> "$(1)/xml/data_extraction_rules.xml"
	@if [ -f "$(CHANGELOG_FILE)" ]; then \
		cp "$(CHANGELOG_FILE)" "$(1)/raw/changelog.md"; \
	else \
		printf '# Changelog\n\nSem registros.\n' > "$(1)/raw/changelog.md"; \
	fi
endef

define run_apk_pipeline
	$(call write_res,$(OUT_DIR)/$(1)/res)
	@set -euo pipefail; \
	JAVA_HOME="$(JAVA_HOME_AUTO)"; \
	export HOME="$(FAKE_HOME)" TMPDIR="$(TMP_BASE)" ANDROID_USER_HOME="$(ANDROID_USER_HOME)"; \
	WORK="$(OUT_DIR)/$(1)"; \
	mkdir -p "$$WORK/gen" "$$WORK/classes" "$$WORK/dex"; \
	"$(AAPT2)" compile --dir "$$WORK/res" -o "$$WORK/compiled_res.zip"; \
	"$(AAPT2)" link -o "$$WORK/base.apk" -I "$(ANDROID_JAR)" --manifest "$(MANIFEST)" \
		--java "$$WORK/gen" --min-sdk-version "$(MIN_SDK)" --target-sdk-version "$(TARGET_SDK)" \
		--version-code "$(VERSION_CODE)" --version-name "$(VERSION_NAME)" --auto-add-overlay \
		$(3) "$$WORK/compiled_res.zip"; \
	find "$$WORK/gen" -name '*.java' > "$$WORK/sources.txt"; \
	echo "$(JAVA_SRC)" >> "$$WORK/sources.txt"; \
	"$$JAVA_HOME/bin/javac" -J-Xmx$(MAX_HEAP) -J-Djava.io.tmpdir="$(TMP_BASE)" \
		-encoding UTF-8 --release 17 -cp "$(ANDROID_JAR)" -d "$$WORK/classes" @"$$WORK/sources.txt"; \
	"$$JAVA_HOME/bin/jar" -J-Xmx128m cf "$$WORK/classes.jar" -C "$$WORK/classes" .; \
	"$$JAVA_HOME/bin/java" -Xmx$(MAX_HEAP) -Djava.io.tmpdir="$(TMP_BASE)" \
		-cp "$(D8_JAR)" com.android.tools.r8.D8 --min-api "$(MIN_SDK)" $(4) \
		--lib "$(ANDROID_JAR)" --output "$$WORK/dex" "$$WORK/classes.jar"; \
	cp "$$WORK/base.apk" "$$WORK/unaligned.apk"; \
	(cd "$$WORK/dex" && zip -q -j -u "$$WORK/unaligned.apk" classes*.dex); \
	"$(ZIPALIGN)" -f -p 4 "$$WORK/unaligned.apk" "$$WORK/aligned.apk"; \
	"$$JAVA_HOME/bin/java" -Xmx$(MAX_HEAP) -Djava.io.tmpdir="$(TMP_BASE)" -Duser.home="$(FAKE_HOME)" \
		-jar "$(APKSIGNER_JAR)" sign --ks "$(KEYSTORE)" --ks-key-alias "$(KEY_ALIAS)" \
		--ks-pass "pass:$(STORE_PASS)" --key-pass "pass:$(KEY_PASS)" --out "$(2)" "$$WORK/aligned.apk"; \
	"$$JAVA_HOME/bin/java" -Xmx$(MAX_HEAP) -jar "$(APKSIGNER_JAR)" verify "$(2)"; \
	echo "==> APK ($(1)) pronto em: $(2)"
endef

debug: keystore
	$(call run_apk_pipeline,debug,$(DEBUG_APK),--debug-mode,--debug)

release: ensure-tools
	$(call run_apk_pipeline,release,$(RELEASE_APK),,--release)

install: debug
	HOME="$(FAKE_HOME)" ANDROID_USER_HOME="$(ANDROID_USER_HOME)" "$(ADB)" install -r "$(DEBUG_APK)"

log:
	HOME="$(FAKE_HOME)" ANDROID_USER_HOME="$(ANDROID_USER_HOME)" "$(ADB)" logcat -s AndroidRuntime:E MusicPlayer:*

clean:
	@rm -rf "$(OUT_DIR)" "$(TMP_BASE)"

distclean: clean
	@rm -rf "$(BUILD_DIR)"
