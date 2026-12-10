-- Réparation des données : une voiture dont une réservation est confirmée (acompte versé, ST002)
-- doit avoir le statut "Réservé" (ST002) dans la table car. Les anciennes confirmations laissaient
-- la voiture en "Disponible" (ST001) : elle restait au catalogue et toute nouvelle réservation
-- échouait en 409 Conflict.
-- Idempotent : ne touche ni aux voitures vendues (ST003) ni aux voitures archivées (ST007).
UPDATE car c
   SET id_status = 'ST002'
 WHERE c.id_status NOT IN ('ST002', 'ST003', 'ST007')
   AND EXISTS (SELECT 1
                 FROM reservation r
                WHERE r.id_car = c.id
                  AND r.id_status = 'ST002');
