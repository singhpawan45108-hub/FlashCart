# FlashCart

A Java 17 and Spring Boot REST API for a flash sale. A buyer can hold stock for five minutes. Checkout creates a purchase record without processing payments.

## Run locally

Use JDK 17 and Maven 3.9. On this Mac, double-click run.command or execute `./run.command`. It uses the packaged JAR if present. After editing the code, rebuild with `mvn clean package`. On other platforms run:

```sh
mvn clean package
java -jar target/flashcart-1.0.0.jar --server.address=127.0.0.1
```

Open [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html). Stop with Ctrl+C. H2 resets on restart. Signing keys are generated at startup, so restarting invalidates tokens.

## Five-minute demo

In Swagger, expand an endpoint, choose **Try it out**, enter the body or ID, then **Execute**.

1. GET /products shows 10 headphones at 149900 paise (₹1,499) each.
2. POST /auth/register with `{"username":"demo_user","password":"local-demo-123"}`. A 201 response with no body means success.
3. POST /auth/login with the same body. Copy the token value without quotes. Click **Authorize** and paste just the token. It lasts one hour.
4. POST /reservations with `{"productId":1,"quantity":2}`. Save the reservation ID. GET /products should now show 8 available.
5. Try reserving 9 more. Expect HTTP 409. Confirm the first hold using POST /reservations/{id}/confirm. GET /orders should show a total of 299800 paise. Confirming again returns 409.
6. Make another hold. DELETE /reservations/{id} restores its stock. Alternatively, wait five minutes plus one scheduler cycle and check GET /reservations for EXPIRED.

For POST /products, log in as admin using the generated password printed in the local terminal on first startup. Change the Swagger token and try `{"name":"Keyboard","pricePaise":249900,"available":5}`. Set ADMIN_PASSWORD before first startup to avoid printing a generated password. Keep this demo local.

## How the last unit is protected

Read InventoryService.reserve first, then Products.findLockedById in Repositories.java. The transaction locks the product row before reading available stock. A competing buyer waits for the transaction to commit, then sees the updated count. A failed insert rolls back the stock change.

Confirmation never subtracts stock again. Confirmation, cancellation and expiry lock the same reservation row before checking its state. Only an active hold may transition. ExpiryJob checks up to 100 due holds every 10 seconds. Checkout rejects overdue holds even before the job returns stock.

## Verify

Run `mvn test`. FlashCartTest starts 100 worker threads at a barrier against 10 units and checks for exactly 10 successes, 90 conflicts and zero stock. This tests the transactional service on H2. It does not measure HTTP throughput. Other tests cover authorization, checkout, duplicate confirmation, cancellation and expiry.

## Optional MySQL demo

Create a dedicated empty database named flashcart on localhost port 3306. Set DB_USER and DB_PASSWORD for a user with schema and data permissions on that database. Set ADMIN_PASSWORD before first launch. Run `SPRING_PROFILES_ACTIVE=mysql ./run.command`. This profile uses Hibernate schema update for local development. Keep the default test suite on H2 because its schema is disposable.

## Practice extension

Add an admin restock endpoint. Lock the product row, reject non-positive quantities and test that a concurrent reservation and restock preserve the correct final count.
