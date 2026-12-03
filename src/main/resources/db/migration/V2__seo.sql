-- SEO: endereço amigável das vagas (/vaga/<slug>-<id>) e logo das empresas.
ALTER TABLE vagas ADD COLUMN slug VARCHAR(200);
ALTER TABLE empresas ADD COLUMN logo_url VARCHAR(500);
