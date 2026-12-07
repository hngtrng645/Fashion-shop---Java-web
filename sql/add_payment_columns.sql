USE fashion_shop;

ALTER TABLE orders
    ADD COLUMN payment_method VARCHAR(30) NOT NULL DEFAULT 'COD' AFTER total_amount,
    ADD COLUMN payment_status VARCHAR(30) NOT NULL DEFAULT 'UNPAID' AFTER payment_method,
    ADD COLUMN payment_ref VARCHAR(100) NULL AFTER payment_status,
    ADD COLUMN paid_at TIMESTAMP NULL AFTER payment_ref;