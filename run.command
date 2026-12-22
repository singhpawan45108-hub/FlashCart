#!/bin/bash
set -eu
cd "$(dirname "$0")"
if [ -d /opt/homebrew/opt/openjdk@17 ]; then
    export JAVA_HOME=/opt/homebrew/opt/openjdk@17
    export PATH="$JAVA_HOME/bin:/opt/homebrew/bin:$PATH"
fi
if [ ! -f target/flashcart-1.0.0.jar ]; then
    mvn package
fi
exec java -jar target/flashcart-1.0.0.jar --server.address=127.0.0.1
