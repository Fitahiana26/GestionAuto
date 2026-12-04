ALTER TABLE car
    ADD COLUMN IF NOT EXISTS puissance VARCHAR(50);

DO $migration$
BEGIN
    IF to_regclass('public.seller_profile') IS NOT NULL
            AND to_regclass('public.entreprise') IS NULL THEN
        EXECUTE 'ALTER TABLE seller_profile RENAME TO entreprise';
        EXECUTE 'ALTER TABLE entreprise RENAME COLUMN company_name TO name';
        EXECUTE 'ALTER TABLE entreprise DROP CONSTRAINT IF EXISTS seller_profile_id_check';
        EXECUTE 'ALTER TABLE entreprise ALTER COLUMN id TYPE VARCHAR(50) USING id::text';
        EXECUTE 'UPDATE entreprise SET id = ''ENT001'' WHERE id = ''1''';
        EXECUTE 'ALTER TABLE entreprise ADD COLUMN IF NOT EXISTS logo TEXT';
    END IF;
END
$migration$;

CREATE TABLE IF NOT EXISTS entreprise (
    id      VARCHAR(50) PRIMARY KEY,
    name    VARCHAR(150) NOT NULL,
    nif     VARCHAR(50),
    stat    VARCHAR(50),
    logo    TEXT,
    address VARCHAR(255)
);

ALTER TABLE entreprise
    ADD COLUMN IF NOT EXISTS logo TEXT;
