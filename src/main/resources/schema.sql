CREATE TABLE IF NOT EXISTS subscriptions (
                                             email VARCHAR(255) PRIMARY KEY,
    phone VARCHAR(50),
    owner_name VARCHAR(255) NOT NULL,
    sub_type VARCHAR(50) NOT NULL,
    plan_name VARCHAR(100) NOT NULL,
    base_price DOUBLE NOT NULL,
    licenses_count INT NOT NULL,
    promo_code VARCHAR(100),
    promo_discount DOUBLE,
    promo_expiration DATE
    );

CREATE TABLE IF NOT EXISTS subscription_options (
                                                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                                    subscription_email VARCHAR(255) NOT NULL,
    option_name VARCHAR(255) NOT NULL,
    option_price DOUBLE NOT NULL,

    CONSTRAINT fk_subscription
    FOREIGN KEY (subscription_email)
    REFERENCES subscriptions(email)
    ON DELETE CASCADE
    );