#!/usr/bin/env bash
set -euo pipefail
root=$(cd "$(dirname "$0")/.." && pwd)
target="$root/core-vertx/target"
graal=${JAVA_HOME:?Set JAVA_HOME to the pinned GraalVM}
evidence=$(realpath -m "${1:?Pass an evidence directory}")
mkdir -p "$evidence"
scratch=$(mktemp -d)
trace="$scratch/trace"
mkdir "$trace"
trap 'rm -rf -- "$scratch"' EXIT
entries=("$target/core-vertx.jar" "$target"/lib/*.jar)
classpath=$(IFS=:; echo "${entries[*]}")
main=com.jwebmp.examples.hello.HelloApplication
python3 "$root/tools/verify-web-app.py" "$root/core-vertx/browser/verify.mjs" "$evidence/jvm.log" "$graal/bin/java" \
    "-agentlib:native-image-agent=config-output-dir=$trace" -cp "$classpath" "$main"
"$graal/bin/native-image" -Ob -march=compatibility --parallelism=4 -J-Xmx5g \
    --features=com.guicedee.nativeimage.GuiceNativeFeature \
    --initialize-at-build-time=io.github.classgraph.vfs.VfsFileSystemProvider --initialize-at-run-time=io.netty \
    "-H:ConfigurationFileDirectories=$trace" -cp "$classpath" -o "$evidence/core-vertx" "$main"
python3 "$root/tools/verify-web-app.py" "$root/core-vertx/browser/verify.mjs" "$evidence/native.log" "$evidence/core-vertx"
module=com.jwebmp.examples.hello
"$graal/bin/jlink" --module-path "$graal/jmods:$target/lib:$target/core-vertx.jar" \
    --add-modules "$module" --launcher "hello=$module/$main" --strip-debug --no-header-files --no-man-pages \
    --output "$scratch/linked"
python3 "$root/tools/verify-web-app.py" "$root/core-vertx/browser/verify.mjs" "$evidence/linked.log" "$scratch/linked/bin/hello"
tar -czf "$evidence/core-vertx-linked.tar.gz" -C "$scratch" linked
sha256sum "$evidence/core-vertx-linked.tar.gz" "$target/core-vertx.jar" "$evidence/core-vertx" | tee "$evidence/sha256.txt"
