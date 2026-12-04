-- Convertit les ventes et paiements à identifiant UUID en SALnnn / PAYnnn.
-- A exécuter APRES 2026-12-04_id_sequences.sql, une seule fois, puis redémarrer n'est pas nécessaire.
BEGIN;

DO $$
DECLARE r RECORD; new_id TEXT;
BEGIN
  -- Ventes : on copie la ligne sous le nouvel id, on repointe les enfants, puis on supprime l'ancienne.
  FOR r IN SELECT id FROM sale WHERE id !~ '^SAL\d+$' ORDER BY date_of_sale, id LOOP
    new_id := 'SAL' || lpad(nextval('sale_id_seq')::TEXT, 3, '0');
    INSERT INTO sale (id, due_date, remaining_amount, selling_price, date_of_sale, id_car, id_user)
      SELECT new_id, due_date, remaining_amount, selling_price, date_of_sale, id_car, id_user
      FROM sale WHERE id = r.id;
    UPDATE payment  SET id_sale = new_id WHERE id_sale = r.id;
    UPDATE document SET id_sale = new_id WHERE id_sale = r.id;
    DELETE FROM sale WHERE id = r.id;
  END LOOP;

  -- Paiements : aucune table ne les référence.
  FOR r IN SELECT id FROM payment WHERE id !~ '^PAY\d+$' ORDER BY date_payement, id LOOP
    new_id := 'PAY' || lpad(nextval('payment_id_seq')::TEXT, 3, '0');
    UPDATE payment SET id = new_id WHERE id = r.id;
  END LOOP;
END $$;

COMMIT;

-- Contrôle :
-- SELECT id, id_user FROM sale;  SELECT id, id_sale FROM payment;
