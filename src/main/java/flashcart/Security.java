package flashcart;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import javax.crypto.*;
import java.util.UUID;

@Configuration
@SecurityScheme(name="token", type=SecuritySchemeType.HTTP, scheme="bearer")
@OpenAPIDefinition(security=@SecurityRequirement(name="token"))
class Security {
    @Bean SecurityFilterChain filter(HttpSecurity http) throws Exception {
        return http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/auth/**", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/error").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/products").permitAll()
                .requestMatchers("/products").hasAuthority("SCOPE_admin")
                .anyRequest().authenticated())
            .oauth2ResourceServer(o -> o.jwt(j -> {})).build();
    }

    @Bean SecretKey key() throws Exception {
        var generator = KeyGenerator.getInstance("HmacSHA256");
        generator.init(256);
        return generator.generateKey();
    }

    @Bean JwtEncoder encoder(SecretKey key) { return new NimbusJwtEncoder(new ImmutableSecret<>(key)); }
    @Bean JwtDecoder decoder(SecretKey key) { return NimbusJwtDecoder.withSecretKey(key).build(); }
    @Bean BCryptPasswordEncoder passwords() { return new BCryptPasswordEncoder(); }

    @Bean CommandLineRunner seed(Products products, Accounts accounts, BCryptPasswordEncoder passwords) {
        return args -> {
            if (products.count() == 0) products.save(new Product("Wireless headphones", 149900, 10));
            if (accounts.findByUsername("admin").isEmpty()) {
                String password = System.getenv("ADMIN_PASSWORD");
                if (password == null || password.isBlank()) {
                    password = UUID.randomUUID().toString();
                    System.out.println("Local demo admin password = " + password);
                }
                accounts.save(new Account("admin", passwords.encode(password), true));
            }
        };
    }
}
