package flashcart;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.time.Instant;
import java.util.*;

interface Accounts extends JpaRepository<Account, Long> {
    Optional<Account> findByUsername(String username);
}

interface Products extends JpaRepository<Product, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Product> findLockedById(Long id);
}

interface Reservations extends JpaRepository<Reservation, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Reservation> findLockedById(Long id);
    List<Reservation> findByBuyer(String buyer);
    List<Reservation> findTop100ByStatusAndExpiresAtLessThanEqualOrderByExpiresAt(String status, Instant time);
}

interface Purchases extends JpaRepository<Purchase, Long> {
    List<Purchase> findByBuyer(String buyer);
}
