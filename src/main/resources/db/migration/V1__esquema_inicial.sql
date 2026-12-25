-- Esquema de partida, reconstruido a partir de las entidades JPA.
-- Solo se ejecuta en una base vacía: en una que ya tiene tablas, Flyway la da por aplicada.

CREATE TABLE roles (
    id   SERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);
INSERT INTO roles (name) VALUES ('USER'), ('ADMIN');

CREATE TABLE users (
    id                  SERIAL PRIMARY KEY,
    username            VARCHAR(50)  NOT NULL UNIQUE,
    email               VARCHAR(100) NOT NULL UNIQUE,
    password            VARCHAR(255) NOT NULL,
    profile_picture_url VARCHAR(500),
    role_id             INTEGER      NOT NULL REFERENCES roles (id),
    is_active           BOOLEAN      DEFAULT TRUE,
    deactivated_at      TIMESTAMP,
    created_at          TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE verification_codes (
    id         SERIAL PRIMARY KEY,
    email      VARCHAR(100) NOT NULL,
    code       VARCHAR(10)  NOT NULL,
    expires_at TIMESTAMP    NOT NULL,
    used       BOOLEAN      DEFAULT FALSE,
    created_at TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE articles (
    id              SERIAL PRIMARY KEY,
    title           VARCHAR(200) NOT NULL,
    content         TEXT         NOT NULL,
    cover_image_url VARCHAR(255),
    is_active       BOOLEAN      DEFAULT TRUE,
    deactivated_at  TIMESTAMP,
    created_at      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE article_authors (
    article_id INTEGER NOT NULL REFERENCES articles (id) ON DELETE CASCADE,
    user_id    INTEGER NOT NULL REFERENCES users (id),
    PRIMARY KEY (article_id, user_id)
);

CREATE TABLE sections (
    id          SERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description TEXT,
    article_id  INTEGER      NOT NULL REFERENCES articles (id) ON DELETE CASCADE,
    parent_id   INTEGER      REFERENCES sections (id),
    image_url   VARCHAR(255),
    created_at  TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

CREATE FUNCTION fn_set_timestamps() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.updated_at := CURRENT_TIMESTAMP;
    IF NEW.is_active IS FALSE AND OLD.is_active IS DISTINCT FROM FALSE THEN
        NEW.deactivated_at := CURRENT_TIMESTAMP;
    ELSIF NEW.is_active THEN
        NEW.deactivated_at := NULL;
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER trg_users_timestamps BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION fn_set_timestamps();
CREATE TRIGGER trg_articles_timestamps BEFORE UPDATE ON articles
    FOR EACH ROW EXECUTE FUNCTION fn_set_timestamps();

CREATE VIEW vw_active_articles AS
SELECT a.id,
       a.title,
       a.content,
       a.created_at,
       a.updated_at,
       (SELECT s.name FROM sections s
         WHERE s.article_id = a.id AND s.parent_id IS NULL
         ORDER BY s.id LIMIT 1) AS section_name,
       (SELECT COALESCE(json_agg(json_build_object('id', u.id, 'username', u.username) ORDER BY u.id), '[]'::json)
          FROM article_authors aa JOIN users u ON u.id = aa.user_id
         WHERE aa.article_id = a.id) AS authors
  FROM articles a
 WHERE a.is_active;
