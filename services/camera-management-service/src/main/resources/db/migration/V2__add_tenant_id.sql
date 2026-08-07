-- tenant_id é opaco aqui (sem FK para auth.tenants — nenhum serviço acessa a
-- tabela de outro, ver CLAUDE.md). Denormalizado em cameras/gateways (copiado
-- do site na criação) para não exigir join a cada leitura.
ALTER TABLE camera_mgmt.sites ADD COLUMN tenant_id uuid NOT NULL;
CREATE INDEX idx_sites_tenant_id ON camera_mgmt.sites (tenant_id);

ALTER TABLE camera_mgmt.cameras ADD COLUMN tenant_id uuid NOT NULL;
CREATE INDEX idx_cameras_tenant_id ON camera_mgmt.cameras (tenant_id);

ALTER TABLE camera_mgmt.gateways ADD COLUMN tenant_id uuid NOT NULL;
CREATE INDEX idx_gateways_tenant_id ON camera_mgmt.gateways (tenant_id);
