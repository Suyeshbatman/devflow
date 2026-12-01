package com.devflow.marketplace;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import static org.assertj.core.api.Assertions.assertThat;

class GraphQlApiIntegrationTest extends ApiIntegrationTestBase{
    // [CONSTANT]
    private static final String GRAPHQL = "/api/marketplace/graphql";

    // [METHOD] Sends one GraphQL request.
    //   [PARAMETER] user: may be null, meaning "send no token".
    //   [PARAMETER] query: kept on ONE line with no double quotes, so it can be dropped into JSON
    //               as-is. Values go in the variables instead.
    //   [PARAMETER] variablesJson: a JSON object as text, e.g. {"id": "..."}
    private MvcTestResult graphql(TestUser user, String query, String variablesJson) {
        String body = """
                {"query": "%s", "variables": %s}
                """.formatted(query, variablesJson);

        // [LOCAL VARIABLE] The request builder. The token header is only added when a user is given.
        var request = mvc.post().uri(GRAPHQL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
        if (user != null) {
            request = request.header("Authorization", user.bearer());
        }
        return request.exchange();
    }

    @Test
        // [METHOD] A public query returns ONLY the requested fields.
    void productsQueryIsPublicAndReturnsOnlyRequestedFields() throws Exception {
        createProduct(newUser("DEVELOPER"), "12.50");

        MvcTestResult result = graphql(null,
                "query { products(size: 5) { content { name price } } }", "{}");

        // GraphQL answers 200 even for errors, so we also check that there are NO errors.
        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().doesNotHavePath("$.errors");
        assertThat(result).bodyJson().hasPath("$.data.products.content[0].name");
        // "description" wasn't asked for, so it must not be in the response.
        assertThat(result).bodyJson().doesNotHavePath("$.data.products.content[0].description");
    }

    @Test
        // [METHOD] A private query with no token → an UNAUTHORIZED error from @PreAuthorize.
    void myOrdersWithoutTokenIsUnauthorized() {
        MvcTestResult result = graphql(null, "query { myOrders { totalElements } }", "{}");

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson()
                .extractingPath("$.errors[0].extensions.classification").isEqualTo("UNAUTHORIZED");
    }

    @Test
        // [METHOD] The mutation places an order; then myOrders resolves the live product
        //   (through @BatchMapping) next to the snapshot.
    void placeOrderMutationThenQueryWithLiveProduct() throws Exception {
        String productId = createProduct(newUser("DEVELOPER"), "19.99");
        TestUser buyer = newUser("VIEWER");

        MvcTestResult placed = graphql(buyer,
                "mutation Buy($input: PlaceOrderInput!) { placeOrder(input: $input) { totalAmount } }",
                """
                {"input": {"items": [{"productId": "%s", "quantity": 2}]}}""".formatted(productId));

        assertThat(placed).bodyJson().doesNotHavePath("$.errors");
        // GraphQL sends money as a String, so we compare against the text "39.98".
        assertThat(placed).bodyJson().extractingPath("$.data.placeOrder.totalAmount").isEqualTo("39.98");

        MvcTestResult mine = graphql(buyer,
                "query { myOrders { content { items { productName product { name price } } } } }", "{}");

        assertThat(mine).bodyJson().doesNotHavePath("$.errors");
        assertThat(mine).bodyJson()
                .extractingPath("$.data.myOrders.content[0].items[0].product.price").isEqualTo("19.99");
    }

    @Test
        // [METHOD] A business-rule violation → a BAD_REQUEST error (via GraphQlExceptionResolver).
    void duplicateLinesInMutationAreBadRequest() throws Exception {
        String productId = createProduct(newUser("DEVELOPER"), "19.99");

        MvcTestResult result = graphql(newUser("VIEWER"),
                "mutation Buy($input: PlaceOrderInput!) { placeOrder(input: $input) { id } }",
                """
                {"input": {"items": [{"productId": "%1$s", "quantity": 1}, {"productId": "%1$s", "quantity": 2}]}}"""
                        .formatted(productId));

        assertThat(result).bodyJson()
                .extractingPath("$.errors[0].extensions.classification").isEqualTo("BAD_REQUEST");
    }
}
