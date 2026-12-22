package flashcart;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Clock;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
class InventoryService {
    private final Products products;
    private final Reservations reservations;
    private final Purchases orders;
    private final Clock clock;

    InventoryService(Products products, Reservations reservations, Purchases orders, Clock clock) {
        this.products = products;
        this.reservations = reservations;
        this.orders = orders;
        this.clock = clock;
    }

    public Reservation reserve(String buyer, long productId, int quantity) {
        // The row stays locked until both the stock change and hold commit.
        var product = products.findLockedById(productId)
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Unknown product"));
        if (quantity <= 0) throw new ResponseStatusException(BAD_REQUEST);
        if (quantity > product.available) throw new ResponseStatusException(CONFLICT, "Insufficient stock");
        product.available -= quantity;
        return reservations.save(new Reservation(buyer, productId, quantity, clock.instant().plusSeconds(300), "ACTIVE"));
    }

    private Reservation active(String buyer, long id) {
        var hold = reservations.findLockedById(id).filter(r -> r.buyer.equals(buyer))
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        if (!hold.status.equals("ACTIVE") || !clock.instant().isBefore(hold.expiresAt))
            throw new ResponseStatusException(CONFLICT, "Reservation is no longer active");
        return hold;
    }

    public Purchase confirm(String buyer, long id) {
        var hold = active(buyer, id);
        var product = products.findById(hold.productId).orElseThrow();
        hold.status = "CONFIRMED";
        return orders.save(new Purchase(buyer, id, product.pricePaise * hold.quantity, clock.instant()));
    }

    public void cancel(String buyer, long id) {
        release(active(buyer, id), "CANCELLED");
    }

    public void expire(long id) {
        // Recheck after locking. Another transaction may have confirmed or cancelled.
        reservations.findLockedById(id)
            .filter(r -> r.status.equals("ACTIVE") && !clock.instant().isBefore(r.expiresAt))
            .ifPresent(r -> release(r, "EXPIRED"));
    }

    private void release(Reservation hold, String state) {
        products.findLockedById(hold.productId).orElseThrow().available += hold.quantity;
        hold.status = state;
    }
}
