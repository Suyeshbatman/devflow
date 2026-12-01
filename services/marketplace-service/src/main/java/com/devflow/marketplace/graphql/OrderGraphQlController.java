package com.devflow.marketplace.graphql;

import com.devflow.marketplace.dto.CreateOrderRequest;
import com.devflow.marketplace.dto.OrderItemResponse;
import com.devflow.marketplace.dto.OrderResponse;
import com.devflow.marketplace.dto.PageResponse;
import com.devflow.marketplace.dto.ProductResponse;
import com.devflow.marketplace.security.CurrentUser;
import com.devflow.marketplace.service.OrderService;
import com.devflow.marketplace.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Controller;
import java.util.List;
import java.util.UUID;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
public class OrderGraphQlController {
    private final OrderService orderService;
    private final ProductService productService;

    public OrderGraphQlController(OrderService orderService, ProductService productService){
        this.orderService = orderService;
        this.productService = productService;
    }

    // [ANNOTATION] Resolves "Query.myOrders".
    @QueryMapping
    // [ANNOTATION] Method security: "isAuthenticated()" = the caller sent a valid token.
    //   With no token → an UNAUTHORIZED error, and this method NEVER runs.
    @PreAuthorize("isAuthenticated()")
    // [METHOD] [PARAMETER] jwt: the verified token, the same as in the REST controllers.
    public PageResponse<OrderResponse> myOrders(@Argument int page, @Argument int size,
                                                @AuthenticationPrincipal Jwt jwt) {
        return orderService.listMine(CurrentUser.from(jwt), GraphQlPaging.newestFirst(page, size));
    }

    // [ANNOTATION] Resolves "Query.order".
    @QueryMapping
    @PreAuthorize("isAuthenticated()")
    // [METHOD] Someone else's order → OrderNotFoundException → NOT_FOUND (the same rule as REST).
    public OrderResponse order(@Argument UUID id, @AuthenticationPrincipal Jwt jwt) {
        return orderService.getById(id, CurrentUser.from(jwt));
    }

    // [ANNOTATION] Resolves "Mutation.placeOrder".
    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    // [METHOD] [PARAMETER] input: Spring builds a CreateOrderRequest RECORD from the GraphQL input object
    //   (the same record REST uses). @Valid runs its validation rules (quantity 1–100, etc.).
    public OrderResponse placeOrder(@Argument @Valid CreateOrderRequest input,
                                    @AuthenticationPrincipal Jwt jwt) {
        return orderService.placeOrder(input, CurrentUser.from(jwt));
    }

    // [ANNOTATION] @BatchMapping: resolves OrderItem.product for EVERY item in the response in ONE call.
    //   Spring collects all the OrderItem parents first, then calls this once with the whole list.
    //   The field name defaults to the method name ("product"); typeName must still be given.
    @BatchMapping(typeName = "OrderItem")
    // [METHOD] [PARAMETER] items: ALL the OrderItemResponse objects in this response.
    //   Returns a Map: each item → its product, so Spring knows which product belongs to which item.
    public Map<OrderItemResponse, ProductResponse> product(List<OrderItemResponse> items) {
        // [LOCAL VARIABLE] 1. Collect the unique product ids (several items can share a product).
        //   [METHOD CALL] .map(OrderItemResponse::productId) → .collect(Collectors.toSet()) removes duplicates.
        var productIds = items.stream()
                .map(OrderItemResponse::productId)
                .collect(Collectors.toSet());
        // ("var" = let Java infer the type from the right-hand side; here, Set<UUID>.)

        // [LOCAL VARIABLE] 2. ONE query for all of them: WHERE id IN (?, ?, ?)
        Map<UUID, ProductResponse> productsById = productService.getByIds(productIds);

        // 3. Pair each item with its product.
        //   Collectors.toMap(key, value): the key is the item itself (Function.identity()),
        //   and the value is the product looked up by the item's productId (a LAMBDA).
        //   The final argument (a, b) -> a is a MERGE function: if two items are IDENTICAL records
        //   (same values), keep either one. Without it, toMap throws on duplicate keys.
        return items.stream()
                .collect(Collectors.toMap(
                        Function.identity(),
                        item -> productsById.get(item.productId()),
                        (a, b) -> a));
    }
}
