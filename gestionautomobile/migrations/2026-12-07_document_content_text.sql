-- La colonne document.document contient le fichier encodé en Base64 (plusieurs milliers
-- de caractères). Sur les bases créées avant, elle est restée en VARCHAR(150) : la génération
-- des contrats et des factures échouait en erreur 500. Hibernate "update" n'élargit pas
-- une colonne existante. Les valeurs déjà enregistrées sont conservées.
ALTER TABLE document
    ALTER COLUMN document TYPE TEXT;
