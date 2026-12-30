-- 1. Vente annulée quand le client renonce après un acompte (l'acompte reste acquis).
-- 2. Justificatif de paiement enregistré en base64 dans la table payment.
-- Idempotent, ne modifie aucune ligne. Inutile si JPA_DDL_AUTO=update : les colonnes sont
-- alors ajoutées au démarrage.
ALTER TABLE sale ADD COLUMN IF NOT EXISTS cancelled_at  TIMESTAMP;
ALTER TABLE sale ADD COLUMN IF NOT EXISTS cancel_reason VARCHAR(255);
ALTER TABLE sale ADD COLUMN IF NOT EXISTS cancelled_by  VARCHAR(50);

ALTER TABLE payment ADD COLUMN IF NOT EXISTS justificatif      TEXT;
ALTER TABLE payment ADD COLUMN IF NOT EXISTS justificatif_type VARCHAR(100);
