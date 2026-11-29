# Android 빌드·테스트 (iOS native/ios/Makefile과 같은 모양)
build:
	./gradlew :app:assembleDebug --quiet

test:
	./gradlew :app:testDebugUnitTest --quiet

release:
	./gradlew :app:bundleRelease

clean:
	./gradlew clean

.PHONY: build test release clean
