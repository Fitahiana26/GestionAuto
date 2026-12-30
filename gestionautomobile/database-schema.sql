-- PostgreSQL schema matching the JPA entities in src/main/java/.../entity.
-- Run against an empty database. Application services generate prefixed IDs where required.

CREATE TABLE role (
    id          VARCHAR(50) PRIMARY KEY,
    libelle     VARCHAR(50)
);

CREATE TABLE brand (
    id          VARCHAR(50) PRIMARY KEY,
    libelle     VARCHAR(50)
);

CREATE TABLE category (
    id          VARCHAR(50) PRIMARY KEY,
    libelle     VARCHAR(50)
);

CREATE TABLE fuel_type (
    id          VARCHAR(50) PRIMARY KEY,
    libelle     VARCHAR(50)
);

CREATE TABLE status (
    id          VARCHAR(50) PRIMARY KEY,
    libelle     VARCHAR(50)
);

CREATE TABLE movement_type (
    id              VARCHAR(50) PRIMARY KEY,
    movement_type   VARCHAR(20)
);

CREATE TABLE mouvement_reservation (
    id_mvt_reservation   VARCHAR(50) PRIMARY KEY,
    type_mvt             VARCHAR(50)
);

CREATE SEQUENCE mouvement_reservation_id_seq START WITH 1;

CREATE TABLE payment_status (
    id          VARCHAR(50) PRIMARY KEY,
    libelle     VARCHAR(50)
);

CREATE TABLE payment_category (
    id                  VARCHAR(50) PRIMARY KEY,
    payment_category    VARCHAR(50)
);

CREATE TABLE expense_category (
    id              VARCHAR(50) PRIMARY KEY,
    name_category   VARCHAR(50),
    noticed         VARCHAR(50)
);

CREATE TABLE faq (
    id_faq      VARCHAR(50) PRIMARY KEY,
    question    TEXT,
    reponse     TEXT,
    statut      VARCHAR(30)
);

CREATE TABLE contact (
    id_contact          VARCHAR(50) PRIMARY KEY,
    nom                 VARCHAR(50),
    telephone           VARCHAR(50),
    telephone_secondaire VARCHAR(50),
    email               VARCHAR(50),
    address             VARCHAR(50),
    whatsapp            VARCHAR(50),
    maps_url            VARCHAR(50)
);

CREATE TABLE media (
    id          VARCHAR(50) PRIMARY KEY,
    url         VARCHAR(8192),
    date        DATE,
    description TEXT
);

CREATE TABLE users (
    id          VARCHAR(50) PRIMARY KEY,
    name        VARCHAR(50),
    first_name  VARCHAR(50),
    email       VARCHAR(50) UNIQUE,  -- toujours en minuscules
    password    VARCHAR(100),
    contact     VARCHAR(50),
    picture     VARCHAR(100),
    cin         VARCHAR(50),
    address     VARCHAR(255),
    actif       BOOLEAN NOT NULL DEFAULT TRUE,
    id_role     VARCHAR(50) NOT NULL REFERENCES role(id)
);

CREATE SEQUENCE user_id_seq START WITH 1;

CREATE TABLE user_permission (
    id_user VARCHAR(50) NOT NULL REFERENCES users(id) ON UPDATE CASCADE ON DELETE CASCADE,
    module  VARCHAR(50) NOT NULL,   -- VEHICULES, VENTES... (AppModule.java)
    action  VARCHAR(20) NOT NULL,   -- CONSULTER, CREER, MODIFIER, SUPPRIMER
    PRIMARY KEY (id_user, module, action)
);

-- Pas de clé étrangère vers users : la trace doit survivre à la suppression du compte.
CREATE TABLE activity_log (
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
CREATE INDEX ix_activity_log_date ON activity_log (date_action DESC);
CREATE INDEX ix_activity_log_user ON activity_log (id_user, date_action DESC);

CREATE TABLE car (
    id                  VARCHAR(50) PRIMARY KEY,
    model               VARCHAR(50),
    description         VARCHAR(50),
    date_added          DATE,
    purchase_price      NUMERIC(15, 2),
    name_car            VARCHAR(50),
    years               INTEGER,
    puissance           VARCHAR(50),
    mileage             NUMERIC(15, 2),
    color               VARCHAR(50),
    chassis_number      VARCHAR(50),
    registration_number VARCHAR(50),
    consumption         VARCHAR(50),
    price               NUMERIC(15, 2),
    id_category         VARCHAR(50) NOT NULL REFERENCES category(id),
    id_fuel_type        VARCHAR(50) NOT NULL REFERENCES fuel_type(id),
    id_brand            VARCHAR(50) NOT NULL REFERENCES brand(id),
    id_status           VARCHAR(50) NOT NULL REFERENCES status(id)
);

CREATE TABLE sale (
    id               VARCHAR(50) PRIMARY KEY,
    due_date         DATE,
    remaining_amount NUMERIC(38, 2),
    selling_price    NUMERIC(15, 2),
    date_of_sale     DATE,
    id_car           VARCHAR(50) NOT NULL REFERENCES car(id),
    id_user          VARCHAR(50) NOT NULL REFERENCES users(id) ON UPDATE CASCADE,
    cancelled_at     TIMESTAMP,      -- le client a renoncé après un acompte
    cancel_reason    VARCHAR(255),
    cancelled_by     VARCHAR(50)
);

CREATE TABLE payment (
    id                  VARCHAR(50) PRIMARY KEY,
    montant             NUMERIC(15, 2),
    date_payement       TIMESTAMP,
    reference_payemnt   VARCHAR(50),
    justificatif_url    VARCHAR(255),
    justificatif        TEXT,           -- fichier en base64
    justificatif_type   VARCHAR(100),
    id_sale             VARCHAR(50) NOT NULL REFERENCES sale(id),
    id_payment_status   VARCHAR(50) NOT NULL REFERENCES payment_status(id),
    id_payment_category VARCHAR(50) NOT NULL REFERENCES payment_category(id)
);

CREATE TABLE reservation (
    id                  VARCHAR(50) PRIMARY KEY,
    reservation_date    DATE,
    expiration_date     DATE,
    id_car              VARCHAR(50) NOT NULL REFERENCES car(id),
    id_status           VARCHAR(50) NOT NULL REFERENCES status(id),
    id_mvt_reservation  VARCHAR(50) NOT NULL REFERENCES mouvement_reservation(id_mvt_reservation) ON UPDATE CASCADE,
    id_user             VARCHAR(50) NOT NULL REFERENCES users(id) ON UPDATE CASCADE
);

CREATE SEQUENCE reservation_id_seq START WITH 1;

CREATE TABLE stock_movement (
    id              VARCHAR(50) PRIMARY KEY,
    quantity        INTEGER,
    movement_date   DATE,
    observation     VARCHAR(100),
    id_car          VARCHAR(50) NOT NULL REFERENCES car(id),
    id_user         VARCHAR(50) NOT NULL REFERENCES users(id) ON UPDATE CASCADE,
    id_movement_type VARCHAR(50) NOT NULL REFERENCES movement_type(id)
);

CREATE TABLE message (
    id       VARCHAR(50) PRIMARY KEY,
    message  TEXT,
    date     TIMESTAMP,
    id_user  VARCHAR(50) NOT NULL REFERENCES users(id) ON UPDATE CASCADE
);

CREATE TABLE noticed (
    id       VARCHAR(50) PRIMARY KEY,
    libelle  VARCHAR(150),
    id_car   VARCHAR(50) NOT NULL REFERENCES car(id)
);

CREATE TABLE expence (
    id                  VARCHAR(50) PRIMARY KEY,
    amount              NUMERIC(15, 2),
    expence_date        DATE,
    description         VARCHAR(100),
    noticed             VARCHAR(50),
    image_base64        TEXT,
    image_type          VARCHAR(50),
    id_car              VARCHAR(50) REFERENCES car(id),
    id_expense_category VARCHAR(50) NOT NULL REFERENCES expense_category(id)
);

CREATE TABLE car_media (
    id       VARCHAR(50) PRIMARY KEY,
    url      VARCHAR(100),
    id_car   VARCHAR(50) NOT NULL REFERENCES car(id)
);

CREATE TABLE document (
    id          VARCHAR(50) PRIMARY KEY,
    document    TEXT,
    file_name   VARCHAR(255),
    content_type VARCHAR(100),
    date_doc    DATE,
    id_sale     VARCHAR(50) NOT NULL REFERENCES sale(id),
    id_user     VARCHAR(50) REFERENCES users(id)
);

CREATE TABLE entreprise (
    id      VARCHAR(50) PRIMARY KEY,
    name    VARCHAR(150) NOT NULL,
    nif     VARCHAR(50),
    stat    VARCHAR(50),
    logo    TEXT,
    address VARCHAR(255)
);

-- Carrousel de la page d'accueil
CREATE TABLE hero_slide (
    position  INTEGER PRIMARY KEY CHECK (position BETWEEN 1 AND 5),
    image_url VARCHAR(100) NOT NULL,
    label     VARCHAR(40),
    title     VARCHAR(120),
    subtitle  VARCHAR(160),
    id_car    VARCHAR(50)
);


INSERT INTO media (id, url, "date")
VALUES (
    'media-facebook-003',
    replace(
        encode(
            convert_to('https://www.facebook.com/reel/1510486221134234', 'UTF8'),
            'base64'
        ),
        E'\n',
        ''
    ),
    CURRENT_DATE
);