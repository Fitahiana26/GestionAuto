CREATE VIEW vue_contrat_vente AS
SELECT
    v.id AS id_vente,
    v.date_vente,
    v.prix_vente,

    p.nom AS nom_client,
    p.prenom AS prenom_client,
    p.adresse AS adresse_client,

    c.marque,
    c.modele,
    c.annee,

    COALESCE(SUM(pay.montant), 0) AS montant_paye,

    v.prix_vente -
    COALESCE(SUM(pay.montant), 0) AS reste_a_payer

FROM sale v
JOIN users p ON p.id = v.id_user
JOIN car c ON c.id = v.id_car
LEFT JOIN payment pay ON pay.id_sale = v.id

GROUP BY
    v.id, p.id, c.id;