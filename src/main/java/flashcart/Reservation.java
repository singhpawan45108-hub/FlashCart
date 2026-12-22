package flashcart;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Reservation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(nullable = false)
    public String buyer;
    @Column(nullable = false)
    public long productId;
    @Column(nullable = false)
    public int quantity;
    @Column(nullable = false)
    public Instant expiresAt;
    @Column(nullable = false)
    public String status;

    protected Reservation() {}

    Reservation(String buyer, long productId, int quantity, Instant expiresAt, String status) {
        this.buyer = buyer;
        this.productId = productId;
        this.quantity = quantity;
        this.expiresAt = expiresAt;
        this.status = status;
    }
}
