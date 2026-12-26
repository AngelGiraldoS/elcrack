package com.elcrack.shop.ordering;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elcrack.shop.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class OrderIT extends IntegrationTest {

    private static final String ADDRESS = """
            {"recipient":"Ana Pérez","street":"Calle Falsa 123","city":"Bogotá","postalCode":"110111","country":"CO"}""";

    @Test
    void placesAnOrderAndShowsItInHistory() throws Exception {
        String admin = adminToken();
        String customer = customerToken();
        String lamp = createPhysical(admin, "Lámpara", "HOME", "10.50", 5);
        String book = createPhysical(admin, "Libro", "BOOKS", "7.00", 5);

        String response = place(customer, UUID.randomUUID(), item(lamp, 2), item(book, 1), item(book, 1))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(35.00))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(response, "$.id");
        assertThat(stock(lamp)).isEqualTo(3);
        assertThat(stock(book)).isEqualTo(3);

        // El historial sobrevive aunque el producto se retire.
        mvc.perform(delete("/api/v1/products/" + lamp).header("Authorization", admin))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/orders").header("Authorization", customer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].items", hasSize(2)));
        String detail = mvc.perform(get("/api/v1/orders/" + id).header("Authorization", customer))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<String>read(detail, "$.createdAt")).isEqualTo(JsonPath.read(response, "$.createdAt"));
        assertThat(jdbc.sql("SELECT o::text FROM orders o WHERE id = ?::uuid").param(id).query(String.class).single())
                .doesNotContain("Falsa", "Pérez", "Bogotá");
    }

    @Test
    void ordersArePrivate() throws Exception {
        String owner = customerToken();
        String product = createPhysical(adminToken(), "Termo", "SPORTS", "5.00", 5);
        String id = JsonPath.read(place(owner, UUID.randomUUID(), item(product, 1))
                .andReturn().getResponse().getContentAsString(), "$.id");

        mvc.perform(get("/api/v1/orders/" + id).header("Authorization", customerToken()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/orders/" + id).header("Authorization", adminToken()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/orders")).andExpect(status().isUnauthorized());
    }

    @Test
    void retriesDoNotDuplicateOrders() throws Exception {
        String customer = customerToken();
        String product = createPhysical(adminToken(), "Balón", "SPORTS", "5.00", 5);
        UUID key = UUID.randomUUID();
        String first = JsonPath.read(place(customer, key, item(product, 2)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");

        place(customer, key, item(product, 2)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(first));
        assertThat(stock(product)).isEqualTo(3);
        place(customer, key, item(product, 1)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
    }

    @Test
    void simultaneousRetriesReturnTheSameOrder() throws Exception {
        String customer = customerToken();
        String product = createPhysical(adminToken(), "Única", "HOME", "5.00", 1);
        UUID key = UUID.randomUUID();
        List<String> ids = new ArrayList<>();
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<String>> attempts = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                attempts.add(pool.submit(() -> place(customer, key, item(product, 1))
                        .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString()));
            }
            for (Future<String> attempt : attempts) {
                ids.add(JsonPath.read(attempt.get(), "$.id"));
            }
        }
        assertThat(ids).hasSize(6).containsOnly(ids.getFirst());
        assertThat(stock(product)).isZero();
    }

    @Test
    void editingAStaleProductDoesNotRestoreSoldUnits() throws Exception {
        String admin = adminToken();
        String product = createPhysical(admin, "Vendida", "HOME", "5.00", 5);
        String url = "/api/v1/products/" + product;
        int seen = JsonPath.read(mvc.perform(get(url)).andReturn().getResponse().getContentAsString(), "$.version");
        String form = """
                {"type":"PHYSICAL","name":"Vendida","category":"HOME","price":6,"stock":5,"weightGrams":1,"version":%d}""";

        place(customerToken(), UUID.randomUUID(), item(product, 2)).andExpect(status().isCreated());
        mvc.perform(json(put(url), form.formatted(seen)).header("Authorization", admin))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PRODUCT_CHANGED"));
        assertThat(stock(product)).isEqualTo(3);

        String current = mvc.perform(get(url)).andReturn().getResponse().getContentAsString();
        int version = JsonPath.read(current, "$.version");
        mvc.perform(json(put(url), form.formatted(version)).header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.version").value(version + 1));
    }

    @Test
    void failureRollsBackEveryReservation() throws Exception {
        String admin = adminToken();
        String customer = customerToken();
        String available = createPhysical(admin, "Disponible", "HOME", "5.00", 5);
        String scarce = createPhysical(admin, "Escaso", "HOME", "5.00", 1);

        place(customer, UUID.randomUUID(), item(available, 1), item(scarce, 2))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("OUT_OF_STOCK"));
        place(customer, UUID.randomUUID(), item(available, 1), item(UUID.randomUUID().toString(), 1))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PRODUCT_UNAVAILABLE"));
        assertThat(stock(available)).isEqualTo(5);
    }

    @Test
    void concurrentPurchasesNeverOversell() throws Exception {
        String customer = customerToken();
        String product = createPhysical(adminToken(), "Último", "HOME", "5.00", 5);
        List<Integer> statuses = new ArrayList<>();
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Integer>> attempts = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                attempts.add(pool.submit(() -> place(customer, UUID.randomUUID(), item(product, 1))
                        .andReturn().getResponse().getStatus()));
            }
            for (Future<Integer> attempt : attempts) {
                statuses.add(attempt.get());
            }
        }
        assertThat(statuses).filteredOn(s -> s == 201).hasSize(5);
        assertThat(statuses).filteredOn(s -> s == 409).hasSize(15);
        assertThat(stock(product)).isZero();
    }

    @Test
    void validatesTheRequest() throws Exception {
        String customer = customerToken();
        place(customer, UUID.randomUUID()).andExpect(status().isBadRequest());
        place(customer, UUID.randomUUID(), item(UUID.randomUUID().toString(), 0)).andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/v1/orders"), "{}").header("Authorization", customer))
                .andExpect(status().isBadRequest());
        // Un precio enviado por el cliente es un campo desconocido: se rechaza.
        place(customer, UUID.randomUUID(), """
                {"productId":"%s","quantity":1,"unitPrice":0.01}""".formatted(UUID.randomUUID()))
                .andExpect(status().isBadRequest());
    }

    private ResultActions place(String token, UUID key, String... items) throws Exception {
        return mvc.perform(json(post("/api/v1/orders"),
                "{\"items\":[%s],\"shippingAddress\":%s}".formatted(String.join(",", items), ADDRESS))
                .header("Authorization", token).header("Idempotency-Key", key));
    }

    private static String item(String productId, int quantity) {
        return "{\"productId\":\"%s\",\"quantity\":%d}".formatted(productId, quantity);
    }

    private int stock(String productId) {
        return jdbc.sql("SELECT stock FROM physical_products WHERE id = ?::uuid").param(productId)
                .query(Integer.class).single();
    }
}
