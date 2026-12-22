package flashcart;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="expiry.delay=3600000")
@AutoConfigureMockMvc
class FlashCartTest {
    @Autowired InventoryService inventory;
    @Autowired Products products;
    @Autowired Reservations holds;
    @Autowired ExpiryJob job;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test void oneHundredBuyersTenUnits() throws Exception {
        long id = products.save(new Product("Sale", 500, 10)).id;
        var pool = Executors.newFixedThreadPool(100);
        var start = new CyclicBarrier(100);
        var results = new ArrayList<Future<Integer>>();
        try {
            for (int i = 0; i < 100; i++) {
                String buyer = "buyer" + i;
                results.add(pool.submit(() -> {
                    start.await(15, TimeUnit.SECONDS);
                    try {
                        inventory.reserve(buyer, id, 1);
                        return 1;
                    } catch (ResponseStatusException e) {
                        assertEquals(409, e.getStatusCode().value());
                        return 0;
                    }
                }));
            }
            int wins = 0;
            for (var result : results) wins += result.get(30, TimeUnit.SECONDS);
            assertEquals(10, wins);
            assertEquals(0, products.findById(id).orElseThrow().available);
        } finally { pool.shutdownNow(); }
    }

    @Test void expiredCannotConfirmAndReleasesOnce() {
        var p = products.save(new Product("A", 100, 2));
        var r = inventory.reserve("alice", p.id, 2);
        r.expiresAt = Instant.now().minusSeconds(1);
        holds.save(r);
        assertThrows(ResponseStatusException.class, () -> inventory.confirm("alice", r.id));
        job.run();
        inventory.expire(r.id);
        assertEquals("EXPIRED", holds.findById(r.id).orElseThrow().status);
        assertEquals(2, products.findById(p.id).orElseThrow().available);
    }

    @Test void onlyOwnerCanCancelOnce() {
        var p = products.save(new Product("B", 100, 1));
        var r = inventory.reserve("alice", p.id, 1);
        assertThrows(ResponseStatusException.class, () -> inventory.cancel("bob", r.id));
        inventory.cancel("alice", r.id);
        assertThrows(ResponseStatusException.class, () -> inventory.cancel("alice", r.id));
        assertEquals(1, products.findById(p.id).orElseThrow().available);
    }

    @Test void customerCheckout() throws Exception {
        var credentials = """
            {"username":"buyer","password":"test-only-123"}
            """;
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/orders")).andExpect(status().isUnauthorized());
        mvc.perform(post("/auth/register").contentType("application/json").content(credentials))
            .andExpect(status().isCreated());
        var response = mvc.perform(post("/auth/login").contentType("application/json").content(credentials))
            .andExpect(status().isOk()).andReturn().getResponse();
        String auth = "Bearer " + json.readTree(response.getContentAsString()).get("token").asText();
        mvc.perform(post("/products").header("Authorization", auth)).andExpect(status().isForbidden());
        var p = products.save(new Product("C", 250, 2));
        var hold = mvc.perform(post("/reservations").header("Authorization", auth)
            .contentType("application/json").content("{\"productId\":" + p.id + ",\"quantity\":2}"))
            .andExpect(status().isCreated()).andReturn().getResponse();
        long id = json.readTree(hold.getContentAsString()).get("id").asLong();
        var confirm = post("/reservations/{id}/confirm", id).header("Authorization", auth);
        mvc.perform(confirm).andExpect(status().isOk()).andExpect(jsonPath("$.totalPaise").value(500));
        mvc.perform(confirm).andExpect(status().isConflict());
        mvc.perform(get("/orders").header("Authorization", auth)).andExpect(jsonPath("$.length()").value(1));
    }
}
