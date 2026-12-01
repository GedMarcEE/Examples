# JWebMP Examples

Runnable JWebMP examples and native-image verification fixtures.

The [component and plugin inventory](docs/inventory.md) maps the pinned JWebMP
artifacts to planned examples, observable results and required fixtures.
[The reactor work](https://github.com/JWebMP/Examples/issues/2) establishes the
build and launch commands for the runnable examples.

## Build and verify the examples reactor

The Maven 4 wrapper uses JDK 25 and imports the JWebMP and Guiced BOMs. The initial `reactor-smoke` project uses JWebMP's `Div` to render a static HTML fixture. Maven generates and packages the asset as `frontend/index.html`. The fixture carries its own Native Image metadata for the ClassGraph NIO provider and Netty initialization. The [Core and Vert.x examples](https://github.com/JWebMP/Examples/issues/3) add the application and server lifecycles.

On Linux x86-64, set `JAVA_HOME` to GraalVM Community JDK 25.0.5.1 and install Git, Bash, GCC, the libc and zlib development headers, unzip and GNU coreutils. From a standalone Examples checkout, run:

```sh
tools/verify-reactor.sh "$(mktemp -d)"
```

The verifier bootstraps the required public Guiced and JWebMP projects from the [pinned DevelopmentSuite revision](tools/candidate.txt) into an empty temporary Maven repository. It builds the examples with Maven Wrapper 4.0.0-rc-7, compares the JVM asset and the native executable's output with the packaged asset, and records the commands, versions, artifact hashes and cleanup. [Verify examples reactor](.github/workflows/verify-reactor.yml) runs the same command on Ubuntu 24.04 and uploads the evidence.

After verification, run the generated fixture from the repository root. The JAR and its dependencies remain in the ignored Maven output directory. Set `evidence` to the directory supplied to the verifier.

```sh
"$JAVA_HOME/bin/java" -cp 'reactor-smoke/target/reactor-smoke.jar:reactor-smoke/target/lib/*' \
  com.jwebmp.examples.smoke.RenderFixture /tmp/jwebmp-jvm.html

"$evidence/reactor-smoke" /tmp/jwebmp-native.html
cmp /tmp/jwebmp-jvm.html /tmp/jwebmp-native.html
```

DevelopmentSuite tracks this repository at `JWebMP/examples`. Use `git submodule update --init --recursive` in a clean DevelopmentSuite checkout with access to its submodules, then compare `git ls-tree HEAD JWebMP/examples` with `git -C JWebMP/examples rev-parse HEAD`. The [reactor issue](https://github.com/JWebMP/Examples/issues/2) tracks the matching DevSuite gitlink update.
