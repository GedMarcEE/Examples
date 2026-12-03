package com.jwebmp.examples.catalog;

import com.jwebmp.core.base.angular.client.annotations.angular.NgDataType;
import com.jwebmp.core.base.angular.client.services.interfaces.INgDataType;

@NgDataType
public class StockResult implements INgDataType<StockResult> {
    public String availability;
}
