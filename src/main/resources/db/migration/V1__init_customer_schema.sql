-- V1__init_customer_schema.sql
-- gen_random_uuid() est natif PostgreSQL 13+ — pas besoin d extension

-- Customers

CREATE TABLE customers (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id   UUID         NOT NULL,
    name        VARCHAR(255) NOT NULL,
    email       VARCHAR(255),
    phone       VARCHAR(50),
    address     TEXT,
    city        VARCHAR(100),
    zip_code    VARCHAR(20),
    country     VARCHAR(100) NOT NULL DEFAULT 'France',
    siret       VARCHAR(20),
    notes       TEXT,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_customers_tenant_id ON customers(tenant_id);
CREATE INDEX idx_customers_name      ON customers(tenant_id, name);
CREATE UNIQUE INDEX idx_customers_email_tenant ON customers(tenant_id, email) WHERE email IS NOT NULL;

-- Contacts

CREATE TABLE contacts (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id UUID         NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    tenant_id   UUID         NOT NULL,
    first_name  VARCHAR(100) NOT NULL,
    last_name   VARCHAR(100) NOT NULL,
    email       VARCHAR(255),
    phone       VARCHAR(50),
    role        VARCHAR(100),
    is_primary  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_contacts_customer_id ON contacts(customer_id);
CREATE INDEX idx_contacts_tenant_id   ON contacts(tenant_id);

CREATE UNIQUE INDEX idx_contacts_one_primary_per_customer ON contacts(customer_id) WHERE is_primary = TRUE;