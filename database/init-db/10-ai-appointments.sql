-- AI appointment requests are a separate booking boundary.  They become an
-- operational order only after a staff member confirms the request and adds
-- vehicle data.
CREATE TABLE IF NOT EXISTS ai_appointment (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    code VARCHAR(32) NOT NULL UNIQUE,
    idempotency_key VARCHAR(200) NOT NULL UNIQUE,
    payload_hash VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    customer_name VARCHAR(100) NOT NULL,
    phone VARCHAR(15) NOT NULL,
    vehicle_description VARCHAR(255) NOT NULL,
    service_catalog_code VARCHAR(20),
    requested_service VARCHAR(255) NOT NULL,
    requested_date DATE NOT NULL,
    requested_time TIME NOT NULL,
    timezone VARCHAR(64) NOT NULL DEFAULT 'Asia/Bangkok',
    estimated_price NUMERIC(18,2),
    confirmed_price NUMERIC(18,2),
    note TEXT,
    version INTEGER NOT NULL DEFAULT 0,
    order_id UUID,
    order_code VARCHAR(20),
    confirmed_by VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_ai_appointment_status CHECK (status IN ('PENDING_CONFIRMATION', 'CONFIRMED', 'CANCELLED', 'CONVERTED')),
    CONSTRAINT ck_ai_appointment_timezone CHECK (timezone = 'Asia/Bangkok')
);

CREATE INDEX IF NOT EXISTS idx_ai_appointment_status_created
    ON ai_appointment (status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_ai_appointment_order_id
    ON ai_appointment (order_id);
