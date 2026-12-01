#!/bin/sh
set -eu
cd "$(dirname "$0")"
printf '%s\n' 'Preparing Gym Class Manager...' 'The first build may take longer while dependencies are downloaded.'
sh ./gradlew --console=plain installDist
printf '\n%s\n' 'Starting Gym Class Manager...'
exec sh ./build/install/gym-class-manager/bin/gym-class-manager
