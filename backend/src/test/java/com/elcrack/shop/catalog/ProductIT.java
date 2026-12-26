package com.elcrack.shop.catalog;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elcrack.shop.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProductIT extends IntegrationTest {

    private static final String DIGITAL = """
            {"type":"DIGITAL","name":"Licencia","category":"SOFTWARE","price":10.00,"downloadSizeMb":50}""";

    @Test
    void adminManagesTheFullLifecycle() throws Exception {
        String admin = adminToken();
        String url = "/api/v1/products/" + createPhysical(admin, "Silla", "HOME", "80.00", 5);

        mvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("PHYSICAL")).andExpect(jsonPath("$.stock").value(5));
        mvc.perform(json(put(url), """
                {"type":"PHYSICAL","name":"Silla alta","category":"HOME","price":95.50,"stock":9,"weightGrams":120}""")
                .header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Silla alta"));
        mvc.perform(get(url)).andExpect(jsonPath("$.price").value(95.50)).andExpect(jsonPath("$.stock").value(9));

        mvc.perform(json(put(url), DIGITAL).header("Authorization", admin))
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("TYPE_CHANGE"));

        mvc.perform(delete(url).header("Authorization", admin)).andExpect(status().isNoContent());
        mvc.perform(get(url)).andExpect(status().isNotFound());
        mvc.perform(delete(url).header("Authorization", admin)).andExpect(status().isNotFound());
        mvc.perform(json(put(url), DIGITAL).header("Authorization", admin)).andExpect(status().isNotFound());
    }

    @Test
    void digitalProductsAreASubtype() throws Exception {
        mvc.perform(json(post("/api/v1/products"), DIGITAL).header("Authorization", adminToken()))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.downloadSizeMb").value(50)).andExpect(jsonPath("$.stock").isEmpty());
    }

    @Test
    void onlyAdminsWrite() throws Exception {
        String customer = customerToken();
        String url = "/api/v1/products/" + UUID.randomUUID();
        mvc.perform(json(post("/api/v1/products"), DIGITAL).header("Authorization", customer))
                .andExpect(status().isForbidden());
        mvc.perform(json(put(url), DIGITAL).header("Authorization", customer)).andExpect(status().isForbidden());
        mvc.perform(delete(url).header("Authorization", customer)).andExpect(status().isForbidden());
        mvc.perform(json(post("/api/v1/products"), DIGITAL)).andExpect(status().isUnauthorized());
    }

    @Test
    void combinesFiltersAndSorts() throws Exception {
        String admin = adminToken();
        String tag = "f" + UUID.randomUUID().toString().substring(0, 8);
        createPhysical(admin, tag + " barato", "SPORTS", "10.00", 1);
        createPhysical(admin, tag + " medio", "SPORTS", "20.00", 1);
        createPhysical(admin, tag + " caro", "SPORTS", "90.00", 1);
        createPhysical(admin, tag + " libro", "BOOKS", "20.00", 1);

        mvc.perform(get("/api/v1/products").param("name", tag.toUpperCase()).param("category", "SPORTS")
                        .param("minPrice", "5").param("maxPrice", "50").param("sort", "PRICE_DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].name", contains(tag + " medio", tag + " barato")));
        mvc.perform(get("/api/v1/products").param("name", tag).param("sort", "NAME").param("size", "3"))
                .andExpect(jsonPath("$.items", hasSize(3))).andExpect(jsonPath("$.totalItems").value(4))
                .andExpect(jsonPath("$.totalPages").value(2));
        mvc.perform(get("/api/v1/products").param("name", tag).param("sort", "PRICE_ASC"))
                .andExpect(jsonPath("$.items[0].name").value(tag + " barato"));
    }

    @Test
    void wildcardsAndInjectionAreLiteralText() throws Exception {
        String admin = adminToken();
        String tag = "w" + UUID.randomUUID().toString().substring(0, 8);
        createPhysical(admin, tag + " 100% lana", "HOME", "10.00", 1);
        createPhysical(admin, tag + " 100 lana", "HOME", "10.00", 1);
        mvc.perform(get("/api/v1/products").param("name", tag + " 100%"))
                .andExpect(jsonPath("$.totalItems").value(1));
        mvc.perform(get("/api/v1/products").param("name", tag + "' OR '1'='1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void searchIgnoresAccentsAndCase() throws Exception {
        String tag = "a" + UUID.randomUUID().toString().substring(0, 8);
        createPhysical(adminToken(), tag + " Lámpara Ñandú", "HOME", "10.00", 1);
        for (String text : new String[] {" lampara nandu", " LÁMPARA ÑANDÚ", " lámpara"}) {
            mvc.perform(get("/api/v1/products").param("name", tag + text))
                    .andExpect(jsonPath("$.totalItems").value(1));
        }
        mvc.perform(get("/api/v1/products").param("name", "\0")).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"sort=price;drop", "category=NADA", "minPrice=-1", "minPrice=abc", "minPrice=1e50000000"})
    void rejectsMalformedFilters(String query) throws Exception {
        mvc.perform(get("/api/v1/products?" + query)).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"size=5000", "page=-1", "page=2147483647&size=50", "minPrice=9&maxPrice=1"})
    void rejectsFiltersThatBreakRules(String query) throws Exception {
        mvc.perform(get("/api/v1/products?" + query)).andExpect(status().isUnprocessableContent());
    }

    @Test
    void malformedIdsDoNotLeakInternals() throws Exception {
        mvc.perform(get("/api/v1/products/no-existe")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.detail").value("La petición no es válida"));
    }

    @Test
    void validatesProducts() throws Exception {
        String admin = adminToken();
        mvc.perform(json(post("/api/v1/products"), """
                {"type":"PHYSICAL","name":"","category":"HOME","price":0}""").header("Authorization", admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists()).andExpect(jsonPath("$.errors.price").exists());
        mvc.perform(json(post("/api/v1/products"), """
                {"type":"PHYSICAL","name":"Sin stock","category":"HOME","price":5}""").header("Authorization", admin))
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.detail", containsString("stock")));
    }
}
