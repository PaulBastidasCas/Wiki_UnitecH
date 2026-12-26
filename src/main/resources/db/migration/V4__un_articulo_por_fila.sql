-- La vista que ya existía en producción unía las secciones y los autores: un artículo con nueve
-- secciones salía nueve veces en el listado. Aquí cada artículo activo ocupa una sola fila.
-- Solo cambia la consulta: no se borra ni se modifica ningún artículo.
DROP VIEW IF EXISTS vw_active_articles;

CREATE VIEW vw_active_articles AS
SELECT a.id,
       a.title,
       a.content,
       a.created_at,
       a.updated_at,
       (SELECT s.name
          FROM sections s
         WHERE s.article_id = a.id AND s.parent_id IS NULL
         ORDER BY s.id
         LIMIT 1) AS section_name,
       (SELECT COALESCE(json_agg(json_build_object('id', u.id, 'username', u.username) ORDER BY u.id), '[]'::json)
          FROM users u
         WHERE u.id IN (SELECT aa.user_id FROM article_authors aa WHERE aa.article_id = a.id)) AS authors
  FROM articles a
 WHERE a.is_active;
