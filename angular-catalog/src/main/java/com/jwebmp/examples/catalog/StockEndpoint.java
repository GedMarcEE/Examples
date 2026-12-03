package com.jwebmp.examples.catalog;

import com.guicedee.vertx.web.spi.VertxRouterConfigurator;
import graphql.ExecutionInput;
import graphql.GraphQL;
import graphql.schema.idl.RuntimeWiring;
import graphql.schema.idl.SchemaGenerator;
import graphql.schema.idl.SchemaParser;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;

public final class StockEndpoint implements VertxRouterConfigurator<StockEndpoint> {
    @Override
    public Router builder(Router router) {
        var types = new SchemaParser().parse("type Query { availability(id: ID!): String! }");
        var wiring = RuntimeWiring.newRuntimeWiring().type("Query", query -> query.dataFetcher("availability", env -> {
            if ("notebook".equals(env.getArgument("id"))) {
                return "12 notebooks available";
            }
            throw new IllegalArgumentException("Unknown product");
        })).build();
        var graph = GraphQL.newGraphQL(new SchemaGenerator().makeExecutableSchema(types, wiring)).build();
        router.post("/graphql").consumes("application/json").handler(ctx -> {
            var request = ctx.body().asJsonObject();
            var input = ExecutionInput.newExecutionInput().query(request.getString("query"))
                    .variables(request.getJsonObject("variables", new JsonObject()).getMap()).build();
            graph.executeAsync(input).whenComplete((result, failure) -> {
                if (failure != null) {
                    ctx.fail(failure);
                } else {
                    ctx.json(result.toSpecification());
                }
            });
        });
        return router;
    }
}
