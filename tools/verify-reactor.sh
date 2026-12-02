#!/usr/bin/env bash
set -euo pipefail

root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
mkdir -p "${1:?Pass an evidence directory}"
evidence=$(cd -- "$1" && pwd)
scratch=$(mktemp -d)
cleanup() {
    local status=$?
    if rm -rf -- "$scratch" && [[ ! -e "$scratch" ]]; then
        printf 'Temporary sources and Maven repositories removed. Exit status %s.\n' "$status" > "$evidence/cleanup.txt"
    else
        printf 'Temporary sources or Maven repositories could not be removed.\n' > "$evidence/cleanup.txt"
        status=1
    fi
    exit "$status"
}
trap cleanup EXIT

run() {
    printf '+ '
    printf '%q ' "$@"
    printf '\n'
    "$@"
}

: "${JAVA_HOME:?Set JAVA_HOME to GraalVM JDK 25}"
export PATH="$JAVA_HOME/bin:$PATH"
export MAVEN_USER_HOME="$scratch/wrapper"
export MAVEN_SKIP_RC=1
unset MAVEN_OPTS MAVEN_ARGS MVNW_REPOURL MVNW_USERNAME MVNW_PASSWORD JAVA_TOOL_OPTIONS JDK_JAVA_OPTIONS _JAVA_OPTIONS
mkdir "$scratch/maven"

candidate=$(<"$root/tools/candidate.txt")
candidate_url=https://github.com/GuicedEE/DevelopmentSuite.git
suite="$scratch/candidate"
main_class=com.jwebmp.examples.smoke.RenderFixture
settings="$root/tools/central-settings.xml"
submodules=(
    GuicedEE/bom GuicedEE/parent GuicedEE/services GuicedEE/client GuicedEE/vertx GuicedEE/inject
    JWebMP/plugins/{easing,fontawesome,webawesome,java-generator,java-generator-client,tsclient,weather-icons,angular,angular-forms,angular-graphql,angular-material}
    GuicedEE/web GuicedEE/representations JWebMP/bom JWebMP/parent JWebMP/client JWebMP/testlib JWebMP/core JWebMP/vertx
)
maven=("$root/mvnw" -B -ntp -s "$settings" -is "$settings" "-Dmaven.repo.local=$scratch/maven")

{
    printf 'Examples %s\n' "$(git -C "$root" rev-parse HEAD)"
    printf 'DevSuite candidate %s\n' "$candidate"
    if [[ -n ${GITHUB_RUN_ID:-} ]]; then
        printf 'Run %s/%s/actions/runs/%s (attempt %s)\n' "$GITHUB_SERVER_URL" "$GITHUB_REPOSITORY" "$GITHUB_RUN_ID" "$GITHUB_RUN_ATTEMPT"
    else
        printf 'Local run %s\n' "$(date -u +%Y%m%dT%H%M%SZ)"
    fi
    run uname -srm
    run java -version
    run native-image --version
    run gcc --version
    run "$root/mvnw" --version
} 2>&1 | tee "$evidence/toolchain.log"

{
    run git clone --no-checkout --filter=blob:none "$candidate_url" "$suite"
    run git -C "$suite" checkout --detach "$candidate"
    run git -C "$suite" submodule update --init --checkout --recursive --jobs 8 -- "${submodules[@]}"
    git -C "$suite" submodule status --recursive -- "${submodules[@]}" | tee "$evidence/candidate-pins.txt"
    if grep -qE '^[-+U]' "$evidence/candidate-pins.txt"; then
        printf 'The dependency submodules must match the pinned candidate.\n' >&2
        exit 1
    fi
    for module in vertx plugins/java-generator; do
        name=${module##*/}
        revision=$(<"$root/tools/$name-candidate.txt")
        run git -C "$suite/JWebMP/$module" fetch --depth=1 origin "$revision"
        run git -C "$suite/JWebMP/$module" checkout --detach "$revision"
        git -C "$suite/JWebMP/$module" rev-parse HEAD > "$evidence/jwebmp-$name.txt"
    done
} 2>&1 | tee "$evidence/candidate-sources.log"

(
    cd "$suite"
    cp "$root/tools/dependency-reactor.xml" .jwebmp-examples-dependencies.xml
    dependencies=(-Dmaven.test.skip=true -Dmaven.javadoc.skip=true -Dgpg.skip=true -Dspotless.skip=true)
    run "${maven[@]}" "${dependencies[@]}" -f GuicedEE/services/Maven/flatten-maven-plugin/pom.xml install
    run "${maven[@]}" "${dependencies[@]}" -Pguicedee-boms,jwebmp-boms install
    run "${maven[@]}" "${dependencies[@]}" -f .jwebmp-examples-dependencies.xml -pl JWebMP/plugins/java-generator,JWebMP/plugins/angular-maven-plugin,JWebMP/plugins/angular-forms,JWebMP/plugins/angular-graphql,JWebMP/plugins/angular-material,GuicedEE/native-image -am -T 4 install
) 2>&1 | tee "$evidence/candidate-build.log"

(
    cd "$root"
    HTTP_ENABLED=false HTTPS_ENABLED=false run "${maven[@]}" clean verify
) 2>&1 | tee "$evidence/reactor.log"

target="$root/reactor-smoke/target"
jar="$target/reactor-smoke.jar"
classpath_entries=("$jar" "$target/lib/"*.jar)
classpath=$(IFS=:; printf '%s' "${classpath_entries[*]}")
native="$evidence/reactor-smoke"
cd "$scratch"
{
    run timeout 30s java -cp "$classpath" "$main_class" "$evidence/jvm.html"
    run timeout 30s java -cp "$classpath" "$main_class" "$scratch/jvm-repeat.html"
    run cmp "$evidence/jvm.html" "$scratch/jvm-repeat.html"
    run grep -F 'id="reactor-smoke"' "$evidence/jvm.html"
    run grep -F 'JWebMP reactor smoke' "$evidence/jvm.html"
    run cmp "$evidence/jvm.html" "$target/classes/frontend/index.html"
    run jar tf "$jar" | grep -x 'frontend/index.html'
} 2>&1 | tee "$evidence/jvm.log"

{
    run timeout 10m native-image -Ob -march=compatibility --parallelism=2 -J-Xmx4g -cp "$classpath" -o "$native" "$main_class"
    run timeout 30s "$native" "$evidence/native.html"
    run cmp "$evidence/jvm.html" "$evidence/native.html"
} 2>&1 | tee "$evidence/native.log"

cp "$jar" "$evidence/"
(
    cd "$evidence"
    sha256sum reactor-smoke.jar reactor-smoke jvm.html native.html > sha256.txt
)

(
    cd "$root/core-vertx/browser"
    run node --version
    run npm --version
    run npm ci --ignore-scripts --no-fund --no-audit
    run ./node_modules/.bin/playwright install chromium --only-shell
    run "$root/tools/build-core-vertx.sh" "$evidence/hello"
    run "$root/tools/build-angular-catalog.sh" "$evidence/catalog"
) 2>&1 | tee "$evidence/core-vertx.log"
