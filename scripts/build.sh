#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build/classes build/test-classes dist
javac --release 17 -encoding UTF-8 -d build/classes src/main/java/daftar/*.java
cp -R src/main/resources/. build/classes/
jar --create --file dist/Daftar.jar --manifest manifest.mf -C build/classes .
javac --release 17 -encoding UTF-8 -cp build/classes -d build/test-classes src/test/java/daftar/*.java
java -cp build/classes:build/test-classes:dist/lib/hsqldb.jar daftar.SelfTest --hsql
java -cp build/classes:build/test-classes:dist/lib/hsqldb.jar daftar.UpgradeTest

java -cp build/classes:build/test-classes:dist/lib/hsqldb.jar daftar.DueRangeTest
