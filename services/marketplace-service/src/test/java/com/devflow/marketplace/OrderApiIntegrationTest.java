package com.devflow.marketplace;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import static org.assertj.core.api.Assertions.assertThat;

class OrderApiIntegrationTest extends ApiIntegrationTestBase{
    @Test
        // [METHOD] The total is calculated from DATABASE prices: 2 × 19.99 + 1 × 5.00 = 44.98
    void placeOrderCalculatesTotal() throws Exception {
        TestUser seller = newUser("DEVELOPER");
        String p1 = createProduct(seller, "19.99");
        String p2 = createProduct(seller, "5.00");
        // A VIEWER can BUY (only selling needs DEVELOPER).
        TestUser buyer = newUser("VIEWER");

        // [METHOD CALL] placeOrder(...) with VARARGS: two lines.
        MvcTestResult result = placeOrder(buyer, line(p1, 2), line(p2, 1));

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).bodyText().contains("\"totalAmount\":44.98");
        assertThat(result).bodyJson().extractingPath("$.buyerId").isEqualTo(buyer.id().toString());
        // [METHOD CALL] .asArray().hasSize(2): the response contains exactly two items.
        assertThat(result).bodyJson().extractingPath("$.items").asArray().hasSize(2);
    }

    @Test
        // [METHOD] Sellers can't buy their own products → 400.
    void cannotBuyOwnProduct() throws Exception {
        TestUser seller = newUser("DEVELOPER");
        String p1 = createProduct(seller, "19.99");

        MvcTestResult result = placeOrder(seller, line(p1, 1));

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Invalid order");
    }

    @Test
        // [METHOD] The same product twice in one order → 400.
    void duplicateProductLinesAreRejected() throws Exception {
        String p1 = createProduct(newUser("DEVELOPER"), "19.99");

        assertThat(placeOrder(newUser("VIEWER"), line(p1, 1), line(p1, 2)))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
        // [METHOD] A stranger gets 404 for someone else's order (not 403, so existence isn't revealed);
        //   an ADMIN can see it.
    void ordersAreVisibleOnlyToBuyerAndAdmin() throws Exception {
        String p1 = createProduct(newUser("DEVELOPER"), "19.99");
        TestUser buyer = newUser("VIEWER");
        String orderId = JsonPath.read(
                placeOrder(buyer, line(p1, 1)).getResponse().getContentAsString(), "$.id");

        assertThat(mvc.get().uri("/api/orders/" + orderId)
                .header("Authorization", buyer.bearer()).exchange())
                .hasStatusOk();

        assertThat(mvc.get().uri("/api/orders/" + orderId)
                .header("Authorization", newUser("DEVELOPER").bearer()).exchange())
                .hasStatus(HttpStatus.NOT_FOUND);

        assertThat(mvc.get().uri("/api/orders/" + orderId)
                .header("Authorization", newUser("ADMIN").bearer()).exchange())
                .hasStatusOk();
    }

    @Test
        // [METHOD] The PRICE SNAPSHOT: the seller raises the price after the purchase,
        //   and the order still shows what the buyer paid.
    void orderKeepsPriceSnapshotAfterProductUpdate() throws Exception {
        TestUser seller = newUser("DEVELOPER");
        String p1 = createProduct(seller, "19.99");
        TestUser buyer = newUser("VIEWER");
        String orderId = JsonPath.read(
                placeOrder(buyer, line(p1, 1)).getResponse().getContentAsString(), "$.id");

        // The seller changes the price to 99.00.
        assertThat(mvc.put().uri("/api/products/" + p1)
                .header("Authorization", seller.bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content(productJson("Renamed product", "99.00"))
                .exchange())
                .hasStatusOk();

        MvcTestResult order = mvc.get().uri("/api/orders/" + orderId)
                .header("Authorization", buyer.bearer()).exchange();

        assertThat(order).bodyText().contains("\"unitPrice\":19.99");
        assertThat(order).bodyJson().extractingPath("$.items[0].productName").isEqualTo("Test product");
    }

    @Test
        // [METHOD] GET /api/orders lists ONLY the caller's own orders.
    void myOrdersListsOnlyOwnOrders() throws Exception {
        String p1 = createProduct(newUser("DEVELOPER"), "1.00");
        TestUser alice = newUser("VIEWER");
        TestUser bob = newUser("VIEWER");
        placeOrder(alice, line(p1, 1));
        placeOrder(alice, line(p1, 2));
        placeOrder(bob, line(p1, 1));

        assertThat(mvc.get().uri("/api/orders")
                .header("Authorization", alice.bearer()).exchange())
                .bodyJson().extractingPath("$.totalElements").isEqualTo(2);
    }
}
