package com.devflow.marketplace.service;

import com.devflow.marketplace.dto.CreateOrderRequest;
import com.devflow.marketplace.dto.OrderLineRequest;
import com.devflow.marketplace.entity.Product;
import com.devflow.marketplace.entity.ProductCategory;
import com.devflow.marketplace.entity.ProductStatus;
import com.devflow.marketplace.exception.InvalidOrderException;
import com.devflow.marketplace.repository.OrderRepository;
import com.devflow.marketplace.repository.ProductRepository;
import com.devflow.marketplace.security.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.context.ApplicationEventPublisher;

// [ANNOTATION] Mockito creates the @Mock fields. No Spring, no database.
@ExtendWith(MockitoExtension.class)
// [CLASS] Unit tests for OrderService's business rules.
public class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;      // [FIELD] a fake

    @Mock
    private ProductRepository productRepository;  // [FIELD] a fake

    private OrderService orderService;            // [FIELD] the REAL class under test

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @BeforeEach
    void setUp() {
        // [CONSTRUCTOR CALL] Hand the fakes in ourselves (constructor injection makes this possible).
        orderService = new OrderService(orderRepository, productRepository, eventPublisher);
    }

    // [STATIC METHOD] A product with a KNOWN id. In real code, Hibernate generates the id on save;
    //   in a unit test nothing saves, so we set the private field ourselves.
    private static Product productWithId(UUID id, UUID sellerId) {
        Product product = new Product(sellerId, "Tool", "Description", ProductCategory.LIBRARY,
                new BigDecimal("10.00"));
        // [STATIC METHOD CALL] setField(object, fieldName, value). Use it sparingly, only in tests.
        ReflectionTestUtils.setField(product, "id", id);
        return product;
    }

    @Test
        // [METHOD] Buying your own product → InvalidOrderException, and NOTHING is saved.
    void buyingOwnProductIsRejectedAndNothingIsSaved() {
        UUID sellerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        // [STATIC METHOD CALL] Stub: whichever ids are asked for (any()), with status ACTIVE (eq(...)),
        //   return our product. If you use a matcher for one argument, ALL arguments must be matchers.
        when(productRepository.findByIdInAndStatus(any(), eq(ProductStatus.ACTIVE)))
                .thenReturn(List.of(productWithId(productId, sellerId)));

        // [LOCAL VARIABLE] The buyer IS the seller.
        CreateOrderRequest request = new CreateOrderRequest(List.of(new OrderLineRequest(productId, 1)));

        assertThatThrownBy(() -> orderService.placeOrder(request, new CurrentUser(sellerId, false)))
                .isInstanceOf(InvalidOrderException.class)
                // [METHOD CALL] Also check the message, so we know WHICH rule fired.
                .hasMessageContaining("own product");

        // [STATIC METHOD CALL] verify(..., never()): save was NEVER called.
        verify(orderRepository, never()).save(any());
        // A rejected order must never raise an event.
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
        // [METHOD] A product that isn't found (missing or archived) → InvalidOrderException.
    void unavailableProductIsRejected() {
        // The repository finds nothing.
        when(productRepository.findByIdInAndStatus(any(), eq(ProductStatus.ACTIVE)))
                .thenReturn(List.of());

        CreateOrderRequest request = new CreateOrderRequest(
                List.of(new OrderLineRequest(UUID.randomUUID(), 1)));

        assertThatThrownBy(() -> orderService.placeOrder(request, new CurrentUser(UUID.randomUUID(), false)))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("not available");
        verify(orderRepository, never()).save(any());
        // A rejected order must never raise an event.
        verify(eventPublisher, never()).publishEvent(any());
    }
}
