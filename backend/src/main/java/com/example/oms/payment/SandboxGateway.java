package com.example.oms.payment;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;

/** Stripe test mode when STRIPE_TEST_KEY is set, otherwise a local simulator. Live keys are rejected. */
@Component
public class SandboxGateway implements PaymentGateway {
    private final String key;
    private final RestClient http = RestClient.create("https://api.stripe.com");

    public SandboxGateway(@Value("${app.stripe-key:}") String key) {
        if (!key.isBlank() && !key.startsWith("sk_test_")) throw new IllegalStateException("Only Stripe test keys are allowed");
        this.key = key;
    }

    @Override
    public String charge(Long orderId, BigDecimal amount, String method) {
        if (key.isBlank()) {
            if (!"pm_card_visa".equals(method)) throw declined();
            return "sim_" + UUID.randomUUID();
        }
        var form = new LinkedMultiValueMap<String, String>();
        form.add("amount", amount.movePointRight(2).toBigIntegerExact().toString());
        form.add("currency", "usd");
        form.add("payment_method", method);
        form.add("confirm", "true");
        form.add("automatic_payment_methods[enabled]", "true");
        form.add("automatic_payment_methods[allow_redirects]", "never");
        try {
            var body = http.post().uri("/v1/payment_intents")
                .headers(h -> h.setBearerAuth(key))
                .header("Idempotency-Key", "order-" + orderId + "-" + method)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form)
                .retrieve().body(Map.class);
            if (body == null || !"succeeded".equals(body.get("status"))) throw declined();
            return (String) body.get("id");
        } catch (RestClientException e) {
            throw declined();
        }
    }

    private ResponseStatusException declined() {
        return new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, "Payment was not accepted");
    }
}
