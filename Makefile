COMPOSE := docker compose
DB_USER := $(shell grep -s '^DB_USERNAME=' .env | cut -d= -f2)
DB_NAME := $(shell grep -s '^DB_NAME=' .env | cut -d= -f2)
FRONT_PORT := $(shell grep -s '^FRONT_PORT=' .env | cut -d= -f2)
BACKEND_PORT := $(shell grep -s '^BACKEND_PORT=' .env | cut -d= -f2)
PSQL := $(COMPOSE) exec -T db psql -v ON_ERROR_STOP=1 -U $(or $(DB_USER),postgres) -d $(or $(DB_NAME),gestion_automobile)

.DEFAULT_GOAL := help
.PHONY: help env start db migrate build stop restart logs status psql reset clean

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
