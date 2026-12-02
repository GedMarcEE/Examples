package com.jwebmp.examples.hello;

import com.jwebmp.core.Page;
import com.jwebmp.core.annotations.PageConfiguration;
import com.jwebmp.core.base.html.Div;
import com.jwebmp.core.base.html.Script;

@PageConfiguration(url = "/hello")
public class HelloPage extends Page<HelloPage> {
    public HelloPage() {
        super("Hello JWebMP");
        Div<?, ?, ?, ?, ?> message = new Div<>("Waiting for the server event");
        message.setID("greeting");
        getBody().add(message);
        getBody().add(new Script<>("/assets/hello.js"));
    }
}
