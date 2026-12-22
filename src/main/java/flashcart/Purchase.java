package flashcart;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Purchase {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(nullable = false)
    public String buyer;
    @Column(nullable = false, unique = true)
    public long reservationId;
    @Column(nullable = false)
    public long totalPaise;
    @Column(nullable = false)
    public Instant orderedAt;

    protected Purchase() {}

    Purchase(String buyer, long reservationId, long totalPaise, Instant orderedAt) {
        this.buyer = buyer;
        this.reservationId = reservationId;
        this.totalPaise = totalPaise;
        this.orderedAt = orderedAt;
    }
}
