#!/bin/bash
set -e
cd ~/workspace/android-build
export JAVA_HOME=$PWD/jdk17
export PATH=$JAVA_HOME/bin:$PATH
BT=$PWD/sdk/build-tools/34.0.0
AJAR=$PWD/sdk/platforms/android-34/android.jar
APP=bike-run-app
rm -rf $APP/build && mkdir -p $APP/build/classes $APP/build/dex $APP/build/res-compiled
$BT/aapt2 compile --dir $APP/res -o $APP/build/res-compiled/res.zip
$BT/aapt2 link -o $APP/build/unsigned.apk -I $AJAR --manifest $APP/AndroidManifest.xml $APP/build/res-compiled/res.zip --auto-add-overlay --version-code 6 --version-name 1.5 --min-sdk-version 24 --target-sdk-version 34
javac -encoding UTF-8 -source 17 -target 17 -cp $AJAR -d $APP/build/classes $APP/src/com/bikerun/app/*.java
$BT/d8 --lib $AJAR --output $APP/build/dex $(find $APP/build/classes -name '*.class')
cd $APP/build/dex && zip -q ../unsigned.apk classes.dex && cd ~/workspace/android-build
$BT/zipalign -f -p 4 $APP/build/unsigned.apk $APP/build/aligned.apk
mkdir -p ~/workspace/your_files/bike-run
$BT/apksigner sign --ks debug.keystore --ks-pass pass:${KEYSTORE_PASS:-android} --key-pass pass:${KEYSTORE_PASS:-android} --out ~/workspace/your_files/bike-run/Bike-Run.apk $APP/build/aligned.apk
echo BUILD_OK
