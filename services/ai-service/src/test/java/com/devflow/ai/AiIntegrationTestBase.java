package com.devflow.ai;

import com.devflow.ai.config.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.testcontainers.utility.TestcontainersConfiguration;
import tools.jackson.databind.json.JsonMapper;
import java.util.Map;

// One shared context (mock AI provider: the default).
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
abstract class AiIntegrationTestBase {

    @Autowired protected MockMvcTester mvc;
    @Autowired protected JsonMapper jsonMapper;
    @Autowired private JwtProperties jwtProperties;

    protected TestTokens tokens;

    @BeforeEach
    void setUpTokens() {
        tokens = new TestTokens(jwtProperties);
    }

    // [METHOD] Map → JSON text (proper escaping of quotes, line breaks...).
    protected String json(Map<String, ?> body) {
        return jsonMapper.writeValueAsString(body);
    }
}
