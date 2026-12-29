-- Rôles, permissions individuelles, statut des comptes et journal d'activité.
-- Idempotent : peut être exécuté plusieurs fois, ne renomme et ne supprime rien.
-- Au premier démarrage qui suit, l'application crée le compte SUPER_ADMIN et donne
-- toutes les permissions aux comptes ADMIN déjà existants (SuperAdminInitializer).

ALTER TABLE users ADD COLUMN IF NOT EXISTS actif BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE IF NOT EXISTS user_permission (
    id_user VARCHAR(50) NOT NULL REFERENCES users(id) ON UPDATE CASCADE ON DELETE CASCADE,
    module  VARCHAR(50) NOT NULL,   -- VEHICULES, VENTES... (AppModule.java)
    action  VARCHAR(20) NOT NULL,   -- CONSULTER, CREER, MODIFIER, SUPPRIMER
    PRIMARY KEY (id_user, module, action)
);

-- Pas de clé étrangère vers users : la trace doit survivre à la suppression du compte.
CREATE TABLE IF NOT EXISTS activity_log (
    id          VARCHAR(50) PRIMARY KEY,
    date_action TIMESTAMP NOT NULL,
    id_user     VARCHAR(50),
    user_email  VARCHAR(50),
    user_role   VARCHAR(50),
    module      VARCHAR(50),
    action      VARCHAR(20),
    detail      VARCHAR(255),
    statut      INTEGER
);
CREATE INDEX IF NOT EXISTS ix_activity_log_date ON activity_log (date_action DESC);
CREATE INDEX IF NOT EXISTS ix_activity_log_user ON activity_log (id_user, date_action DESC);

INSERT INTO role (id, libelle)
SELECT v.id, v.libelle FROM (VALUES
    ('ROLE_SUPER_ADMIN', 'SUPER_ADMIN'),
    ('ROLE_ADMIN', 'ADMIN'),
    ('ROLE_COMMERCIAL', 'COMMERCIAL'),
    ('ROLE_COMPTABLE', 'COMPTABLE'),
    ('ROLE_CLIENT', 'CLIENT')
) AS v(id, libelle)
WHERE NOT EXISTS (SELECT 1 FROM role r WHERE UPPER(r.libelle) = v.libelle)
ON CONFLICT (id) DO NOTHING;

-- Colonnes déjà utilisées par l'application mais absentes des scripts SQL :
-- sans elles, une base neuve est refusée au démarrage (JPA_DDL_AUTO=validate).
ALTER TABLE payment ADD COLUMN IF NOT EXISTS justificatif_url VARCHAR(255);
ALTER TABLE expence ADD COLUMN IF NOT EXISTS image_base64 TEXT;
ALTER TABLE expence ADD COLUMN IF NOT EXISTS image_type VARCHAR(50);
