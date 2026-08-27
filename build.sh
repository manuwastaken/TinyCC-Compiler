#!/bin/bash
set -eu

mkdir -p bin
find "$PWD/src" -name '*.java' > bin/sources.txt
javac -cp "libs/*" -sourcepath src -d bin/ -encoding utf-8 -g @bin/sources.txt
# to execute
# java -cp "bin:libs/*" <main class>