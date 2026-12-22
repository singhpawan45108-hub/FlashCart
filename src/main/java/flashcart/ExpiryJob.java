package flashcart;

import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class ExpiryJob {
    private final InventoryService inventory;
    private final Reservations reservations;
    private final Clock clock;

    ExpiryJob(InventoryService inventory, Reservations reservations, Clock clock) {
        this.inventory = inventory;
        this.reservations = reservations;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString="${expiry.delay:10000}")
    public void run() {
        reservations.findTop100ByStatusAndExpiresAtLessThanEqualOrderByExpiresAt("ACTIVE", clock.instant())
            .forEach(r -> inventory.expire(r.id));
    }
}
