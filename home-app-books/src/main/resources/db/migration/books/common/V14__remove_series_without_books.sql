DELETE FROM series_genre WHERE series_id NOT IN (SELECT series_id FROM book WHERE series_id IS NOT NULL);
DELETE FROM series WHERE id NOT IN (SELECT series_id FROM book WHERE series_id IS NOT NULL);
