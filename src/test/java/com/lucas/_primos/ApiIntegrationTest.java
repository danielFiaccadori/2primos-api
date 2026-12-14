package com.lucas._primos;

import com.lucas._primos.repository.OrderRepository;
import com.lucas._primos.repository.ProductRepository;
import com.lucas._primos.repository.StoreConfigRepository;
import com.lucas._primos.security.AuthProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class ApiIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private StoreConfigRepository storeConfigRepository;

    @Autowired
    private AuthProperties authProperties;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        orderRepository.deleteAll();
        productRepository.deleteAll();
        storeConfigRepository.deleteAll();
    }

    @Test
    void authAndRouteProtectionShouldEnforceAdminJwt() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin-test@2primos.local",
                                  "password": "wrong-password"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/orders/summary")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/orders/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "Item", "price": 10.00 }
                                """))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/store-config")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "isOpen": false, "deliveryFee": 5.00 }
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());

        String token = obtainAdminToken();
        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin-test@2primos.local"))
                .andExpect(jsonPath("$.role").value("ADMIN"));

        assertThat(AuthProperties.class.isRecord()).isTrue();
        assertThat(authProperties.adminEmail()).isEqualTo("admin-test@2primos.local");
    }

    @Test
    void storeConfigFlowShouldReturnDefaultAndAllowAdminUpdates() throws Exception {
        String token = obtainAdminToken();

        mockMvc.perform(get("/api/store-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isOpen").value(true))
                .andExpect(jsonPath("$.deliveryFee").value(0));

        mockMvc.perform(put("/api/store-config")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isOpen": false,
                                  "deliveryFee": 7.50
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isOpen").value(false))
                .andExpect(jsonPath("$.deliveryFee").value(7.5));
    }

    @Test
    void productCrudAndFilteringShouldWork() throws Exception {
        String token = obtainAdminToken();

        MvcResult createResult = mockMvc.perform(post("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "X-Burger",
                                  "description": "Pão, carne e queijo",
                                  "price": 25.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("X-Burger"))
                .andExpect(jsonPath("$.available").value(true))
                .andReturn();

        Long productId = extractId(createResult);

        mockMvc.perform(post("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "x-burger",
                                  "price": 20.00
                                }
                                """))
                .andExpect(status().isUnprocessableContent());

        mockMvc.perform(patch("/api/products/" + productId + "/availability")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "available": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));

        mockMvc.perform(get("/api/products?available=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(delete("/api/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/products/" + productId))
                .andExpect(status().isNotFound());
    }

    @Test
    void orderFlowShouldCalculateTotalWithDeliveryFeeAndEnforceBusinessRules() throws Exception {
        String token = obtainAdminToken();

        mockMvc.perform(put("/api/store-config")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isOpen": true,
                                  "deliveryFee": 5.00
                                }
                                """))
                .andExpect(status().isOk());

        MvcResult productResult = mockMvc.perform(post("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "X-Salada",
                                  "price": 22.50,
                                  "available": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Long productId = extractId(productResult);

        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerName": "Maria Silva",
                                  "customerPhone": "11999999999",
                                  "address": "Rua A, 100",
                                  "paymentMethod": "PIX",
                                  "items": [
                                    { "productId": %d, "quantity": 2 }
                                  ]
                                }
                                """.formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.total").value(50.0))
                .andExpect(jsonPath("$.items[0].subtotal").value(45.0))
                .andReturn();
        Long orderId = extractId(orderResult);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerName": "Carlos",
                                  "customerPhone": "11977777777",
                                  "address": "Rua C, 300",
                                  "paymentMethod": "CASH",
                                  "items": [
                                    { "productId": %d, "quantity": 1 }
                                  ]
                                }
                                """.formatted(productId)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/orders?limit=1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/orders/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalOrders").value(2))
                .andExpect(jsonPath("$.pendingOrders").value(2))
                .andExpect(jsonPath("$.totalRevenue").value(77.5))
                .andExpect(jsonPath("$.todayOrders").value(2));

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "CONFIRMED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mockMvc.perform(get("/api/orders?status=CONFIRMED")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "DELIVERED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"));

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "CANCELED" }
                                """))
                .andExpect(status().isUnprocessableContent());

        mockMvc.perform(put("/api/store-config")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isOpen": false,
                                  "deliveryFee": 5.00
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerName": "João",
                                  "customerPhone": "11988888888",
                                  "address": "Rua B, 200",
                                  "paymentMethod": "CARD",
                                  "items": [
                                    { "productId": %d, "quantity": 1 }
                                  ]
                                }
                                """.formatted(productId)))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void orderValidationShouldReturnBadRequestWithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerName": "",
                                  "customerPhone": "",
                                  "address": "",
                                  "items": []
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.customerName").exists())
                .andExpect(jsonPath("$.fields.paymentMethod").exists())
                .andExpect(jsonPath("$.fields.items").exists());
    }

    private String obtainAdminToken() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin-test@2primos.local",
                                  "password": "test-secret-password"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn();

        JsonNode node = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        return node.get("token").asString();
    }

    private Long extractId(MvcResult result) throws Exception {
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asLong();
    }
}
