import { useEffect, useRef } from "react";
import { Link } from "react-router-dom";
import type { Car } from "../types/Car";
import { carTitle, formatMileage, formatPrice } from "../utils/carDisplay";
import CarPicture from "./CarPicture";

interface Props {
  cars: Car[];
  covers: Record<string, string>;
  onClose: () => void;
}

interface NumberRow {
  label: string;
  best: string;
  lowest: boolean;
  value: (car: Car) => number | null;
  format: (car: Car) => string;
}

const NUMBER_ROWS: NumberRow[] = [
  { label: "Prix", best: "Moins chère", lowest: true, value: (car) => car.price, format: (car) => formatPrice(car.price) },
  { label: "Année", best: "Plus récente", lowest: false, value: (car) => car.years, format: (car) => String(car.years ?? "Non renseigné") },
  { label: "Kilométrage", best: "Moins de km", lowest: true, value: (car) => car.mileage, format: (car) => formatMileage(car.mileage) ?? "Non renseigné" },
];

const TEXT_ROWS: [string, (car: Car) => string | null | undefined][] = [
  ["Carburant", (car) => car.fuelType?.libelle],
  ["Consommation", (car) => car.consumption],
  ["Type", (car) => car.category?.libelle],
  ["Couleur", (car) => car.color],
];

export default function CarCompareDialog({ cars, covers, onClose }: Props) {
  const ref = useRef<HTMLDialogElement>(null);

  useEffect(() => {
    const dialog = ref.current;
    if (dialog && !dialog.open) dialog.showModal();
  }, []);

  return (
    <dialog ref={ref} className="pk-dialog" aria-labelledby="pk-compare-title" onClose={onClose}
      onClick={(event) => { if (event.target === event.currentTarget) event.currentTarget.close(); }}>
      <div className="pk-dialog-body">
        <div className="pk-dialog-head">
          <h2 id="pk-compare-title">Comparaison</h2>
          <button type="button" className="pk-close" aria-label="Fermer" onClick={() => ref.current?.close()}>
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18" /></svg>
          </button>
        </div>
        <div className="pk-table-scroll">
          <table className="pk-table">
            <thead>
              <tr>
                <td />
                {cars.map((car) => (
                  <th key={car.id} scope="col">
                    <div className="pk-mini">
                      <CarPicture car={car} photo={covers[car.id]} />
                    </div>
                    {carTitle(car)}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {NUMBER_ROWS.map((row) => {
                const values = cars.map(row.value);
                const known = values.filter((value): value is number => value != null);
                const best = row.lowest ? Math.min(...known) : Math.max(...known);
                const unique = known.length > 1 && known.filter((value) => value === best).length === 1;
                return (
                  <tr key={row.label}>
                    <th scope="row">{row.label}</th>
                    {cars.map((car, index) => (
                      <td key={car.id}>
                        <strong>{row.format(car)}</strong>
                        {unique && values[index] === best && <span className="pk-best">{row.best}</span>}
                      </td>
                    ))}
                  </tr>
                );
              })}
              {TEXT_ROWS.map(([label, read]) => (
                <tr key={label}>
                  <th scope="row">{label}</th>
                  {cars.map((car) => <td key={car.id}>{read(car) || "Non renseigné"}</td>)}
                </tr>
              ))}
              <tr>
                <td />
                {cars.map((car) => (
                  <td key={car.id}>
                    <Link className="pk-btn pk-btn--line" to={`/voitures/${encodeURIComponent(car.id)}`} aria-label={`Voir la fiche : ${carTitle(car)}`}>Voir la fiche</Link>
                  </td>
                ))}
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </dialog>
  );
}
