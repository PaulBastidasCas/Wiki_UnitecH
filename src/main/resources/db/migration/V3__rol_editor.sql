-- El frontend ofrece el rol EDITOR, pero en una base nueva solo existían USER y ADMIN.
-- Donde ya existe, no cambia nada.
INSERT INTO roles (name)
SELECT 'EDITOR'
 WHERE NOT EXISTS (SELECT 1 FROM roles WHERE upper(name) = 'EDITOR')
ON CONFLICT DO NOTHING;
