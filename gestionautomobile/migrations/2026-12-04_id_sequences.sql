-- Identifiants lisibles SAL001 / PAY001 : séquences démarrant après le plus grand numéro existant.
-- A exécuter une fois. Les anciens ids UUID restent valides.
DO $$
DECLARE
  s BIGINT;
  p BIGINT;
  sequence_value BIGINT;
  sequence_called BOOLEAN;
BEGIN
  SELECT COALESCE(MAX(SUBSTRING(id FROM '^SAL(\d+)$')::BIGINT), 0) INTO s FROM sale;
  SELECT COALESCE(MAX(SUBSTRING(id FROM '^PAY(\d+)$')::BIGINT), 0) INTO p FROM payment;

  IF to_regclass('sale_id_seq') IS NULL THEN
    EXECUTE format('CREATE SEQUENCE sale_id_seq START WITH %s', s + 1);
  ELSE
    EXECUTE 'SELECT last_value, is_called FROM sale_id_seq'
      INTO sequence_value, sequence_called;
    PERFORM setval(
      'sale_id_seq',
      GREATEST(s + 1, sequence_value + CASE WHEN sequence_called THEN 1 ELSE 0 END),
      false
    );
  END IF;

  IF to_regclass('payment_id_seq') IS NULL THEN
    EXECUTE format('CREATE SEQUENCE payment_id_seq START WITH %s', p + 1);
  ELSE
    EXECUTE 'SELECT last_value, is_called FROM payment_id_seq'
      INTO sequence_value, sequence_called;
    PERFORM setval(
      'payment_id_seq',
      GREATEST(p + 1, sequence_value + CASE WHEN sequence_called THEN 1 ELSE 0 END),
      false
    );
  END IF;
END $$;

-- Optionnel : renommer les ventes/paiements UUID existants (désactiver les FK le temps de la mise à jour)
-- n'est pas fait ici ; dites-le si vous voulez aussi les convertir.
