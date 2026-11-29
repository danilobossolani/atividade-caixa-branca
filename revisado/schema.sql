-- Esquema esperado pela versão revisada (MySQL).
-- A senha deixa de ser guardada em texto: ficam o hash PBKDF2 e o salt, ambos em Base64.
CREATE TABLE usuarios (
    usuario     VARCHAR(50)  NOT NULL PRIMARY KEY,
    nome        VARCHAR(100) NOT NULL,
    senha_hash  VARCHAR(64)  NOT NULL,
    senha_salt  VARCHAR(32)  NOT NULL
);

-- Usuário de banco usado pela aplicação, apenas com leitura na tabela de usuários
-- (substitui o uso de root). Defina a senha fora do repositório.
-- CREATE USER 'app_login'@'%' IDENTIFIED BY '<definir fora do repositório>';
-- GRANT SELECT ON loja.usuarios TO 'app_login'@'%';

-- Migração: as senhas atuais em texto puro precisam ser convertidas com
-- HashSenha.gerarSalt() e HashSenha.gerarHash(senha, salt) antes de remover a coluna antiga.
