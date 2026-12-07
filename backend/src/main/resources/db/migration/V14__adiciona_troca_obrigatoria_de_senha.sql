-- Adiciona o controle de troca obrigatoria de senha.
-- Preserva o acesso das contas existentes e de demonstracao.

ALTER TABLE usuarios
    ADD COLUMN deve_trocar_senha BOOLEAN NOT NULL DEFAULT FALSE;
