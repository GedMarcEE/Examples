#!/usr/bin/env bash
set -euo pipefail
root=$(cd "$(dirname "$0")/.." && pwd)
evidence=$(realpath -m "${1:?Pass the evidence directory}")
fixture=${2:?Pass the pinned DevelopmentSuite tools/native-fixtures/fixture.py}
graal=${JAVA_HOME:?Set JAVA_HOME to pinned GraalVM}
target="$root/rabbit-events/target"
entries=("$target/rabbit-events.jar" "$target"/lib/*.jar)
classpath=$(IFS=:; echo "${entries[*]}")
main=com.jwebmp.examples.orders.Orders
mkdir -p "$evidence"
scratch=$(mktemp -d)
trap 'rm -rf -- "$scratch"' EXIT
mkdir "$scratch/trace"
python3 "$fixture" --evidence "$evidence/jvm-fixture" rabbitmq -- python3 "$root/tools/verify-orders.py" \
    "$evidence/jvm.log" "$graal/bin/java" "-agentlib:native-image-agent=config-merge-dir=$scratch/trace" -cp "$classpath" "$main"
"$graal/bin/native-image" -Ob -march=compatibility --parallelism=4 -J-Xmx5g \
    --features=com.guicedee.nativeimage.GuiceNativeFeature \
    --initialize-at-build-time=io.github.classgraph.vfs.VfsFileSystemProvider --initialize-at-run-time=io.netty \
    "-H:ConfigurationFileDirectories=$scratch/trace" -cp "$classpath" -o "$evidence/orders" "$main"
python3 "$fixture" --evidence "$evidence/native-fixture" rabbitmq -- python3 "$root/tools/verify-orders.py" \
    "$evidence/native.log" "$evidence/orders"
sha256sum "$target/rabbit-events.jar" "$evidence/orders" > "$evidence/sha256.txt"
