package com.devflow.marketplace;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

// [CLASS] "extends ApiIntegrationTestBase" = INHERITANCE: we get mvc, tokens, newUser(),
//   createProduct() and the rest, plus the base class's annotations.
class ProductApiIntegrationTest extends ApiIntegrationTestBase {
    // ===================== Create =====================

    @Test
        // [METHOD] A DEVELOPER creates a product → 201; the seller comes from the token; 14.9 is stored as 14.90.
    void developerCanCreateProductAndPriceIsNormalized() {
        TestUser seller = newUser("DEVELOPER");

        MvcTestResult result = mvc.post().uri("/api/products")
                .header("Authorization", seller.bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content(productJson("Lint Pack", "14.9"))
                .exchange();

        assertThat(result).hasStatus(HttpStatus.CREATED).containsHeader("Location");
        // [METHOD CALL] .toString() on the UUID: JSON holds ids as text.
        assertThat(result).bodyJson().extractingPath("$.sellerId").isEqualTo(seller.id().toString());
        // [METHOD CALL] .bodyText() = the raw JSON. Checking the TEXT proves exactly 2 decimals were sent back.
        assertThat(result).bodyText().contains("\"price\":14.90");
    }

    @Test
        // [METHOD] A VIEWER has a valid token but the wrong role → 403 (from SecurityConfig's hasAnyRole).
    void viewerCannotCreateProduct() {
        TestUser viewer = newUser("VIEWER");

        assertThat(mvc.post().uri("/api/products")
                .header("Authorization", viewer.bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content(productJson("Nope", "1.00"))
                .exchange())
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
        // [METHOD] No token → 401.
    void createWithoutTokenIsUnauthorized() {
        assertThat(mvc.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(productJson("Nope", "1.00"))
                .exchange())
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
        // [METHOD] A correctly signed but EXPIRED token → 401 (the real decoder checks "exp").
    void expiredTokenIsUnauthorized() {
        String expired = tokens.expiredFor(UUID.randomUUID(), "DEVELOPER");

        assertThat(mvc.post().uri("/api/products")
                .header("Authorization", "Bearer " + expired)
                .contentType(MediaType.APPLICATION_JSON)
                .content(productJson("Nope", "1.00"))
                .exchange())
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
        // [METHOD] Invalid fields → 400 with a message per field.
    void invalidProductReturnsFieldErrors() {
        TestUser seller = newUser("DEVELOPER");

        MvcTestResult result = mvc.post().uri("/api/products")
                .header("Authorization", seller.bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "", "description": "x", "price": -5.123}
                        """)
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().hasPath("$.errors.name");
        assertThat(result).bodyJson().hasPath("$.errors.category");
        assertThat(result).bodyJson().hasPath("$.errors.price");
    }

    // ===================== Read =====================

    @Test
        // [METHOD] The catalog is public: GET with no token → 200.
    void productDetailsArePublic() throws Exception {
        String productId = createProduct(newUser("DEVELOPER"), "9.99");

        assertThat(mvc.get().uri("/api/products/" + productId).exchange()).hasStatusOk();
    }

    // ===================== Ownership =====================

    @Test
        // [METHOD] Another DEVELOPER can't edit my product → 403 (from the SERVICE's ownership check).
    void otherUserCannotUpdateProduct() throws Exception {
        String productId = createProduct(newUser("DEVELOPER"), "9.99");
        TestUser stranger = newUser("DEVELOPER");

        assertThat(mvc.put().uri("/api/products/" + productId)
                .header("Authorization", stranger.bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content(productJson("Hijacked", "0.01"))
                .exchange())
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
        // [METHOD] An ADMIN can archive anyone's product → 204, and after that it's hidden → 404.
    void adminCanArchiveAnyProductAndItDisappears() throws Exception {
        String productId = createProduct(newUser("DEVELOPER"), "9.99");
        TestUser admin = newUser("ADMIN");

        assertThat(mvc.delete().uri("/api/products/" + productId)
                .header("Authorization", admin.bearer())
                .exchange())
                .hasStatus(HttpStatus.NO_CONTENT);

        assertThat(mvc.get().uri("/api/products/" + productId).exchange())
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    // ===================== Listing =====================

    @Test
        // [METHOD] ?sort=price,asc → whatever comes back is in ascending price order.
        //   Other tests also create products, so we check the ORDER, not specific items.
    void listCanBeSortedByPrice() throws Exception {
        TestUser seller = newUser("DEVELOPER");
        createProduct(seller, "30.00");
        createProduct(seller, "10.00");
        createProduct(seller, "20.00");

        MvcTestResult result = mvc.get().uri("/api/products?sort=price,asc&size=100").exchange();
        assertThat(result).hasStatusOk();

        // [LOCAL VARIABLE] JsonPath "[*]" = every element: all the prices on the page, as plain numbers.
        List<Object> rawPrices = JsonPath.read(result.getResponse().getContentAsString(), "$.content[*].price");
        // [LOCAL VARIABLE] Convert each one to an exact BigDecimal (via its text form) for a safe comparison.
        List<BigDecimal> prices = rawPrices.stream()
                .map(price -> new BigDecimal(price.toString()))
                .toList();

        assertThat(prices).isNotEmpty();
        // [METHOD CALL] .isSorted(): AssertJ checks each element is ≤ the next one.
        assertThat(prices).isSorted();
    }

    @Test
        // [METHOD] ?size=5000 is capped at 100 (spring.data.web.pageable.max-page-size).
    void pageSizeIsCapped() {
        assertThat(mvc.get().uri("/api/products?size=5000").exchange())
                .bodyJson().extractingPath("$.size").isEqualTo(100);
    }

    @Test
        // [METHOD] Sorting by a field that doesn't exist → 400, not 500.
    void unknownSortFieldIsBadRequest() {
        assertThat(mvc.get().uri("/api/products?sort=banana").exchange())
                .hasStatus(HttpStatus.BAD_REQUEST);
    }
}
