package com.jwebmp.examples.gallery;

import com.jwebmp.plugins.fontawesome5.options.IconVariant;
import com.jwebmp.plugins.fontawesome5pro.FontAwesomeClassicIcons;
import com.jwebmp.webawesome.components.select.WaSelectOption;
import com.jwebmp.webawesomepro.components.combobox.WaCombobox;
import com.jwebmp.webawesomepro.components.page.faicon.WaIconFA;
import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public final class Gallery {
    private static String kit(String variable) {
        String code = System.getenv(variable);
        if (code == null || !code.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Set " + variable + " to the approved kit");
        }
        return code;
    }

    public static void main(String[] args) throws Exception {
        var icon = new WaIconFA<>(FontAwesomeClassicIcons.house, IconVariant.Light);
        icon.setID("house");
        var picker = new WaCombobox<>("Delivery city");
        picker.setID("city");
        picker.add(new WaSelectOption<>().setValue("cpt").setText("Cape Town"));
        picker.add(new WaSelectOption<>().setValue("dur").setText("Durban"));
        String page = """
                <!doctype html><html lang="en" data-fa-kit-code="%s"><head>
                <meta charset="utf-8"><title>Delivery city</title>
                <script src="https://kit.webawesome.com/%s.js" crossorigin="anonymous"></script>
                </head><body><main>%s%s</main></body></html>
                """.formatted(kit("FONT_AWESOME_PRO_KIT"), kit("WEB_AWESOME_PRO_KIT"),
                        icon.toTinyString(), picker.toTinyString());
        byte[] bytes = page.getBytes(StandardCharsets.UTF_8);
        var server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        server.createContext("/", request -> {
            try (request) {
                if (!request.getRequestURI().getPath().equals("/")) {
                    request.sendResponseHeaders(404, -1);
                    return;
                }
                request.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
                request.getResponseHeaders().set("Cache-Control", "no-store");
                request.sendResponseHeaders(200, bytes.length);
                request.getResponseBody().write(bytes);
            }
        });
        Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(0)));
        server.start();
        System.out.println("Gallery http://localhost:" + server.getAddress().getPort());
    }
}
