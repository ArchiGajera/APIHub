SELECT a.id, a.name, a.description, c.name AS category, o.name AS provider, count(*) OVER () AS total
FROM apis a JOIN api_categories c ON c.id = a.category_id JOIN organizations o ON o.id = a.organization_id
WHERE a.status = 'PUBLISHED' AND a.deleted_at IS NULL
  AND (:category = 0 OR a.category_id = :category)
  AND (strpos(lower(a.name), lower(:q)) > 0 OR strpos(lower(a.description), lower(:q)) > 0)
ORDER BY CASE WHEN :sort = 'name' THEN lower(a.name) END, a.created_at DESC, a.id
LIMIT 24 OFFSET :page * 24
