package com.devflow.marketplace;

import com.devflow.marketplace.config.JwtProperties;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

// [ANNOTATION]s: subclasses INHERIT these, so every API test class gets the same setup,
//   and Spring reuses ONE application context (and one container) across all of them.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
// [CLASS] "abstract": it can't be run or instantiated directly; it only exists to be EXTENDED.
abstract class ApiIntegrationTestBase {
    // [ANNOTATION] + [FIELD] "protected": visible to subclasses (and this package).
    @Autowired
    protected MockMvcTester mvc;
    // [ANNOTATION] + [FIELD] The real JWT settings bean, used to build TestTokens.
    @Autowired
    private JwtProperties jwtProperties;
    //FIELD
    protected TestTokens tokens;
    // [ANNOTATION] + [METHOD] Runs before EVERY test in EVERY subclass.
    @BeforeEach
    void setUpTokens(){
        tokens = new TestTokens(jwtProperties);
    }

    // ===================== Test users =====================

    // [RECORD] A NESTED record: a brand-new random user plus a valid token for them.
    protected record TestUser(UUID id, String token) {
        // [METHOD] The value for the Authorization header.
        String bearer() {
            return "Bearer " + token;
        }
    }

    // [METHOD] Create a fresh user with this role. [STATIC METHOD CALL] UUID.randomUUID()
    protected TestUser newUser(String role) {
        UUID id = UUID.randomUUID();
        return new TestUser(id, tokens.forUser(id, role));
    }

    // ===================== Product helpers =====================

    // [STATIC METHOD] A product JSON body. The price is passed as TEXT, so the test controls its exact digits.
    protected static String productJson(String name, String price) {
        return """
                {"name": "%s", "description": "A test product", "category": "LIBRARY", "price": %s}
                """.formatted(name, price);
    }

    // [METHOD] Create a product as this seller through the real API; return its id.
    protected String createProduct(TestUser seller, String price) throws Exception {
        MvcTestResult result = mvc.post().uri("/api/products")
                .header("Authorization", seller.bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content(productJson("Test product", price))
                .exchange();
        // Fail immediately with a clear message if setup itself went wrong.
        assertThat(result).hasStatus(HttpStatus.CREATED);
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    // ===================== Order helpers =====================

    // [STATIC METHOD] One order line as JSON. %d = a whole-number placeholder.
    protected static String line(String productId, int quantity) {
        return """
                {"productId": "%s", "quantity": %d}""".formatted(productId, quantity);
    }

    // [METHOD] Place an order. "String... lines" is VARARGS: pass any number of Strings,
    //   and inside the method they arrive as an array.
    protected MvcTestResult placeOrder(TestUser buyer, String... lines) {
        // [STATIC METHOD CALL] String.join(",", lines): ["a","b"] → "a,b"
        String body = "{\"items\": [" + String.join(",", lines) + "]}";
        return mvc.post().uri("/api/orders")
                .header("Authorization", buyer.bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }
}
