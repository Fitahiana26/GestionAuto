-- Données de référence nécessaires au fonctionnement de l'application (idempotent).
-- Les identifiants ST00x / MVT00x sont codés en dur dans les services Java.

-- Statuts des voitures / réservations
INSERT INTO status (id, libelle) VALUES
    ('ST001', 'Disponible'),
    ('ST002', 'Réservé'),
    ('ST003', 'Vendu'),
    ('ST004', 'En transit'),
    ('ST005', 'Arrivé'),
    ('ST006', 'Annulé'),
    ('ST007', 'Archivé'),
    ('ST008', 'En réparation'),
    ('ST009', 'En attente de confirmation')
ON CONFLICT (id) DO NOTHING;

-- Types de mouvement de stock (MVT001 : entrée, MVT002 : sortie)
INSERT INTO movement_type (id, movement_type) VALUES
    ('MVT001', 'ENTREE'),
    ('MVT002', 'SORTIE')
ON CONFLICT (id) DO NOTHING;

-- Statuts de paiement (cherchés par libellé : TOTALITE / PARTIEL)
INSERT INTO payment_status (id, libelle)
SELECT v.id, v.libelle FROM (VALUES
    ('PST001', 'PARTIEL'),
    ('PST002', 'TOTALITE')
) AS v(id, libelle)
WHERE NOT EXISTS (SELECT 1 FROM payment_status p WHERE UPPER(p.libelle) = v.libelle)
ON CONFLICT (id) DO NOTHING;

-- Modes de paiement
INSERT INTO payment_category (id, payment_category) VALUES
    ('PC001', 'Espèces'),
    ('PC002', 'Virement'),
    ('PC003', 'Mobile Money'),
    ('PC004', 'Chèque')
ON CONFLICT (id) DO NOTHING;

-- Catégories de dépenses
INSERT INTO expense_category (id, name_category) VALUES
    ('EC001', 'Transport'),
    ('EC002', 'Douane'),
    ('EC003', 'Réparation'),
    ('EC004', 'Autre')
ON CONFLICT (id) DO NOTHING;

-- Marques, catégories, carburants (modèle CSV d'import : Toyota / Berline / Essence)
INSERT INTO brand (id, libelle) VALUES
    ('BR001', 'Toyota'), ('BR002', 'Hyundai'), ('BR003', 'Nissan'),
    ('BR004', 'Peugeot'), ('BR005', 'Renault'), ('BR006', 'Mitsubishi'),
    ('BR007', 'Kia'), ('BR008', 'Suzuki')
ON CONFLICT (id) DO NOTHING;

INSERT INTO category (id, libelle) VALUES
    ('CAT001', 'Berline'), ('CAT002', 'SUV'), ('CAT003', '4x4'),
    ('CAT004', 'Citadine'), ('CAT005', 'Pick-up'), ('CAT006', 'Monospace')
ON CONFLICT (id) DO NOTHING;

INSERT INTO fuel_type (id, libelle) VALUES
    ('FU001', 'Essence'), ('FU002', 'Diesel'),
    ('FU003', 'Hybride'), ('FU004', 'Électrique')
ON CONFLICT (id) DO NOTHING;
