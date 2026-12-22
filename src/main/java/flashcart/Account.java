package flashcart;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Account {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(nullable = false, unique = true)
    public String username;
    @Column(nullable = false)
    public String passwordHash;
    @Column(nullable = false)
    public boolean admin;

    protected Account() {}

    Account(String username, String passwordHash, boolean admin) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.admin = admin;
    }
}
