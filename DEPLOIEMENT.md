# Déploiement

Un merge ou un push sur la branche `deploy` déclenche le déploiement automatique :

| Partie | Hébergeur | Configuration |
|---|---|---|
| Front (Vite/React) | Vercel | [gestionautomobile-front/vercel.json](gestionautomobile-front/vercel.json) |
| Backend (Spring Boot) | Render | [render.yaml](render.yaml) |
| Base de données (Postgres) | Neon | Appliquée à la main (voir ci-dessous) |

Le navigateur ne parle qu'à Vercel : `vercel.json` redirige `/api/*` vers le backend Render. Le cookie HttpOnly et la CSP `connect-src 'self'` fonctionnent donc sans CORS.

## 1. Neon (base de données)

1. Créer un projet sur [neon.tech](https://neon.tech) et récupérer la chaîne de connexion.
2. Appliquer le schéma, puis les migrations dans l'ordre des dates :

   ```bash
   psql "<chaine_neon>" -f gestionautomobile/database-schema.sql
   psql "<chaine_neon>" -f gestionautomobile/migrations/2026-12-02_securite.sql
   # ... puis les autres fichiers de gestionautomobile/migrations/, dans l'ordre
   ```

   Vérifier si `2026-12-04_id_sequences.sql` et `2026-12-06_donnees_reference.sql` sont déjà inclus dans `database-schema.sql` avant de les rejouer.

Le backend tourne avec `JPA_DDL_AUTO=validate` : il ne modifie jamais le schéma. Toute nouvelle migration doit être appliquée à la main sur Neon.

## 2. Render (backend)

1. *New → Blueprint*, choisir le dépôt GitHub. Render lit `render.yaml` et déploie la branche `deploy`.
2. Renseigner les variables demandées :

   | Variable | Valeur |
   |---|---|
   | `DB_URL` | `jdbc:postgresql://<hôte-neon>/<base>?sslmode=require` (préfixe `jdbc:` obligatoire) |
   | `DB_USERNAME` | utilisateur Neon |
   | `DB_PASSWORD` | mot de passe Neon |

3. `JWT_SECRET` est généré par Render. Si le backend refuse de démarrer, c'est que la clé doit être en Base64 d'au moins 32 octets : en générer une avec `openssl rand -base64 32` et la coller à la main.
4. Noter l'URL du service, par exemple `https://gestionauto-backend.onrender.com`.

Limites du plan gratuit :
- Le service s'endort après environ 15 minutes d'inactivité : la première requête prend une trentaine de secondes.
- 512 Mo de RAM seulement : la JVM est limitée à 350 Mo (`JAVA_TOOL_OPTIONS`). En cas de plantage mémoire, passer à un plan payant.

## 3. Vercel (front)

1. Dans `gestionautomobile-front/vercel.json`, remplacer `URL_DU_BACKEND` par l'URL Render (sans `/api` à la fin).
2. Sur Vercel : *Add New → Project*, importer le dépôt GitHub.
3. Régler **Root Directory** sur `gestionautomobile-front`.
4. Dans *Settings → Git*, régler **Production Branch** sur `deploy`.

Les autres branches produisent des déploiements de prévisualisation.

Le dépôt appartient à `Fitahiana26` : cette personne doit autoriser Vercel (et Render) à accéder au dépôt, ou il faut en faire un fork.

## Vérification

- `https://<url-render>/v3/api-docs` répond (backend démarré, base accessible).
- Le site Vercel s'ouvre, la connexion fonctionne et le cookie `access_token` est posé.
