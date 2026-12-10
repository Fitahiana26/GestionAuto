-- Séquence des identifiants utilisateurs USR001, USR002... (UserRepository.nextIdNumber).
-- Sans elle, toute création de compte (inscription sur le site, client enregistré à l'agence)
-- échoue en erreur 500 « la relation user_id_seq n'existe pas ».
-- Idempotent : peut être exécuté plusieurs fois, ne renomme aucun identifiant existant.
DO $$
DECLARE
  current_user_max BIGINT;
  sequence_value BIGINT;
  sequence_called BOOLEAN;
BEGIN
  SELECT COALESCE(MAX(SUBSTRING(id FROM '^USR([0-9]+)$')::BIGINT), 0)
    INTO current_user_max
    FROM users;

  IF to_regclass('user_id_seq') IS NULL THEN
    EXECUTE format('CREATE SEQUENCE user_id_seq START WITH %s', current_user_max + 1);
  ELSE
    SELECT last_value, is_called INTO sequence_value, sequence_called FROM user_id_seq;
    PERFORM setval(
      'user_id_seq',
      GREATEST(current_user_max + 1, sequence_value + CASE WHEN sequence_called THEN 1 ELSE 0 END),
      false
    );
  END IF;
END $$;
