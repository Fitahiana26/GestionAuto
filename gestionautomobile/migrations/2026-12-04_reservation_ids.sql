CREATE SEQUENCE IF NOT EXISTS reservation_id_seq START WITH 1;

DO $$
DECLARE
  current_max BIGINT;
  sequence_value BIGINT;
  sequence_called BOOLEAN;
BEGIN
  SELECT COALESCE(MAX(SUBSTRING(id FROM '^RES([0-9]+)$')::BIGINT), 0)
    INTO current_max
    FROM reservation
    WHERE id ~ '^RES[0-9]+$';

  WITH legacy_ids AS (
    SELECT id, ROW_NUMBER() OVER (ORDER BY reservation_date NULLS LAST, id) AS row_num
    FROM reservation
    WHERE id !~ '^RES[0-9]+$'
  )
  UPDATE reservation AS r
  SET id = 'RES' || LPAD((current_max + legacy_ids.row_num)::TEXT, 3, '0')
  FROM legacy_ids
  WHERE r.id = legacy_ids.id;

  SELECT COALESCE(MAX(SUBSTRING(id FROM '^RES([0-9]+)$')::BIGINT), 0)
    INTO current_max
    FROM reservation
    WHERE id ~ '^RES[0-9]+$';

  SELECT last_value, is_called
    INTO sequence_value, sequence_called
    FROM reservation_id_seq;

  PERFORM setval(
    'reservation_id_seq',
    GREATEST(current_max + 1, sequence_value + CASE WHEN sequence_called THEN 1 ELSE 0 END),
    false
  );
END $$;
