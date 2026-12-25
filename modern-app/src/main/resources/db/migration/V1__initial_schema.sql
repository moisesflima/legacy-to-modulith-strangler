-- Modern App Initial Schema (Spring Modulith)
-- Separate tables per module for clear ownership

-- Catalog module tables
CREATE TABLE catalog_products (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(200) NOT NULL,
    description VARCHAR(1000),
    price NUMERIC(19, 2) NOT NULL,
    category VARCHAR(100) NOT NULL,
    sku VARCHAR(50) NOT NULL UNIQUE,
    stock_quantity INTEGER NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_catalog_products_category ON catalog_products(category);
CREATE INDEX idx_catalog_products_sku ON catalog_products(sku);
CREATE INDEX idx_catalog_products_is_active ON catalog_products(is_active);

-- Subscriptions module tables
CREATE TABLE subscription_subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_email VARCHAR(255) NOT NULL,
    customer_name VARCHAR(200) NOT NULL,
    product_id UUID NOT NULL, -- References catalog_products(id) but no FK for module independence
    monthly_price NUMERIC(19, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    billing_cycle_day INTEGER NOT NULL DEFAULT 1,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cancelled_at TIMESTAMP WITH TIME ZONE,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_subscription_subscriptions_customer_email ON subscription_subscriptions(customer_email);
CREATE INDEX idx_subscription_subscriptions_product_id ON subscription_subscriptions(product_id);
CREATE INDEX idx_subscription_subscriptions_status ON subscription_subscriptions(status);

-- Billing module tables
CREATE TABLE billing_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    subscription_id UUID NOT NULL,
    customer_email VARCHAR(255) NOT NULL,
    product_id UUID NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    billing_period_start TIMESTAMP WITH TIME ZONE NOT NULL,
    billing_period_end TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    processed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_billing_records_subscription_id ON billing_records(subscription_id);
CREATE INDEX idx_billing_records_customer_email ON billing_records(customer_email);
CREATE INDEX idx_billing_records_status ON billing_records(status);