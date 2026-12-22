package flashcart;

import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.time.Clock;

@SpringBootApplication
@EnableScheduling
public class FlashCart {
    public static void main(String[] args) {
        SpringApplication.run(FlashCart.class, args);
    }

    @Bean Clock clock() { return Clock.systemUTC(); }
}
