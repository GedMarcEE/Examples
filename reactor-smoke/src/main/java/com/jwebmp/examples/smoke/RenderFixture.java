package com.jwebmp.examples.smoke;

import com.jwebmp.core.base.html.Div;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class RenderFixture {
    private RenderFixture() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: RenderFixture <output.html>");
        }

        Path output = Path.of(args[0]).toAbsolutePath();
        Files.createDirectories(output.getParent());

        Div<?, ?, ?, ?, ?> content = new Div<>("JWebMP reactor smoke");
        content.setID("reactor-smoke");
        Files.writeString(output, "<!doctype html>\n"
                + "<html lang=\"en\"><head><meta charset=\"utf-8\"><title>JWebMP reactor</title></head>\n"
                + "<body>" + content.toTinyString() + "</body></html>\n");
    }
}
