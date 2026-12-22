package flashcart;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(nullable = false)
    public String name;
    @Column(nullable = false)
    public long pricePaise;
    @Column(nullable = false)
    public int available;

    protected Product() {}

    Product(String name, long pricePaise, int available) {
        this.name = name;
        this.pricePaise = pricePaise;
        this.available = available;
    }
}
