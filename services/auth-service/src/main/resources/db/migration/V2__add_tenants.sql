CREATE TABLE auth.tenants (
    id         uuid PRIMARY KEY,
    name       text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);

-- Sem FK para auth.tenants: multi-tenant "leve" (ver specs/progress.md) não tem
-- CRUD de tenant nesta fase, só o bootstrap manual via SQL (README.md). Uma FK
-- exigiria seed de tenant em todo teste de persistência sem trazer benefício
-- real ainda.
ALTER TABLE auth.users ADD COLUMN tenant_id uuid NOT NULL;

CREATE INDEX idx_users_tenant_id ON auth.users (tenant_id);
