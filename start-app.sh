#!/bin/sh
set -eu
cd "$(dirname "$0")"
exec sh ./gradlew --console=plain -q run
