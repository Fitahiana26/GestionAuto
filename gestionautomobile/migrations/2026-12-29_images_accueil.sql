-- Carrousel de la page d'accueil : 5 images modifiables dans Paramètres.
-- Idempotent. Inutile si JPA_DDL_AUTO=update : la table est alors créée au démarrage.
CREATE TABLE IF NOT EXISTS hero_slide (
    position  INTEGER PRIMARY KEY CHECK (position BETWEEN 1 AND 5),
    image_url VARCHAR(100) NOT NULL,
    label     VARCHAR(40),
    title     VARCHAR(120),
    subtitle  VARCHAR(160),
    id_car    VARCHAR(50)
);
