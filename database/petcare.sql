CREATE DATABASE IF NOT EXISTS petcare
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE petcare;

CREATE TABLE IF NOT EXISTS utilizadores (
    id_utilizador INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(150) NOT NULL,
    nif VARCHAR(9),
    email VARCHAR(191) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    telefone VARCHAR(30),
    morada TEXT,
    tipo VARCHAR(20) NOT NULL DEFAULT 'tutor'
        CHECK (tipo IN ('tutor', 'administrador')),
    data_registo DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS animais (
    id_animal INT AUTO_INCREMENT PRIMARY KEY,
    id_utilizador INTEGER NOT NULL,
    nome VARCHAR(150) NOT NULL,
    especie VARCHAR(20) NOT NULL CHECK (especie IN ('cao', 'gato')),
    raca TEXT,
    sexo VARCHAR(20) CHECK (sexo IN ('macho', 'femea', 'desconhecido')),
    data_nascimento DATE,
    fotografia VARCHAR(500),
    estado VARCHAR(20) NOT NULL DEFAULT 'ativo'
        CHECK (estado IN ('ativo', 'desaparecido', 'falecido')),
    modo_animal_perdido BOOLEAN NOT NULL DEFAULT FALSE,
    data_criacao DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_utilizador) REFERENCES utilizadores(id_utilizador)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS microchips (
    id_microchip INT AUTO_INCREMENT PRIMARY KEY,
    id_animal INTEGER NOT NULL UNIQUE,
    numero VARCHAR(100) NOT NULL UNIQUE,
    FOREIGN KEY (id_animal) REFERENCES animais(id_animal)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS documentos_animais (
    id_documento INT AUTO_INCREMENT PRIMARY KEY,
    id_animal INTEGER NOT NULL,
    tipo VARCHAR(30) NOT NULL CHECK (tipo IN ('boletim_sanitario', 'passaporte')),
    nome_ficheiro TEXT NOT NULL,
    caminho_ficheiro TEXT NOT NULL,
    data_upload DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_animal) REFERENCES animais(id_animal)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS registos_clinicos (
    id_registo INT AUTO_INCREMENT PRIMARY KEY,
    id_animal INTEGER NOT NULL,
    tipo VARCHAR(30) NOT NULL CHECK (tipo IN ('consulta', 'diagnostico', 'exame', 'observacao')),
    descricao TEXT NOT NULL,
    data_registo DATETIME NOT NULL,
    FOREIGN KEY (id_animal) REFERENCES animais(id_animal)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS vacinacoes (
    id_vacinacao INT AUTO_INCREMENT PRIMARY KEY,
    id_animal INTEGER NOT NULL,
    tipo_vacina VARCHAR(100) NOT NULL,
    data_administracao DATE NOT NULL,
    data_validade DATE,
    observacoes TEXT,
    FOREIGN KEY (id_animal) REFERENCES animais(id_animal)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS tratamentos (
    id_tratamento INT AUTO_INCREMENT PRIMARY KEY,
    id_animal INTEGER NOT NULL,
    medicamento VARCHAR(100) NOT NULL,
    indicacoes TEXT,
    data_inicio DATE NOT NULL,
    data_fim DATE,
    FOREIGN KEY (id_animal) REFERENCES animais(id_animal)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CHECK (data_fim IS NULL OR data_fim >= data_inicio)
);

CREATE TABLE IF NOT EXISTS agendamentos (
    id_agendamento INT AUTO_INCREMENT PRIMARY KEY,
    id_animal INTEGER NOT NULL,
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('consulta', 'vacinacao')),
    data_hora DATETIME NOT NULL,
    local TEXT,
    estado VARCHAR(20) NOT NULL DEFAULT 'agendado'
        CHECK (estado IN ('agendado', 'concluido', 'cancelado')),
    observacoes TEXT,
    FOREIGN KEY (id_animal) REFERENCES animais(id_animal)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS notificacoes (
    id_notificacao INT AUTO_INCREMENT PRIMARY KEY,
    id_utilizador INTEGER NOT NULL,
    id_animal INTEGER,
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('vacina', 'consulta', 'medicacao')),
    mensagem TEXT NOT NULL,
    data_envio DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    lida INTEGER NOT NULL DEFAULT 0 CHECK (lida IN (0, 1)),
    FOREIGN KEY (id_utilizador) REFERENCES utilizadores(id_utilizador)
        ON UPDATE CASCADE ON DELETE CASCADE,
    FOREIGN KEY (id_animal) REFERENCES animais(id_animal)
        ON UPDATE CASCADE ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS alertas_perdidos (
    id_alerta INT AUTO_INCREMENT PRIMARY KEY,
    id_animal INTEGER NOT NULL,
    data_desaparecimento TEXT NOT NULL,
    local TEXT NOT NULL,
    descricao TEXT,
    estado VARCHAR(20) NOT NULL DEFAULT 'ativo'
        CHECK (estado IN ('ativo', 'encontrado', 'encerrado')),
    data_resolucao TEXT,
    FOREIGN KEY (id_animal) REFERENCES animais(id_animal)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS contactos_perdidos (
    id_contacto INT AUTO_INCREMENT PRIMARY KEY,
    id_alerta INTEGER NOT NULL,
    nome TEXT NOT NULL,
    email TEXT,
    telefone TEXT,
    mensagem TEXT NOT NULL,
    data_contacto DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_alerta) REFERENCES alertas_perdidos(id_alerta)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS cartoes_digitais (
    id_cartao INT AUTO_INCREMENT PRIMARY KEY,
    id_animal INTEGER NOT NULL UNIQUE,
    qr_code VARCHAR(191) NOT NULL UNIQUE,
    token_publico VARCHAR(191) NOT NULL UNIQUE,
    ativo INTEGER NOT NULL DEFAULT 1 CHECK (ativo IN (0, 1)),
    FOREIGN KEY (id_animal) REFERENCES animais(id_animal)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE INDEX idx_animais_utilizador
    ON animais(id_utilizador);

CREATE INDEX idx_registos_animal_data
    ON registos_clinicos(id_animal, data_registo);

CREATE INDEX idx_vacinacoes_animal_validade
    ON vacinacoes(id_animal, data_validade);

CREATE INDEX idx_agendamentos_data
    ON agendamentos(data_hora, estado);

CREATE INDEX idx_alertas_estado
    ON alertas_perdidos(estado);

