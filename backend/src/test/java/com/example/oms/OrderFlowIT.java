package com.example.oms;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest @AutoConfigureMockMvc
class OrderFlowIT {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test void orderPaymentAndInventory() throws Exception {
        String admin = token("/api/auth/login", "admin@test.com", "admin-test-password");
        String user = token("/api/auth/register", "buyer@test.com", "buyer-password");
        String product = "{\"name\":\"Chair\",\"price\":25.00,\"stock\":3}";

        mvc.perform(send(post("/api/admin/products"), user, product)).andExpect(status().isForbidden());
        long id = read(mvc.perform(send(post("/api/admin/products"), admin, product))
            .andExpect(status().isCreated()).andReturn()).get("id").asLong();

        mvc.perform(send(post("/api/orders"), user, "{\"items\":{\"" + id + "\":4}}")).andExpect(status().isConflict());
        long order = read(mvc.perform(send(post("/api/orders"), user, "{\"items\":{\"" + id + "\":2}}"))
            .andExpect(status().isCreated()).andReturn()).get("id").asLong();
        mvc.perform(get("/api/products/" + id)).andExpect(jsonPath("$.stock").value(1));

        String card = "{\"paymentMethod\":\"pm_card_visa\"}";
        mvc.perform(send(post("/api/orders/" + order + "/pay"), user, card))
            .andExpect(jsonPath("$.status").value("PAID"));
        mvc.perform(send(post("/api/orders/" + order + "/pay"), user, card)).andExpect(status().isConflict());
    }

    String token(String url, String email, String password) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        return read(mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body)).andReturn())
            .get("token").asText();
    }
    MockHttpServletRequestBuilder send(MockHttpServletRequestBuilder r, String token, String body) {
        return r.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(body);
    }
    JsonNode read(MvcResult result) throws Exception { return json.readTree(result.getResponse().getContentAsString()); }
}
