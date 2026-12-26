package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.store.CategoryType;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@ConfigurationProperties("gamix.orders")
record DeliverByProperties(Duration acceptBy, Map<CategoryType, Duration> inFulfillmentWindow) {
    DeliverByProperties {
        if (inFulfillmentWindow == null) {
            throw new IllegalStateException("No in-fulfillment window found");
        }
        List<CategoryType> missing = new ArrayList<>();
        for (CategoryType categoryType : CategoryType.values()) {
            if (!inFulfillmentWindow.containsKey(categoryType)) {
                missing.add(categoryType);
            }
        }

        if (!missing.isEmpty()) {
            throw new IllegalStateException("Missing in-fulfillment windows for : " + missing);
        }

    }
}