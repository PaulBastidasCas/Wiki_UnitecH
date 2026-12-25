-- Solo agrega: la versión anterior de la aplicación puede seguir funcionando sobre este esquema.

-- 1. Cuentas ------------------------------------------------------------------
ALTER TABLE users ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN token_version  INTEGER NOT NULL DEFAULT 0;

-- Hasta ahora, una cuenta estaba verificada si tenía algún código usado.
UPDATE users u
   SET email_verified = TRUE
 WHERE EXISTS (SELECT 1 FROM verification_codes v WHERE v.email = u.email AND v.used);

-- Si la base creaba las cuentas inactivas hasta verificarlas, se activan las pendientes:
-- desde ahora is_active solo indica si un administrador desactivó la cuenta.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
                WHERE table_schema = current_schema() AND table_name = 'users'
                  AND column_name = 'is_active' AND column_default ILIKE 'false%') THEN
        UPDATE users SET is_active = TRUE WHERE NOT email_verified AND is_active IS NOT TRUE;
    END IF;
END $$;
UPDATE users SET is_active = TRUE WHERE is_active IS NULL;

-- 2. Códigos y enlaces --------------------------------------------------------
-- Los pendientes mezclan verificación y recuperación, así que se anulan. Quien esperaba uno pide otro.
DELETE FROM verification_codes WHERE used IS NOT TRUE;
ALTER TABLE verification_codes ADD COLUMN attempts INTEGER NOT NULL DEFAULT 0;
CREATE INDEX IF NOT EXISTS idx_verification_codes_email ON verification_codes (email);

CREATE TABLE password_reset_tokens (
    id         SERIAL PRIMARY KEY,
    user_id    INTEGER     NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP   NOT NULL
);
CREATE INDEX idx_password_reset_tokens_user ON password_reset_tokens (user_id);

-- 3. Historial de artículos ---------------------------------------------------
CREATE TABLE article_revisions (
    id          SERIAL PRIMARY KEY,
    article_id  INTEGER      NOT NULL REFERENCES articles (id) ON DELETE CASCADE,
    title       VARCHAR(200) NOT NULL,
    snapshot    TEXT         NOT NULL,
    replaced_by VARCHAR(50)  NOT NULL,
    created_at  TIMESTAMP    NOT NULL
);
CREATE INDEX idx_article_revisions_article ON article_revisions (article_id, id DESC);

-- 4. Índices de las relaciones ------------------------------------------------
CREATE INDEX IF NOT EXISTS idx_sections_article ON sections (article_id);
CREATE INDEX IF NOT EXISTS idx_sections_parent ON sections (parent_id);
CREATE INDEX IF NOT EXISTS idx_article_authors_user ON article_authors (user_id);

-- 5. Supabase publica las tablas de "public" en su API REST. Con RLS activo y sin políticas quedan
--    cerradas ahí; esta aplicación no se ve afectada porque se conecta como dueña de las tablas.
ALTER TABLE password_reset_tokens ENABLE ROW LEVEL SECURITY;
ALTER TABLE article_revisions     ENABLE ROW LEVEL SECURITY;
