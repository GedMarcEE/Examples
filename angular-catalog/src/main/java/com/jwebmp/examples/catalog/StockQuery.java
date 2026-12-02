package com.jwebmp.examples.catalog;

import com.jwebmp.angular.graphql.INgGraphQLClient;
import com.jwebmp.angular.graphql.annotations.NgGraphQL;
import com.jwebmp.core.base.angular.client.services.interfaces.INgProvider;

@NgGraphQL(operation = "query Stock($id: ID!) { availability(id: $id) }", responseType = StockResult.class)
public class StockQuery implements INgGraphQLClient<StockQuery>, INgProvider<StockQuery> {
}
