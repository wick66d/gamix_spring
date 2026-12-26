package com.wick66d.gamix_spring.order;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;


@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderMapper {
    OrderResponse toResponse(Order order);

    @Mapping(
            target = "lineTotal",
            source = "order.orderItem.lineTotal"
    )
    OrderBuyerResponse toBuyerResponse(Order order);

    @Mapping(
            target = "lineTotal",
            source = "order.orderItem.lineTotal"
    )
    OrderSellerResponse toSellerResponse(Order order);

    @Mapping(
            target = "lineTotal",
            source = "order.orderItem.lineTotal"
    )
    OrderAdminResponse toAdminResponse(Order order);

    OrderStatusChangeResponse toStatusChangeResponse(OrderStatusChange change);

    @Mapping(
            target = "listingTitle",
            source = "listingTitleSnapshot"
    )
    @Mapping(
            target = "listingType",
            source = "listingTypeSnapshot"
    )
    @Mapping(
            target = "categoryType",
            source = "categoryTypeSnapshot"
    )
    @Mapping(
            target = "sellerName",
            source = "sellerNameSnapshot"
    )
    @Mapping(
            target = "productName",
            source = "productNameSnapshot"
    )
    @Mapping(
            target = "categoryName",
            source = "categoryNameSnapshot"
    )
    @Mapping(
            target = "platformName",
            source = "platformNameSnapshot"
    )
    @Mapping(
            target = "regionName",
            source = "regionNameSnapshot"
    )
    OrderItemResponse toItemResponse(OrderItem orderItem);
}
