package com.jwebmp.examples.smoke.tests;

import com.jwebmp.examples.smoke.RenderFixture;
import com.jwebmp.testing.BaseTest;
import com.jwebmp.testing.services.ITestInstanceInitializerService;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class RenderFixtureTest extends BaseTest {
    private boolean initialized;

    public static final class Initializer implements ITestInstanceInitializerService<Initializer> {
        @Override
        public void initialize(BaseTest test) {
            if (test instanceof RenderFixtureTest fixture) {
                fixture.initialized = true;
            }
        }
    }

    @Test
    void rendersAfterTestlibDiscovery(@TempDir Path output) throws Exception {
        assertTrue(initialized, "Expected the testlib initializer to run before the test");
        Path html = output.resolve("index.html");
        RenderFixture.main(new String[] {html.toString()});
        assertTrue(Files.readString(html).contains("id=\"reactor-smoke\""));
    }
}
