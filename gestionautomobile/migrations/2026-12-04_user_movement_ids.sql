BEGIN;

CREATE SEQUENCE IF NOT EXISTS user_id_seq START WITH 1;
CREATE SEQUENCE IF NOT EXISTS mouvement_reservation_id_seq START WITH 1;

CREATE TEMP TABLE user_id_map (
    old_id VARCHAR(50) PRIMARY KEY,
    new_id VARCHAR(50) NOT NULL UNIQUE
) ON COMMIT DROP;

CREATE TEMP TABLE mouvement_reservation_id_map (
    old_id VARCHAR(50) PRIMARY KEY,
    new_id VARCHAR(50) NOT NULL UNIQUE
) ON COMMIT DROP;

DO $$
DECLARE
  current_user_max BIGINT;
  current_movement_max BIGINT;
  sequence_value BIGINT;
  sequence_called BOOLEAN;
  fk RECORD;
  fk_definition TEXT;
BEGIN
  SELECT COALESCE(MAX(SUBSTRING(id FROM '^USR([0-9]+)$')::BIGINT), 0)
    INTO current_user_max
    FROM users
    WHERE id ~ '^USR[0-9]+$';

  INSERT INTO user_id_map (old_id, new_id)
  SELECT id, 'USR' || LPAD((current_user_max + row_num)::TEXT, 3, '0')
  FROM (
    SELECT id, ROW_NUMBER() OVER (ORDER BY email, id) AS row_num
    FROM users
    WHERE id !~ '^USR[0-9]+$'
  ) AS legacy_users;

  SELECT COALESCE(MAX(SUBSTRING(id_mvt_reservation FROM '^MR([0-9]+)$')::BIGINT), 0)
    INTO current_movement_max
    FROM mouvement_reservation
    WHERE id_mvt_reservation ~ '^MR[0-9]+$';

  INSERT INTO mouvement_reservation_id_map (old_id, new_id)
  SELECT id_mvt_reservation,
         'MR' || LPAD((current_movement_max + row_num)::TEXT, 3, '0')
  FROM (
    SELECT id_mvt_reservation,
           ROW_NUMBER() OVER (ORDER BY id_mvt_reservation) AS row_num
    FROM mouvement_reservation
    WHERE id_mvt_reservation !~ '^MR[0-9]+$'
  ) AS legacy_movements;

  FOR fk IN
    SELECT conrelid::REGCLASS AS table_name,
           conname,
           PG_GET_CONSTRAINTDEF(oid) AS definition
    FROM pg_constraint
    WHERE contype = 'f'
      AND confrelid IN ('users'::REGCLASS, 'mouvement_reservation'::REGCLASS)
  LOOP
    IF POSITION('ON UPDATE CASCADE' IN UPPER(fk.definition)) = 0 THEN
      EXECUTE FORMAT('ALTER TABLE %s DROP CONSTRAINT %I', fk.table_name, fk.conname);

      IF fk.definition ~* ' ON UPDATE (NO ACTION|RESTRICT|CASCADE|SET NULL|SET DEFAULT)' THEN
        fk_definition := REGEXP_REPLACE(
          fk.definition,
          ' ON UPDATE (NO ACTION|RESTRICT|CASCADE|SET NULL|SET DEFAULT)',
          ' ON UPDATE CASCADE',
          'i'
        );
      ELSIF UPPER(fk.definition) LIKE '% NOT DEFERRABLE' THEN
        fk_definition := REGEXP_REPLACE(fk.definition, ' NOT DEFERRABLE$', '')
                         || ' ON UPDATE CASCADE NOT DEFERRABLE';
      ELSIF POSITION(' DEFERRABLE' IN UPPER(fk.definition)) > 0 THEN
        fk_definition := REGEXP_REPLACE(
          fk.definition,
          ' DEFERRABLE',
          ' ON UPDATE CASCADE DEFERRABLE'
        );
      ELSE
        fk_definition := fk.definition || ' ON UPDATE CASCADE';
      END IF;

      EXECUTE FORMAT(
        'ALTER TABLE %s ADD CONSTRAINT %I %s',
        fk.table_name,
        fk.conname,
        fk_definition
      );
    END IF;
  END LOOP;

  UPDATE users AS u
  SET id = m.new_id
  FROM user_id_map AS m
  WHERE u.id = m.old_id;

  UPDATE mouvement_reservation AS mr
  SET id_mvt_reservation = m.new_id
  FROM mouvement_reservation_id_map AS m
  WHERE mr.id_mvt_reservation = m.old_id;

  UPDATE mouvement_reservation AS mr
  SET type_mvt = 'CREATION_RESERVATION'
  FROM mouvement_reservation_id_map AS m
  WHERE mr.id_mvt_reservation = m.new_id
    AND m.old_id = 'MVT-RESERVATION-CREATION';

  SELECT COALESCE(MAX(SUBSTRING(id FROM '^USR([0-9]+)$')::BIGINT), 0)
    INTO current_user_max
    FROM users
    WHERE id ~ '^USR[0-9]+$';
  SELECT last_value, is_called INTO sequence_value, sequence_called FROM user_id_seq;
  PERFORM setval(
    'user_id_seq',
    GREATEST(current_user_max + 1, sequence_value + CASE WHEN sequence_called THEN 1 ELSE 0 END),
    false
  );

  SELECT COALESCE(MAX(SUBSTRING(id_mvt_reservation FROM '^MR([0-9]+)$')::BIGINT), 0)
    INTO current_movement_max
    FROM mouvement_reservation
    WHERE id_mvt_reservation ~ '^MR[0-9]+$';
  SELECT last_value, is_called INTO sequence_value, sequence_called
    FROM mouvement_reservation_id_seq;
  PERFORM setval(
    'mouvement_reservation_id_seq',
    GREATEST(current_movement_max + 1, sequence_value + CASE WHEN sequence_called THEN 1 ELSE 0 END),
    false
  );
END $$;

COMMIT;
