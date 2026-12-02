package com.devflow.marketplace.event;

import com.devflow.marketplace.entity.Order;
import com.devflow.marketplace.entity.OrderItem;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

// [RECORD] The PUBLIC CONTRACT for "an order was placed". This is exactly what goes into Kafka as JSON.
//   It's a separate type from OrderResponse (the REST DTO) on purpose: the API and the event can then
//   change independently.
public record OrderPlacedEvent(
        UUID eventId,    // unique per EVENT. Consumers use it to spot duplicates
        Instant occurredAt,
        UUID orderId,
        UUID buyerId,
        BigDecimal totalAmount,
        List<Item> items   // a list of the NESTED record below
) {
    // [RECORD] A NESTED record: one line of the order, as it appears in the event.
    //   Its full name is OrderPlacedEvent.Item.
    public record Item(
            UUID productId,
            String productName,
            UUID sellerId,
            BigDecimal unitPrice,
            int quantity
    ){
        // [STATIC METHOD] entity line → event line
        static Item from(OrderItem item){
            return new Item(
                    item.getProductId(),
                    item.getProductName(),
                    item.getSellerId(),
                    item.getUnitPrice(),
                    item.getQuantity()
            );
        }
    }
    // [STATIC METHOD] Build the event from a saved Order. It must run INSIDE the transaction
    //   (it reads the lazy items).
    public static OrderPlacedEvent from(Order order){
        return new OrderPlacedEvent(
                UUID.randomUUID(),   // a fresh id for this event
                order.getCreatedAt(),
                order.getId(),
                order.getBuyerId(),
                order.getTotalAmount(),
                order.getItems().stream().map(Item::from).toList()
        );
    }

}
