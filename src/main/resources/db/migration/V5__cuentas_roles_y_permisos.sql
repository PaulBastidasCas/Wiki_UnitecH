-- 1. Altas --------------------------------------------------------------------
-- El disparador anterior guardaba todo como inactivo, sin importar lo que pidiera la aplicación: los
-- artículos nuevos quedaban ocultos y las cuentas nuevas no podían entrar ni después de verificarse.
CREATE OR REPLACE FUNCTION set_creation_timestamps() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.created_at := NOW();
    NEW.updated_at := NOW();
    NEW.is_active := COALESCE(NEW.is_active, TRUE);
    NEW.deactivated_at := NULL;
    RETURN NEW;
END $$;

DROP TRIGGER IF EXISTS trg_insert_user ON users;
CREATE TRIGGER trg_insert_user BEFORE INSERT ON users
    FOR EACH ROW EXECUTE FUNCTION set_creation_timestamps();
DROP TRIGGER IF EXISTS trg_insert_article ON articles;
CREATE TRIGGER trg_insert_article BEFORE INSERT ON articles
    FOR EACH ROW EXECUTE FUNCTION set_creation_timestamps();

ALTER TABLE users ALTER COLUMN is_active SET DEFAULT TRUE;

-- 2. Roles --------------------------------------------------------------------
-- La aplicación solo reconoce USER, EDITOR y ADMIN. Con ADMINISTRADOR nadie llegaba a administrar.
UPDATE users SET role_id = (SELECT id FROM roles WHERE name = 'ADMIN')
 WHERE role_id = (SELECT id FROM roles WHERE name = 'ADMINISTRADOR');
UPDATE users SET role_id = (SELECT id FROM roles WHERE name = 'USER')
 WHERE role_id = (SELECT id FROM roles WHERE name = 'USUARIO');
DELETE FROM roles WHERE name IN ('ADMINISTRADOR', 'USUARIO');

-- 3. Permisos -----------------------------------------------------------------
-- Supabase publica las tablas de "public" en su propia API. Esta aplicación no la usa: se conecta
-- como dueña de las tablas, así que cerrar ese acceso no la afecta.
-- flyway_schema_history queda fuera porque Flyway la está usando mientras corre esta migración.
DO $$
DECLARE
    item RECORD;
    cliente TEXT;
BEGIN
    FOR item IN
        SELECT c.relname, c.relkind FROM pg_class c
         WHERE c.relnamespace = current_schema()::regnamespace
           AND c.relkind IN ('r', 'v', 'S') AND c.relname <> 'flyway_schema_history'
    LOOP
        IF item.relkind = 'r' THEN
            EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', item.relname);
        END IF;
        FOREACH cliente IN ARRAY ARRAY['anon', 'authenticated'] LOOP
            IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = cliente) THEN
                EXECUTE format('REVOKE ALL ON %s %I FROM %I',
                               CASE item.relkind WHEN 'S' THEN 'SEQUENCE' ELSE 'TABLE' END, item.relname, cliente);
            END IF;
        END LOOP;
    END LOOP;

    -- Lo mismo para las tablas que se creen después.
    FOREACH cliente IN ARRAY ARRAY['anon', 'authenticated'] LOOP
        IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = cliente) THEN
            EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA %I REVOKE ALL ON TABLES FROM %I', current_schema(), cliente);
            EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA %I REVOKE ALL ON SEQUENCES FROM %I', current_schema(), cliente);
        END IF;
    END LOOP;
END $$;
