-- Réservations : compteurs d'identifiants et dates d'expiration (idempotent, peut être relancé).
--
-- 1. Erreur 500 à la création d'une réservation : le compteur mouvement_reservation_id_seq
--    n'existait pas dans les bases où 2026-12-04_user_movement_ids.sql n'a pas été exécutée.
--    Les deux compteurs sont créés s'ils manquent, puis placés APRÈS le plus grand identifiant
--    existant (jamais en arrière) : un compteur en retard ferait réutiliser RES001 / MR001.
-- 2. Les réservations sans date d'expiration reçoivent reservation_date + 7 jours
--    (même règle que Reservation.VALIDITY_DAYS côté Java).

BEGIN;

CREATE SEQUENCE IF NOT EXISTS reservation_id_seq START WITH 1;
CREATE SEQUENCE IF NOT EXISTS mouvement_reservation_id_seq START WITH 1;

DO $$
DECLARE
  current_max BIGINT;
  sequence_value BIGINT;
  sequence_called BOOLEAN;
BEGIN
  SELECT COALESCE(MAX(SUBSTRING(id FROM '^RES([0-9]+)$')::BIGINT), 0)
    INTO current_max
    FROM reservation;
  SELECT last_value, is_called INTO sequence_value, sequence_called FROM reservation_id_seq;
  PERFORM setval(
    'reservation_id_seq',
    GREATEST(current_max + 1, sequence_value + CASE WHEN sequence_called THEN 1 ELSE 0 END),
    false
  );

  SELECT COALESCE(MAX(SUBSTRING(id_mvt_reservation FROM '^MR([0-9]+)$')::BIGINT), 0)
    INTO current_max
    FROM mouvement_reservation;
  SELECT last_value, is_called INTO sequence_value, sequence_called FROM mouvement_reservation_id_seq;
  PERFORM setval(
    'mouvement_reservation_id_seq',
    GREATEST(current_max + 1, sequence_value + CASE WHEN sequence_called THEN 1 ELSE 0 END),
    false
  );
END $$;

UPDATE reservation
SET expiration_date = reservation_date + 7
WHERE expiration_date IS NULL
  AND reservation_date IS NOT NULL;

COMMIT;
