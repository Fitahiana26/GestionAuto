-- Chaque document est lié au client de sa vente.
ALTER TABLE document
    ADD COLUMN IF NOT EXISTS id_user VARCHAR(50) REFERENCES users(id);

-- Reprend le client pour les documents déjà enregistrés.
UPDATE document d
SET id_user = s.id_user
FROM sale s
WHERE s.id = d.id_sale
  AND d.id_user IS NULL;
