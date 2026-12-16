-- Données de simulation pour car_media
-- Cible : les 50 voitures importées (chassis_number commençant par TESTMAD),
-- dont les id sont des UUID. Chaque voiture reçoit 1, 2 ou 3 photos (cycle 3,2,1,2,3,1,2,3,1,2).
-- Les noms de fichiers suivent l'ordre du châssis : testcar001-1.jpg ... testcar050-x.jpg
-- Les id des médias vont de CM101 à CM200 (ceux de CM001 à CM007 restent intacts).

WITH cars AS (
    SELECT id,
           row_number() OVER (ORDER BY chassis_number) AS rn
    FROM car
    WHERE chassis_number LIKE 'TESTMAD%'
),
plan AS (
    SELECT id,
           rn,
           (ARRAY[3,2,1,2,3,1,2,3,1,2])[((rn - 1) % 10) + 1] AS nb
    FROM cars
)
INSERT INTO car_media (id, url, id_car)
SELECT 'CM' || (100 + row_number() OVER (ORDER BY p.rn, k)),
       '/uploads/cars/testcar' || lpad(p.rn::text, 3, '0') || '-' || k || '.jpg',
       p.id
FROM plan p
CROSS JOIN LATERAL generate_series(1, p.nb) AS k;