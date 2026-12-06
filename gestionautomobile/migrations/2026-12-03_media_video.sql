-- Add video metadata to media records. Run once against each existing database.
ALTER TABLE media
    ALTER COLUMN url TYPE VARCHAR(8192);

ALTER TABLE media
    ADD COLUMN IF NOT EXISTS description TEXT;
