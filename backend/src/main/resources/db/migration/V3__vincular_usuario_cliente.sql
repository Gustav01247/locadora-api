-- =====================================================================
-- V3__vincular_usuario_cliente.sql - Vínculo opcional entre Usuário e Cliente
-- =====================================================================

ALTER TABLE usuario ADD COLUMN cliente_codigo BIGINT;
ALTER TABLE usuario ADD CONSTRAINT fk_usuario_cliente FOREIGN KEY (cliente_codigo) REFERENCES cliente(codigo);
CREATE INDEX idx_usuario_cliente ON usuario(cliente_codigo);
