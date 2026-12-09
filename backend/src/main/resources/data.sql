-- Agências iniciais
INSERT INTO agencia (nome, cidade, estado, endereco, telefone, horario_abertura, horario_fechamento, ativa)
VALUES ('Via Aeroporto Eduardo Gomes', 'Manaus', 'AM', 'Av. Santos Dumont, 1350 - Tarumã', '(92) 3652-1000', '06:00:00', '23:30:00', true);

INSERT INTO agencia (nome, cidade, estado, endereco, telefone, horario_abertura, horario_fechamento, ativa)
VALUES ('Via Manaus Centro', 'Manaus', 'AM', 'Av. Eduardo Ribeiro, 620 - Centro', '(92) 3234-2000', '08:00:00', '20:00:00', true);

INSERT INTO agencia (nome, cidade, estado, endereco, telefone, horario_abertura, horario_fechamento, ativa)
VALUES ('Via Adrianópolis', 'Manaus', 'AM', 'Av. Mário Ypiranga, 1100 - Adrianópolis', '(92) 3642-3000', '08:00:00', '21:00:00', true);

-- Categorias iniciais
INSERT INTO categoria (nome, valor_diaria) VALUES ('Econômico', 120.00);
INSERT INTO categoria (nome, valor_diaria) VALUES ('SUV', 250.00);
INSERT INTO categoria (nome, valor_diaria) VALUES ('Sedan Premium', 320.00);

-- Veículos iniciais
INSERT INTO veiculo (placa, modelo, marca, ano, status, categoria_codigo, imagem_url, cambio, lugares, portas, capacidade_malas, combustivel, ar_condicionado) 
VALUES ('ABC1D23', 'Onix 1.0 Turbo', 'Chevrolet', 2024, 'DISPONIVEL', 1, '/cars/hatch-economico.jpg', 'AUTOMATICO', 5, 4, 2, 'Flex', true);

INSERT INTO veiculo (placa, modelo, marca, ano, status, categoria_codigo, imagem_url, cambio, lugares, portas, capacidade_malas, combustivel, ar_condicionado) 
VALUES ('XYZ9K88', 'Corolla XEi', 'Toyota', 2023, 'DISPONIVEL', 3, '/cars/sedan-premium.jpg', 'AUTOMATICO', 5, 4, 3, 'Flex', true);

INSERT INTO veiculo (placa, modelo, marca, ano, status, categoria_codigo, imagem_url, cambio, lugares, portas, capacidade_malas, combustivel, ar_condicionado) 
VALUES ('JEP4X44', 'Renegade Longitude', 'Jeep', 2024, 'DISPONIVEL', 2, '/cars/suv-urbano.jpg', 'AUTOMATICO', 5, 4, 3, 'Flex', true);

INSERT INTO veiculo (placa, modelo, marca, ano, status, categoria_codigo, imagem_url, cambio, lugares, portas, capacidade_malas, combustivel, ar_condicionado) 
VALUES ('VWB2C14', 'Polo Track', 'Volkswagen', 2025, 'DISPONIVEL', 1, '/cars/hatch-economico.jpg', 'MANUAL', 5, 4, 2, 'Flex', true);

INSERT INTO veiculo (placa, modelo, marca, ano, status, categoria_codigo, imagem_url, cambio, lugares, portas, capacidade_malas, combustivel, ar_condicionado) 
VALUES ('FIA3D25', 'Argo Drive', 'Fiat', 2024, 'DISPONIVEL', 1, '/cars/hatch-economico.jpg', 'MANUAL', 5, 4, 2, 'Flex', true);

INSERT INTO veiculo (placa, modelo, marca, ano, status, categoria_codigo, imagem_url, cambio, lugares, portas, capacidade_malas, combustivel, ar_condicionado) 
VALUES ('HYU4E36', 'HB20 Limited', 'Hyundai', 2025, 'DISPONIVEL', 1, '/cars/hatch-economico.jpg', 'AUTOMATICO', 5, 4, 2, 'Flex', true);

INSERT INTO veiculo (placa, modelo, marca, ano, status, categoria_codigo, imagem_url, cambio, lugares, portas, capacidade_malas, combustivel, ar_condicionado) 
VALUES ('REN5F47', 'Kwid Zen', 'Renault', 2024, 'DISPONIVEL', 1, '/cars/hatch-economico.jpg', 'MANUAL', 5, 4, 2, 'Flex', true);

INSERT INTO veiculo (placa, modelo, marca, ano, status, categoria_codigo, imagem_url, cambio, lugares, portas, capacidade_malas, combustivel, ar_condicionado) 
VALUES ('HYU6G58', 'Creta Platinum', 'Hyundai', 2025, 'DISPONIVEL', 2, '/cars/suv-urbano.jpg', 'AUTOMATICO', 5, 4, 3, 'Flex', true);

INSERT INTO veiculo (placa, modelo, marca, ano, status, categoria_codigo, imagem_url, cambio, lugares, portas, capacidade_malas, combustivel, ar_condicionado) 
VALUES ('VWC7H69', 'T-Cross Highline', 'Volkswagen', 2025, 'DISPONIVEL', 2, '/cars/suv-urbano.jpg', 'AUTOMATICO', 5, 4, 3, 'Flex', true);

INSERT INTO veiculo (placa, modelo, marca, ano, status, categoria_codigo, imagem_url, cambio, lugares, portas, capacidade_malas, combustivel, ar_condicionado) 
VALUES ('CHV8J70', 'Tracker Premier', 'Chevrolet', 2024, 'DISPONIVEL', 2, '/cars/suv-urbano.jpg', 'AUTOMATICO', 5, 4, 3, 'Flex', true);

INSERT INTO veiculo (placa, modelo, marca, ano, status, categoria_codigo, imagem_url, cambio, lugares, portas, capacidade_malas, combustivel, ar_condicionado) 
VALUES ('JEP9K81', 'Compass Longitude', 'Jeep', 2025, 'DISPONIVEL', 2, '/cars/suv-urbano.jpg', 'AUTOMATICO', 5, 4, 4, 'Flex', true);

INSERT INTO veiculo (placa, modelo, marca, ano, status, categoria_codigo, imagem_url, cambio, lugares, portas, capacidade_malas, combustivel, ar_condicionado) 
VALUES ('HND1L92', 'Civic Touring', 'Honda', 2024, 'DISPONIVEL', 3, '/cars/sedan-premium.jpg', 'AUTOMATICO', 5, 4, 4, 'Híbrido', true);

INSERT INTO veiculo (placa, modelo, marca, ano, status, categoria_codigo, imagem_url, cambio, lugares, portas, capacidade_malas, combustivel, ar_condicionado) 
VALUES ('NSN2M03', 'Sentra Exclusive', 'Nissan', 2025, 'DISPONIVEL', 3, '/cars/sedan-premium.jpg', 'AUTOMATICO', 5, 4, 4, 'Gasolina', true);

-- Clientes iniciais com endereço embutido
INSERT INTO cliente (nome, cnh, telefone, ativo, logradouro, numero, complemento, bairro, cep, cidade, estado) 
VALUES ('Carlos Eduardo Souza', '12345678900', '(92) 99123-4567', true, 'Av. Djalma Batista', '1000', 'Bloco B, Sala 304', 'Chapada', '69050-010', 'Manaus', 'AM');

INSERT INTO cliente (nome, cnh, telefone, ativo, logradouro, numero, complemento, bairro, cep, cidade, estado) 
VALUES ('Maria Santos Oliveira', '98765432100', '(92) 99222-3344', true, 'Rua Pará', '250', NULL, 'Nossa Senhora das Graças', '69053-070', 'Manaus', 'AM');
