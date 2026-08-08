-- Runs once when the MySQL container initializes a fresh volume
-- (mounted into /docker-entrypoint-initdb.d by docker-compose).

-- Payment table: matches the JPA entity com.marioher.payflow.domain.Payment
-- status values: PENDING | COMPLETED | FAILED
CREATE TABLE IF NOT EXISTS payment (
    id BIGINT NOT NULL AUTO_INCREMENT,
    concept VARCHAR(255) NOT NULL,
    quantity INT NOT NULL,
    payer VARCHAR(255) NOT NULL,
    payee VARCHAR(255) NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    status VARCHAR(32) NOT NULL,
    PRIMARY KEY (id)
);

-- Seed rows so GET /api/payments/{id}/status works out of the box (ids 1 and 2)
INSERT INTO payment (concept, quantity, payer, payee, amount, status) VALUES
    ('Consulting services', 1, 'Alice', 'Bob', 1500.00, 'PENDING'),
    ('Software license', 2, 'Carol', 'Dave', 320.50, 'COMPLETED');
