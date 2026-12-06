-- Migration sécurité du 2026-12-02 (PostgreSQL)
-- À exécuter une fois sur chaque base existante, dans l'ordre.

-- 1. Repérer les emails en double (même email à la casse près).
--    S'il y a des lignes, fusionner ou supprimer les comptes en trop À LA MAIN
--    avant de passer à l'étape 2, sinon l'index unique ne pourra pas être créé.
SELECT LOWER(TRIM(email)) AS email, COUNT(*) AS nombre
FROM users
GROUP BY LOWER(TRIM(email))
HAVING COUNT(*) > 1;

-- 2. Stocker tous les emails en minuscules (c'est la forme utilisée à la connexion).
UPDATE users
SET email = LOWER(TRIM(email))
WHERE email <> LOWER(TRIM(email));

-- 3. Un email = un seul compte.
CREATE UNIQUE INDEX IF NOT EXISTS ux_users_email ON users (email);

-- 4. Comptes qui ont encore un ancien mot de passe SHA-1 non salé
--    (ils passent en BCrypt à leur prochaine connexion). Ceux qui ne se reconnectent
--    pas gardent un hash faible : leur demander de changer de mot de passe, ou
--    leur en attribuer un nouveau via PUT /api/users/{id}.
SELECT id, email
FROM users
WHERE password ~ '^[0-9a-fA-F]{40}$';
