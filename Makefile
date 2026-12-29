COMPOSE := docker compose
ADMIN_EMAIL ?= admin@gestionauto.local
ADMIN_PASSWORD ?= Admin12345!
DB_USER := $(shell grep -s '^DB_USERNAME=' .env | cut -d= -f2)
DB_NAME := $(shell grep -s '^DB_NAME=' .env | cut -d= -f2)
FRONT_PORT := $(shell grep -s '^FRONT_PORT=' .env | cut -d= -f2)
BACKEND_PORT := $(shell grep -s '^BACKEND_PORT=' .env | cut -d= -f2)
PSQL := $(COMPOSE) exec -T db psql -v ON_ERROR_STOP=1 -U $(or $(DB_USER),postgres) -d $(or $(DB_NAME),gestion_automobile)

.DEFAULT_GOAL := help
.PHONY: help env start db migrate build stop restart logs status psql reset clean admin

help: ## Affiche les commandes
	@grep -E '^[a-z]+:.*##' $(MAKEFILE_LIST) | awk -F':.*## ' '{printf "  make %-9s %s\n", $$1, $$2}'

env: ## Crée .env (avec un JWT_SECRET généré) s'il n'existe pas
	@if [ ! -f .env ]; then \
		secret=$$(openssl rand -base64 32); \
		awk -v s="$$secret" '/^JWT_SECRET=/{print "JWT_SECRET=" s; next} {print}' .env.example > .env; \
		echo ".env créé."; \
	fi

db: env ## Démarre uniquement PostgreSQL et applique les migrations
	$(COMPOSE) up -d --wait db
	@$(MAKE) --no-print-directory migrate

migrate: ## Applique gestionautomobile/migrations/*.sql (idempotentes)
	@for f in gestionautomobile/migrations/*.sql; do \
		echo "-> $$f"; $(PSQL) -q < "$$f" >/dev/null || exit 1; \
	done

start: db ## Construit et démarre tout (db + backend + frontend)
	$(COMPOSE) up -d --build
	@echo ""
	@echo "Site : http://localhost:$(or $(FRONT_PORT),3000)"
	@echo "API  : http://localhost:$(or $(BACKEND_PORT),8080)"

build: env ## Reconstruit les images
	$(COMPOSE) build

stop: ## Arrête les conteneurs (données conservées)
	$(COMPOSE) down

restart: stop start ## Redémarre tout

logs: ## Suit les logs (make logs s=backend pour un seul service)
	$(COMPOSE) logs -f $(s)

status: ## État des conteneurs
	$(COMPOSE) ps

psql: ## Ouvre une console PostgreSQL
	$(COMPOSE) exec db psql -U $(or $(DB_USER),postgres) -d $(or $(DB_NAME),gestion_automobile)

reset: ## Supprime la base (volume) et repart de zéro
	$(COMPOSE) down -v
	@$(MAKE) --no-print-directory start

clean: ## Arrête tout et supprime conteneurs, volumes et images du projet
	$(COMPOSE) down -v --rmi local

admin: ## Crée un compte ADMIN avec toutes les permissions (ADMIN_EMAIL=... ADMIN_PASSWORD=... pour personnaliser)
	@curl -s -o /dev/null -w "inscription : HTTP %{http_code}\n" -X POST http://localhost:$(or $(BACKEND_PORT),8080)/api/auth/register \
		-H 'Content-Type: application/json' -H 'X-Requested-With: XMLHttpRequest' \
		-d '{"name":"Admin","email":"$(ADMIN_EMAIL)","password":"$(ADMIN_PASSWORD)"}'
	@$(PSQL) -q -c "INSERT INTO role (id, libelle) SELECT gen_random_uuid()::text, 'ADMIN' WHERE NOT EXISTS (SELECT 1 FROM role WHERE UPPER(libelle)='ADMIN'); UPDATE users SET id_role=(SELECT id FROM role WHERE UPPER(libelle)='ADMIN' LIMIT 1) WHERE email=LOWER('$(ADMIN_EMAIL)');"
	@$(PSQL) -q -c "INSERT INTO user_permission (id_user, module, action) SELECT u.id, m, a FROM users u, unnest(ARRAY['TABLEAU_DE_BORD','STATISTIQUES','VEHICULES','RESERVATIONS','VENTES','PAIEMENTS','DEPENSES','UTILISATEURS','MESSAGES','DOCUMENTS','CONTENU_SITE','PARAMETRES']) m, unnest(ARRAY['CONSULTER','CREER','MODIFIER','SUPPRIMER']) a WHERE u.email=LOWER('$(ADMIN_EMAIL)') ON CONFLICT DO NOTHING;"
	@$(PSQL) -t -c "SELECT u.email, r.libelle FROM users u JOIN role r ON r.id=u.id_role WHERE u.email=LOWER('$(ADMIN_EMAIL)');"
