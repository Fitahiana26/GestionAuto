-- Ajoute le client acheteur sur les ventes (entité Sale.user -> colonne id_user).
-- A exécuter une fois sur chaque base existante.
ALTER TABLE sale
    ADD COLUMN IF NOT EXISTS id_user VARCHAR(50) REFERENCES users(id);

-- Reprise des ventes existantes : on rattache le client de la réservation de la même voiture.
UPDATE sale s
SET id_user = (
    SELECT r.id_user FROM reservation r
    WHERE r.id_car = s.id_car
    ORDER BY r.reservation_date DESC
    LIMIT 1
)
WHERE s.id_user IS NULL;

-- Vérifier d'abord : SELECT id FROM sale WHERE id_user IS NULL;
-- S'il n'y en a plus, rendre la colonne obligatoire comme dans l'entité :
-- ALTER TABLE sale ALTER COLUMN id_user SET NOT NULL;
