-- =============================================================================
-- ERP INVENTORY SERVICE - V7: SUPPLIERS, PURCHASE ORDERS, GOODS RECEIPTS,
--                             CATALOG METADATA AND BATCH TRACEABILITY
-- =============================================================================

CREATE TABLE IF NOT EXISTS suppliers (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id       UUID NOT NULL,
    name            VARCHAR(255) NOT NULL,
    tax_id          VARCHAR(50),
    contact_name    VARCHAR(150),
    phone           VARCHAR(50),
    email           VARCHAR(150),
    payment_terms   VARCHAR(50) NOT NULL DEFAULT 'CASH',
    lead_time_days  INTEGER NOT NULL DEFAULT 1,
    is_active       BOOLEAN NOT NULL DEFAULT true,
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT ck_supplier_lead_time_non_negative CHECK (lead_time_days >= 0)
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_supplier_tenant_tax_id
    ON suppliers(tenant_id, tax_id)
    WHERE tax_id IS NOT NULL AND tax_id <> '';

CREATE INDEX IF NOT EXISTS idx_suppliers_tenant_active
    ON suppliers(tenant_id, is_active);

ALTER TABLE suppliers ENABLE ROW LEVEL SECURITY;
ALTER TABLE suppliers FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS supplier_tenant_isolation ON suppliers;
CREATE POLICY supplier_tenant_isolation ON suppliers
    FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::uuid)
    WITH CHECK (tenant_id = current_setting('app.tenant_id')::uuid);

GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE suppliers TO erp_inventory_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE suppliers TO erp_inventory_platform;

-- -----------------------------------------------------------------------------
-- PURCHASE ORDERS & ITEMS
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS purchase_orders (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id               UUID NOT NULL,
    branch_id               UUID NOT NULL,
    supplier_id             UUID NOT NULL,
    order_number            VARCHAR(80) NOT NULL,
    status                  VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    expected_delivery_date  TIMESTAMP,
    notes                   TEXT,
    total_amount            NUMERIC(14, 4) NOT NULL DEFAULT 0,
    created_at              TIMESTAMP NOT NULL DEFAULT now(),
    updated_at              TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_po_tenant_order_number UNIQUE (tenant_id, order_number),
    CONSTRAINT fk_po_branch FOREIGN KEY (branch_id) REFERENCES branches(id),
    CONSTRAINT fk_po_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id),
    CONSTRAINT ck_po_total_amount_non_negative CHECK (total_amount >= 0)
);

CREATE INDEX IF NOT EXISTS idx_purchase_orders_tenant_branch
    ON purchase_orders(tenant_id, branch_id);

CREATE INDEX IF NOT EXISTS idx_purchase_orders_tenant_supplier
    ON purchase_orders(tenant_id, supplier_id);

ALTER TABLE purchase_orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE purchase_orders FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS purchase_order_tenant_isolation ON purchase_orders;
CREATE POLICY purchase_order_tenant_isolation ON purchase_orders
    FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::uuid)
    WITH CHECK (tenant_id = current_setting('app.tenant_id')::uuid);

GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE purchase_orders TO erp_inventory_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE purchase_orders TO erp_inventory_platform;

CREATE TABLE IF NOT EXISTS purchase_order_items (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id           UUID NOT NULL,
    purchase_order_id   UUID NOT NULL,
    product_id          UUID NOT NULL,
    ordered_quantity    INTEGER NOT NULL,
    received_quantity   INTEGER NOT NULL DEFAULT 0,
    unit_cost           NUMERIC(14, 4) NOT NULL,
    CONSTRAINT fk_poi_purchase_order FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_poi_product FOREIGN KEY (product_id) REFERENCES products(id),
    CONSTRAINT ck_poi_ordered_positive CHECK (ordered_quantity > 0),
    CONSTRAINT ck_poi_received_valid CHECK (received_quantity >= 0 AND received_quantity <= ordered_quantity),
    CONSTRAINT ck_poi_unit_cost_non_negative CHECK (unit_cost >= 0)
);

CREATE INDEX IF NOT EXISTS idx_purchase_order_items_tenant_po
    ON purchase_order_items(tenant_id, purchase_order_id);

ALTER TABLE purchase_order_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE purchase_order_items FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS purchase_order_item_tenant_isolation ON purchase_order_items;
CREATE POLICY purchase_order_item_tenant_isolation ON purchase_order_items
    FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::uuid)
    WITH CHECK (tenant_id = current_setting('app.tenant_id')::uuid);

GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE purchase_order_items TO erp_inventory_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE purchase_order_items TO erp_inventory_platform;

-- -----------------------------------------------------------------------------
-- GOODS RECEIPTS (GRN / SUPPLIER INVOICE RECEIPTS)
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS goods_receipts (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id           UUID NOT NULL,
    branch_id           UUID NOT NULL,
    supplier_id         UUID NOT NULL,
    purchase_order_id   UUID,
    receipt_number      VARCHAR(80) NOT NULL,
    invoice_number      VARCHAR(100) NOT NULL,
    received_by         VARCHAR(150),
    received_at         TIMESTAMP NOT NULL DEFAULT now(),
    notes               TEXT,
    total_cost          NUMERIC(14, 4) NOT NULL DEFAULT 0,
    created_at          TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_grn_tenant_receipt_number UNIQUE (tenant_id, receipt_number),
    CONSTRAINT fk_grn_branch FOREIGN KEY (branch_id) REFERENCES branches(id),
    CONSTRAINT fk_grn_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id),
    CONSTRAINT fk_grn_purchase_order FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders(id),
    CONSTRAINT ck_grn_total_cost_non_negative CHECK (total_cost >= 0)
);

CREATE INDEX IF NOT EXISTS idx_goods_receipts_tenant_branch
    ON goods_receipts(tenant_id, branch_id);

CREATE INDEX IF NOT EXISTS idx_goods_receipts_tenant_supplier
    ON goods_receipts(tenant_id, supplier_id);

CREATE INDEX IF NOT EXISTS idx_goods_receipts_tenant_invoice
    ON goods_receipts(tenant_id, invoice_number);

ALTER TABLE goods_receipts ENABLE ROW LEVEL SECURITY;
ALTER TABLE goods_receipts FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS goods_receipt_tenant_isolation ON goods_receipts;
CREATE POLICY goods_receipt_tenant_isolation ON goods_receipts
    FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::uuid)
    WITH CHECK (tenant_id = current_setting('app.tenant_id')::uuid);

GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE goods_receipts TO erp_inventory_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE goods_receipts TO erp_inventory_platform;

-- -----------------------------------------------------------------------------
-- PRODUCT CATALOG METADATA & PRODUCT BATCH TRACEABILITY
-- -----------------------------------------------------------------------------

ALTER TABLE products
    ADD COLUMN IF NOT EXISTS mpn VARCHAR(100),
    ADD COLUMN IF NOT EXISTS unit_of_measure VARCHAR(30) NOT NULL DEFAULT 'UNIT',
    ADD COLUMN IF NOT EXISTS warehouse_location VARCHAR(100),
    ADD COLUMN IF NOT EXISTS maximum_stock INTEGER,
    ADD COLUMN IF NOT EXISTS compatibility TEXT;

ALTER TABLE product_batches
    ADD COLUMN IF NOT EXISTS supplier_id UUID,
    ADD COLUMN IF NOT EXISTS purchase_order_id UUID,
    ADD COLUMN IF NOT EXISTS goods_receipt_id UUID,
    ADD COLUMN IF NOT EXISTS invoice_number VARCHAR(100);

ALTER TABLE product_batches
    DROP CONSTRAINT IF EXISTS fk_batch_supplier,
    ADD CONSTRAINT fk_batch_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id);

ALTER TABLE product_batches
    DROP CONSTRAINT IF EXISTS fk_batch_purchase_order,
    ADD CONSTRAINT fk_batch_purchase_order FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders(id);

ALTER TABLE product_batches
    DROP CONSTRAINT IF EXISTS fk_batch_goods_receipt,
    ADD CONSTRAINT fk_batch_goods_receipt FOREIGN KEY (goods_receipt_id) REFERENCES goods_receipts(id);

CREATE INDEX IF NOT EXISTS idx_product_batches_tenant_supplier
    ON product_batches(tenant_id, supplier_id);

CREATE INDEX IF NOT EXISTS idx_product_batches_tenant_po
    ON product_batches(tenant_id, purchase_order_id);

CREATE INDEX IF NOT EXISTS idx_product_batches_tenant_invoice
    ON product_batches(tenant_id, invoice_number);
