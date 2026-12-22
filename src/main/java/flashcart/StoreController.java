package flashcart;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;
import static org.springframework.http.HttpStatus.*;

@RestController
class StoreController {
    private final InventoryService inventory;
    private final Products products;
    private final Reservations reservations;
    private final Purchases orders;

    StoreController(InventoryService inventory, Products products, Reservations reservations, Purchases orders) {
        this.inventory = inventory;
        this.products = products;
        this.reservations = reservations;
        this.orders = orders;
    }

    record NewProduct(@NotBlank @Size(max=100) String name, @Positive @Max(1000000000) long pricePaise,
                      @Positive int available) {}
    record Hold(@Positive long productId, @Positive int quantity) {}

    @GetMapping("/products")
    List<Product> products() { return products.findAll(); }

    @PostMapping("/products") @ResponseStatus(CREATED)
    Product create(@Valid @RequestBody NewProduct input) {
        return products.save(new Product(input.name(), input.pricePaise(), input.available()));
    }

    @PostMapping("/reservations") @ResponseStatus(CREATED)
    Reservation reserve(Principal user, @Valid @RequestBody Hold input) {
        return inventory.reserve(user.getName(), input.productId(), input.quantity());
    }

    @GetMapping("/reservations")
    List<Reservation> holds(Principal user) { return reservations.findByBuyer(user.getName()); }

    @PostMapping("/reservations/{id}/confirm")
    Purchase confirm(Principal user, @PathVariable long id) { return inventory.confirm(user.getName(), id); }

    @DeleteMapping("/reservations/{id}") @ResponseStatus(NO_CONTENT)
    void cancel(Principal user, @PathVariable long id) { inventory.cancel(user.getName(), id); }

    @GetMapping("/orders")
    List<Purchase> orders(Principal user) { return orders.findByBuyer(user.getName()); }
}
