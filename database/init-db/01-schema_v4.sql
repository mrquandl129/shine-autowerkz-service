CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

DO $$
BEGIN
    CREATE TYPE size AS ENUM ('S', 'M', 'L', 'XL');
EXCEPTION
    WHEN duplicate_object THEN NULL;
END
$$;

CREATE TABLE IF NOT EXISTS service_type
(
    id                SERIAL,
    code              VARCHAR(20) UNIQUE NOT NULL,
    service_type_name VARCHAR(50),
    delete_flag       BOOLEAN   DEFAULT FALSE,
    created_by        VARCHAR(50),
    updated_by        VARCHAR(50),
    created_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    exclusive_key     INT       DEFAULT 0,
    PRIMARY KEY (id, code)
);

CREATE TABLE IF NOT EXISTS service
(
    id                SERIAL,
    code              VARCHAR(20) UNIQUE NOT NULL,
    service_name      VARCHAR(200),
    duration          TEXT,
    service_type_code VARCHAR(20) REFERENCES service_type (code),
    note              TEXT,
    delete_flag       BOOLEAN   DEFAULT FALSE,
    created_by        VARCHAR(50),
    updated_by        VARCHAR(50),
    created_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    exclusive_key     INT       DEFAULT 0,
    PRIMARY KEY (id, code)
);

CREATE TABLE IF NOT EXISTS service_catalog
(
    id            SERIAL,
    code          VARCHAR(20) UNIQUE                    NOT NULL,
    size          SIZE                                  NOT NULL,
    price         NUMERIC                               NOT NULL,
    service_code  VARCHAR(20) REFERENCES service (code) NOT NULL,
    delete_flag   BOOLEAN   DEFAULT FALSE,
    created_by    VARCHAR(50),
    updated_by    VARCHAR(50),
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    exclusive_key INT       DEFAULT 0,
    PRIMARY KEY (id, code)
);

CREATE TABLE IF NOT EXISTS employee
(
    id              SERIAL,
    name            VARCHAR(50)        NOT NULL,
    phone           VARCHAR(10) UNIQUE NOT NULL,
    bank_name       VARCHAR(50),
    bank_account    VARCHAR(20),
    date_of_birth   TIMESTAMP,
    identity_number VARCHAR(15),
    join_date       TIMESTAMP,
    work_status     VARCHAR(50),
    note            TEXT,
    delete_flag     BOOLEAN   DEFAULT FALSE,
    created_by      VARCHAR(50),
    updated_by      VARCHAR(50),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    exclusive_key   INT       DEFAULT 0,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS employee_skill
(
    id            SERIAL,
    employee_id   SERIAL REFERENCES employee (id),
    service_code  VARCHAR(20) REFERENCES service (code),
    delete_flag   BOOLEAN   DEFAULT FALSE,
    created_by    VARCHAR(50),
    updated_by    VARCHAR(50),
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    exclusive_key INT       DEFAULT 0,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS customer
(
    id            UUID      DEFAULT uuid_generate_v4(),
    customer_name VARCHAR(100),
    phone         VARCHAR(10) UNIQUE,
    NOTE          TEXT,
    delete_flag   BOOLEAN   DEFAULT FALSE,
    created_by    VARCHAR(50),
    updated_by    VARCHAR(50),
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    exclusive_key INT       DEFAULT 0,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS brands
(
    id            SERIAL,
    code          VARCHAR(20) UNIQUE NOT NULL,
    brand_name    VARCHAR(50),
    delete_flag   BOOLEAN   DEFAULT FALSE,
    created_by    VARCHAR(50),
    updated_by    VARCHAR(50),
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    exclusive_key INT       DEFAULT 0,
    PRIMARY KEY (id, code)
);

CREATE TABLE IF NOT EXISTS model
(
    id            SERIAL,
    code          VARCHAR(20) UNIQUE NOT NULL,
    model_name    VARCHAR(50)        NOT NULL,
    size          SIZE               NOT NULL,
    brand_code    VARCHAR(20) REFERENCES brands (code),
    note          TEXT,
    delete_flag   BOOLEAN   DEFAULT FALSE,
    created_by    VARCHAR(50),
    updated_by    VARCHAR(50),
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    exclusive_key INT       DEFAULT 0,
    PRIMARY KEY (id, code)
);
CREATE TABLE IF NOT EXISTS vehicle
(
    id            UUID      DEFAULT uuid_generate_v4(),
    license_plate VARCHAR(8) UNIQUE NOT NULL,
    normalized_license_plate VARCHAR(8),
    customer_id   UUID REFERENCES customer (id),
    brand_code    VARCHAR(20) REFERENCES brands (code),
    model_code    VARCHAR(20) REFERENCES model (code),
    image_url     TEXT,
    note          TEXT,
    delete_flag   BOOLEAN   DEFAULT FALSE,
    created_by    VARCHAR(50),
    updated_by    VARCHAR(50),
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    exclusive_key INT       DEFAULT 0,
    PRIMARY KEY (id)
);


CREATE TABLE IF NOT EXISTS orders
(
    id             UUID        DEFAULT uuid_generate_v4(),
    code           VARCHAR(20) UNIQUE NOT NULL,
    customer_id    UUID,
    date           TIMESTAMP,
    checkin_time   TIME,
    checkout_time  TIME,
    payment_status VARCHAR(20) DEFAULT 'PENDING',
    payment_type   VARCHAR(20),
    vat            NUMERIC,
    tip            NUMERIC,
    discount       NUMERIC,
    note           TEXT,
    total_price    NUMERIC,
    delete_flag    BOOLEAN     DEFAULT FALSE,
    created_by     VARCHAR(50),
    updated_by     VARCHAR(50),
    created_at     TIMESTAMP   DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP   DEFAULT CURRENT_TIMESTAMP,
    exclusive_key  INT         DEFAULT 0,
    PRIMARY KEY (id, code)
);

CREATE INDEX IF NOT EXISTS idx_orders_date ON orders (date);

CREATE TABLE IF NOT EXISTS order_detail
(
    id            UUID        DEFAULT uuid_generate_v4(),
    code          VARCHAR(20) UNIQUE                   NOT NULL,
    order_code    VARCHAR(20) REFERENCES orders (code) NOT NULL,
    employee_id   TEXT,
    status        VARCHAR(20) DEFAULT 'PENDING',
    vehicle_id    UUID REFERENCES vehicle (id)         NOT NULL,
    note          TEXT,
    delete_flag   BOOLEAN     DEFAULT FALSE,
    created_by    VARCHAR(50),
    updated_by    VARCHAR(50),
    created_at    TIMESTAMP   DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP   DEFAULT CURRENT_TIMESTAMP,
    exclusive_key INT         DEFAULT 0,
    PRIMARY KEY (id, code)
);

CREATE TABLE IF NOT EXISTS order_service_dtl
(
    code                 VARCHAR(20) UNIQUE                         NOT NULL PRIMARY KEY,
    order_detail_code    VARCHAR(20) REFERENCES order_detail (code) NOT NULL,
    service_catalog_code VARCHAR(64)                                NOT NULL,
    legacy_catalog_code  VARCHAR(64) GENERATED ALWAYS AS
        (CASE WHEN LEFT(service_catalog_code, 3) <> 'SI_' THEN service_catalog_code END) STORED,
    service_item_id       UUID GENERATED ALWAYS AS
        (CASE WHEN LEFT(service_catalog_code, 3) = 'SI_' THEN SUBSTRING(service_catalog_code FROM 4)::UUID END) STORED,
    delete_flag          BOOLEAN   DEFAULT FALSE,
    created_by           VARCHAR(50),
    updated_by           VARCHAR(50),
    created_at           TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    exclusive_key        INT       DEFAULT 0,
    UNIQUE (order_detail_code, service_catalog_code)
);

ALTER TABLE order_service_dtl
    ADD COLUMN IF NOT EXISTS adjusted_price_reason VARCHAR(255),
    ADD COLUMN IF NOT EXISTS adjusted_price NUMERIC(18,2),
    ADD COLUMN IF NOT EXISTS adjusted_price_flag BOOLEAN DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS quantity INT DEFAULT 1 NOT NULL;

CREATE TABLE IF NOT EXISTS service_combo
(
    id            SERIAL,
    code          VARCHAR(20) NOT NULL,
    combo_name    VARCHAR(200),
    price         NUMERIC,
    note          TEXT,
    delete_flag   BOOLEAN   DEFAULT FALSE,
    created_by    VARCHAR(50),
    updated_by    VARCHAR(50),
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    exclusive_key INT       DEFAULT 0,
    PRIMARY KEY (code)
);

CREATE TABLE IF NOT EXISTS service_combo_dtl
(
    id                   SERIAL,
    code                 varchar(20) UNIQUE NOT NULL,
    combo_code           VARCHAR(20)        NOT NULL,
    service_catalog_code VARCHAR(20)        NOT NULL,
    delete_flag          BOOLEAN   DEFAULT FALSE,
    created_by           VARCHAR(50),
    updated_by           VARCHAR(50),
    created_at           TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    exclusive_key        INT       DEFAULT 0,
    PRIMARY KEY (code),
    UNIQUE (combo_code, service_catalog_code)
);

CREATE TABLE IF NOT EXISTS daily_sequence
(
    date_code      VARCHAR(10) PRIMARY KEY,
    current_number INT DEFAULT 0
);


CREATE TABLE IF NOT EXISTS service_sequence_code
(
    code          VARCHAR(20),
    current_value INT NOT NULL,
    max_value     INT NOT NULL,
    PRIMARY KEY (code)
);
