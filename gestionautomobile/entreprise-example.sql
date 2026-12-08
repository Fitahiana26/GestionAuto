-- Exemple de donnees de demonstration. Remplacez-les par les informations reelles.
-- Pour le logo, envoyez une data URI image, par exemple data:image/png;base64,<contenu-base64>.
INSERT INTO entreprise (id, name, nif, stat, logo, address)
VALUES (
    'ENT001',
    'Auto Mada Demo',
    '1000000000',
    '12345 11 2026 0 00001',
    NULL,
    'Antananarivo, Madagascar'
)
ON CONFLICT (id) DO NOTHING;
