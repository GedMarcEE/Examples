package com.jwebmp.examples.catalog;

import com.jwebmp.core.base.angular.client.annotations.angular.NgApp;
import com.jwebmp.core.base.angular.services.NGApplication;

@NgApp(value = "catalog", bootComponent = CatalogHome.class)
public class CatalogApp extends NGApplication<CatalogApp> {
    public CatalogApp() {
        getOptions().setTitle("Product catalog");
    }
}
