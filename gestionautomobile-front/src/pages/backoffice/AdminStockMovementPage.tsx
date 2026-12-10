import { useEffect, useMemo, useState } from "react";
import axios from "axios";
import { Link } from "react-router-dom";
import { getStockMovements } from "../../services/stockMovementService";
import type { StockMovement } from "../../types/StockMovement";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminStockMovementPage.css";

type StockFilter = "TOUS" | "ENTREE" | "SORTIE";

function carName(movement: StockMovement): string {
  return [
    movement.car.brand?.libelle,
    movement.car.nameCar,
    movement.car.model,
  ].filter(Boolean).join(" ") || "Voiture";
}

function formatDate(value: string | null): string {
  if (!value) return "—";
  const date = new Date(`${value}T00:00:00`);
  return Number.isNaN(date.getTime())
    ? "Date indisponible"
    : date.toLocaleDateString("fr-FR");
}

function isSold(movement: StockMovement): boolean {
  const status = movement.car.status;
  return status?.id === "ST003"
    || status?.libelle?.trim().toLocaleLowerCase("fr-FR") === "vendu";
}

function isExit(movement: StockMovement): boolean {
  const type = movement.movementType?.movementType?.trim().toLocaleUpperCase("fr-FR");
  return isSold(movement) || movement.movementType?.id === "MVT002" || type === "SORTIE";
}

export default function AdminStockMovementPage() {
  const [movements, setMovements] = useState<StockMovement[]>([]);
  const [filter, setFilter] = useState<StockFilter>("TOUS");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;

    async function loadMovements() {
      try {
        const data = await getStockMovements();
        if (active) setMovements(data);
      } catch (requestError: unknown) {
        if (active) {
          setError(
            axios.isAxiosError(requestError)
              ? getApiErrorMessage(requestError, "Impossible de charger les mouvements de stock.")
              : "Une erreur inattendue est survenue pendant le chargement.",
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    void loadMovements();
    return () => {
      active = false;
    };
  }, []);

  const filteredMovements = useMemo(() => {
    if (filter === "TOUS") return movements;
    return movements.filter((movement) =>
      filter === "SORTIE" ? isExit(movement) : !isExit(movement),
    );
  }, [filter, movements]);

  return (
    <main className="admin-stock-page">
      <header className="admin-stock-header">
        <div>
          <p className="admin-stock-eyebrow">Administration</p>
          <h1>Mouvements de stock</h1>
          <p>Consultez les entrées et sorties de véhicules.</p>
        </div>
        <Link to="/admin/dashboard">Retour au tableau de bord</Link>
      </header>

      <div className="admin-stock-filters" aria-label="Filtrer les mouvements">
        <button type="button" className={filter === "TOUS" ? "is-active" : ""} onClick={() => setFilter("TOUS")}>
          Tous
        </button>
        <button type="button" className={filter === "ENTREE" ? "is-active" : ""} onClick={() => setFilter("ENTREE")}>
          Entrées
        </button>
        <button type="button" className={filter === "SORTIE" ? "is-active" : ""} onClick={() => setFilter("SORTIE")}>
          Sorties
        </button>
      </div>

      {loading && <p role="status" className="admin-stock-status">Chargement des mouvements…</p>}
      {error && <p role="alert" className="admin-stock-error">{error}</p>}
      {!loading && !error && filteredMovements.length === 0 && (
        <p className="admin-stock-empty">Aucun mouvement ne correspond à ce filtre.</p>
      )}

      {!loading && !error && filteredMovements.length > 0 && (
        <div className="admin-stock-table-wrap">
          <table className="admin-stock-table">
            <thead>
              <tr>
                <th scope="col">Date</th>
                <th scope="col">Voiture</th>
                <th scope="col">Statut</th>
                <th scope="col">Type</th>
                <th scope="col">Quantité</th>
                <th scope="col">Observation</th>
              </tr>
            </thead>
            <tbody>
              {filteredMovements.map((movement) => {
                const exit = isExit(movement);
                return (
                  <tr key={movement.id}>
                    <td>{formatDate(movement.movementDate)}</td>
                    <td>{carName(movement)}</td>
                    <td>{movement.car.status?.libelle ?? "—"}</td>
                    <td>
                      <span className={`admin-stock-type ${exit ? "is-exit" : "is-entry"}`}>
                        {exit ? "Sortie" : "Entrée"}
                      </span>
                    </td>
                    <td>{movement.quantity ?? "—"}</td>
                    <td>{movement.observation ?? "—"}</td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </main>
  );
}
