import { useLayoutEffect, useMemo, useRef, useState } from "react";
import { getBestSellingCarIds } from "../services/carService";
import type { Car, CarReference } from "../types/Car";
import { carColor, carTitle } from "../utils/carDisplay";
import { getApiErrorMessage } from "../utils/errors";
import CarCompareDialog from "./CarCompareDialog";
import VoitureCard from "./VoitureCard";
import "./CarCatalogue.css";

type Sort = "recent" | "bestselling" | "pa" | "pd" | "lowmileage";
type FilterKey = "q" | "category" | "budget" | "fuel" | "year" | "favorites";

const MILLION = 1_000_000;
const BUDGET_STEP = 5 * MILLION;
const BINS = 12;
const YEARS = [2018, 2020, 2022];
const MAX_COMPARED = 3;
const FAVORITES_KEY = "rk-favoris";
const NO_FILTER = { q: "", category: "", fuel: "", year: 0, favorites: false, budget: null as [number, number] | null };

function readFavorites(): string[] {
  try {
    const value: unknown = JSON.parse(localStorage.getItem(FAVORITES_KEY) ?? "[]");
    return Array.isArray(value) ? value.filter((id): id is string => typeof id === "string") : [];
  } catch {
    return [];
  }
}

function saveFavorites(ids: string[]) {
  try {
    localStorage.setItem(FAVORITES_KEY, JSON.stringify(ids));
  } catch {
    // Stockage indisponible (navigation privée) : les favoris durent le temps de la page.
  }
}

function uniqueReferences(items: (CarReference | null)[]): CarReference[] {
  const found = new Map<string, CarReference>();
  items.forEach((item) => { if (item?.libelle && !found.has(item.id)) found.set(item.id, item); });
  return [...found.values()];
}

const last = (value: number | null) => value ?? Number.MAX_SAFE_INTEGER;
const millions = (value: number) => `${Math.round(value / MILLION).toLocaleString("fr-FR")} M`;

function CrossIcon() {
  return <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18" /></svg>;
}

interface Props {
  voitures: Car[];
  covers: Record<string, string>;
}

/** Catalogue filtrable : recherche, tri, budget, favoris et comparaison. */
export default function CarCatalogue({ voitures, covers }: Props) {
  const [filters, setFilters] = useState(NO_FILTER);
  const [sort, setSort] = useState<Sort>("recent");
  const [bestSelling, setBestSelling] = useState<string[] | null>(null);
  const [sortError, setSortError] = useState("");
  const [moreOpen, setMoreOpen] = useState(false);
  const [favorites, setFavorites] = useState(readFavorites);
  const [compared, setCompared] = useState<string[]>([]);
  const [compareOpen, setCompareOpen] = useState(false);
  const lot = useRef<HTMLDivElement>(null);
  const positions = useRef(new Map<string, { x: number; y: number }>());

  const categories = useMemo(() => uniqueReferences(voitures.map((car) => car.category)), [voitures]);
  const fuels = useMemo(() => uniqueReferences(voitures.map((car) => car.fuelType)), [voitures]);
  const [floor, ceiling] = useMemo(() => {
    const prices = voitures.flatMap((car) => (car.price == null ? [] : [car.price]));
    if (prices.length === 0) return [0, BUDGET_STEP];
    const low = Math.floor(Math.min(...prices) / BUDGET_STEP) * BUDGET_STEP;
    return [low, Math.max(low + BUDGET_STEP, Math.ceil(Math.max(...prices) / BUDGET_STEP) * BUDGET_STEP)];
  }, [voitures]);
  const [low, high] = filters.budget ?? [floor, ceiling];

  /** `except` ignore un filtre, pour compter ce que chacun de ses choix donnerait. */
  function matches(car: Car, except?: FilterKey): boolean {
    const query = filters.q.trim().toLowerCase();
    if (except !== "q" && query && !`${carTitle(car)} ${car.nameCar ?? ""}`.toLowerCase().includes(query)) return false;
    if (except !== "category" && filters.category && car.category?.id !== filters.category) return false;
    if (except !== "budget" && filters.budget && (car.price == null || car.price < low || car.price > high)) return false;
    if (except !== "fuel" && filters.fuel && car.fuelType?.id !== filters.fuel) return false;
    if (except !== "year" && filters.year && (car.years ?? 0) < filters.year) return false;
    if (except !== "favorites" && filters.favorites && !favorites.includes(car.id)) return false;
    return true;
  }

  const byRecent = (a: Car, b: Car) =>
    (b.dateAdded ?? "").localeCompare(a.dateAdded ?? "") || (b.years ?? 0) - (a.years ?? 0);
  const rank = new Map(bestSelling?.map((id, index) => [id, index]));
  const sorters: Record<Sort, (a: Car, b: Car) => number> = {
    recent: byRecent,
    bestselling: (a, b) => last(rank.get(a.id) ?? null) - last(rank.get(b.id) ?? null) || byRecent(a, b),
    pa: (a, b) => last(a.price) - last(b.price),
    pd: (a, b) => (b.price ?? -1) - (a.price ?? -1),
    lowmileage: (a, b) => last(a.mileage) - last(b.mileage),
  };
  const shown = voitures.filter((car) => matches(car)).sort(sorters[sort]);
  const order = shown.map((car) => car.id).join("|");

  // Les voitures glissent vers leur nouvelle place quand la liste change.
  useLayoutEffect(() => {
    const animate = positions.current.size > 0 && !window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const next = new Map<string, { x: number; y: number }>();
    lot.current?.querySelectorAll<HTMLElement>("[data-id]").forEach((bay) => {
      const id = bay.dataset.id ?? "";
      const place = { x: bay.offsetLeft, y: bay.offsetTop };
      const before = positions.current.get(id);
      next.set(id, place);
      if (!animate) return;
      if (!before) {
        bay.animate([{ opacity: 0, transform: "translateY(18px)" }, { opacity: 1, transform: "none" }], { duration: 450, easing: "ease-out" });
      } else if (before.x !== place.x || before.y !== place.y) {
        bay.animate([{ transform: `translate(${before.x - place.x}px, ${before.y - place.y}px)` }, { transform: "none" }],
          { duration: 600, easing: "cubic-bezier(.2,.8,.2,1)" });
      }
    });
    positions.current = next;
  }, [order]);

  async function changeSort(value: Sort) {
    setSort(value);
    setSortError("");
    if (value !== "bestselling" || bestSelling) return;
    try {
      setBestSelling(await getBestSellingCarIds());
    } catch (error: unknown) {
      setSortError(getApiErrorMessage(error, "Le tri par ventes est indisponible pour le moment."));
    }
  }

  function changeBudget(edge: "low" | "high", value: number) {
    const next: [number, number] = edge === "low"
      ? [Math.max(floor, Math.min(value, high - BUDGET_STEP)), high]
      : [low, Math.min(ceiling, Math.max(value, low + BUDGET_STEP))];
    setFilters({ ...filters, budget: next[0] <= floor && next[1] >= ceiling ? null : next });
  }

  function toggleFavorite(id: string) {
    const next = favorites.includes(id) ? favorites.filter((item) => item !== id) : [...favorites, id];
    setFavorites(next);
    saveFavorites(next);
  }

  function toggleCompared(id: string) {
    setCompared((ids) => ids.includes(id) ? ids.filter((item) => item !== id) : [...ids, id].slice(0, MAX_COMPARED));
  }

  const span = ceiling - floor;
  const fromLeft = (low - floor) / span;
  const fromRight = (ceiling - high) / span;
  const counts = new Array<number>(BINS).fill(0);
  voitures.forEach((car) => {
    if (car.price != null && matches(car, "budget")) {
      counts[Math.min(BINS - 1, Math.floor(((car.price - floor) / span) * BINS))] += 1;
    }
  });
  const tallest = Math.max(1, ...counts);

  const pills: [FilterKey, string][] = [];
  if (filters.q.trim()) pills.push(["q", `« ${filters.q.trim()} »`]);
  if (filters.category) pills.push(["category", categories.find((item) => item.id === filters.category)?.libelle ?? ""]);
  if (filters.budget) pills.push(["budget", `${millions(low)} – ${millions(high)} Ar`]);
  if (filters.fuel) pills.push(["fuel", fuels.find((item) => item.id === filters.fuel)?.libelle ?? ""]);
  if (filters.year) pills.push(["year", `${filters.year} et plus`]);
  if (filters.favorites) pills.push(["favorites", "Mes favoris"]);

  const inCategory = voitures.filter((car) => matches(car, "category"));
  const inFuel = voitures.filter((car) => matches(car, "fuel"));
  const inYear = voitures.filter((car) => matches(car, "year"));
  const comparedCars = compared.flatMap((id) => voitures.find((car) => car.id === id) ?? []);
  const favoriteCount = voitures.filter((car) => favorites.includes(car.id)).length;

  return (
    <>
      <div className="pk-controls">
        <div className="pk-row">
          <label className="pk-search">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" aria-hidden="true"><circle cx="11" cy="11" r="7" /><path d="M20 20l-3.5-3.5" /></svg>
            <input type="search" value={filters.q} autoComplete="off" aria-label="Rechercher une marque ou un modèle"
              placeholder="Marque ou modèle" onChange={(event) => setFilters({ ...filters, q: event.target.value })} />
          </label>
          <label className="pk-select">
            Trier par
            <select value={sort} onChange={(event) => void changeSort(event.target.value as Sort)}>
              <option value="recent">Les plus récentes</option>
              <option value="bestselling">Les plus vendues</option>
              <option value="pa">Prix croissant</option>
              <option value="pd">Prix décroissant</option>
              <option value="lowmileage">Moins de kilomètres</option>
            </select>
          </label>
          <button type="button" className="pk-fav-toggle" aria-pressed={filters.favorites}
            onClick={() => setFilters({ ...filters, favorites: !filters.favorites })}>
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z" /></svg>
            Mes favoris <span className="pk-n">{favoriteCount}</span>
          </button>
        </div>

        <div className="pk-seg" role="group" aria-label="Type de voiture">
          {[{ id: "", libelle: "Tout" }, ...categories].map((item) => {
            const count = item.id ? inCategory.filter((car) => car.category?.id === item.id).length : inCategory.length;
            const active = filters.category === item.id;
            return (
              <button key={item.id} type="button" aria-pressed={active} disabled={count === 0 && !active}
                onClick={() => setFilters({ ...filters, category: item.id })}>
                {item.libelle} <span className="pk-n">{count}</span>
              </button>
            );
          })}
        </div>

        <div className="pk-row pk-row--end">
          <div className="pk-budget">
            <div className="pk-budget-top">
              <span>Budget</span>
              <span className="pk-budget-value">{millions(low)} – {millions(high)} Ar</span>
            </div>
            <div className="pk-hist" aria-hidden="true">
              {counts.map((count, index) => {
                const start = floor + (index * span) / BINS;
                return <i key={index} className={start + span / BINS > low && start < high ? "in" : ""} style={{ height: 4 + (36 * count) / tallest }} />;
              })}
            </div>
            <div className="pk-range">
              <span className="pk-track" />
              <span className="pk-fill" style={{ left: `calc(12px + (100% - 24px) * ${fromLeft})`, right: `calc(12px + (100% - 24px) * ${fromRight})` }} />
              <input type="range" min={floor} max={ceiling} step={MILLION} value={low} aria-label="Budget minimum"
                aria-valuetext={`${millions(low)} Ar`} style={{ zIndex: fromLeft > 0.5 ? 3 : 1 }}
                onChange={(event) => changeBudget("low", Number(event.target.value))} />
              <input type="range" min={floor} max={ceiling} step={MILLION} value={high} aria-label="Budget maximum"
                aria-valuetext={`${millions(high)} Ar`} style={{ zIndex: 2 }}
                onChange={(event) => changeBudget("high", Number(event.target.value))} />
            </div>
          </div>
          <button type="button" className="pk-btn pk-btn--line" aria-expanded={moreOpen} aria-controls="pk-more"
            onClick={() => setMoreOpen(!moreOpen)}>
            {moreOpen ? "Moins de filtres" : "Plus de filtres"}
          </button>
        </div>

        <div className="pk-more" id="pk-more" hidden={!moreOpen}>
          <div role="group" aria-labelledby="pk-fuel">
            <h3 id="pk-fuel">Carburant</h3>
            <div className="pk-chips">
              {fuels.map((item) => {
                const count = inFuel.filter((car) => car.fuelType?.id === item.id).length;
                const active = filters.fuel === item.id;
                return (
                  <button key={item.id} type="button" aria-pressed={active} disabled={count === 0 && !active}
                    onClick={() => setFilters({ ...filters, fuel: active ? "" : item.id })}>
                    {item.libelle} <span className="pk-n">{count}</span>
                  </button>
                );
              })}
            </div>
          </div>
          <div role="group" aria-labelledby="pk-year">
            <h3 id="pk-year">Année</h3>
            <div className="pk-chips">
              {YEARS.map((year) => {
                const count = inYear.filter((car) => (car.years ?? 0) >= year).length;
                const active = filters.year === year;
                return (
                  <button key={year} type="button" aria-pressed={active} disabled={count === 0 && !active}
                    onClick={() => setFilters({ ...filters, year: active ? 0 : year })}>
                    {year} et plus <span className="pk-n">{count}</span>
                  </button>
                );
              })}
            </div>
          </div>
        </div>
      </div>

      {sortError && <p role="alert" className="fo-error pk-gap">{sortError}</p>}
      <div className="pk-aisle" aria-hidden="true" />

      <div className="pk-results">
        <p className="pk-count" aria-live="polite">
          {shown.length > 0 && <strong>{shown.length}</strong>}
          {shown.length === 0 ? "Aucune voiture ne correspond" : shown.length === 1 ? "voiture correspond" : "voitures correspondent"}
        </p>
        {pills.length > 0 && (
          <div className="pk-pills">
            {pills.map(([key, label]) => (
              <button key={key} type="button" className="pk-pill" aria-label={`Retirer le filtre ${label}`}
                onClick={() => setFilters({ ...filters, [key]: NO_FILTER[key] })}>
                {label}<CrossIcon />
              </button>
            ))}
            {pills.length > 1 && <button type="button" className="pk-clear" onClick={() => setFilters(NO_FILTER)}>Tout effacer</button>}
          </div>
        )}
      </div>

      {shown.length === 0 && (
        <div className="pk-empty">
          <strong>{filters.favorites && favoriteCount === 0 ? "Vous n’avez pas encore de favori." : "Aucune voiture ne correspond à ces filtres."}</strong>
          <p>{filters.favorites && favoriteCount === 0
            ? "Touchez le cœur d’une voiture pour la retrouver ici."
            : "Élargissez votre budget ou enlevez un filtre pour en voir plus."}</p>
          <button type="button" className="pk-btn" onClick={() => setFilters(NO_FILTER)}>Tout effacer</button>
        </div>
      )}

      <div className="pk-lot" ref={lot}>
        {shown.map((voiture) => (
          <VoitureCard key={voiture.id} voiture={voiture} photo={covers[voiture.id]}
            favorite={favorites.includes(voiture.id)} onFavorite={() => toggleFavorite(voiture.id)}
            compared={compared.includes(voiture.id)}
            compareDisabled={compared.length >= MAX_COMPARED && !compared.includes(voiture.id)}
            onCompare={() => toggleCompared(voiture.id)} />
        ))}
      </div>

      {comparedCars.length > 0 && (
        <div className="pk-tray">
          <span className="pk-dots" aria-hidden="true">
            {comparedCars.map((car) => <i key={car.id} style={{ background: carColor(car) }} />)}
          </span>
          <span className="pk-tray-text" role="status">
            {comparedCars.length === 1
              ? "1 voiture choisie, ajoutez-en une autre"
              : `${comparedCars.length} voitures à comparer${comparedCars.length === MAX_COMPARED ? " (maximum)" : ""}`}
          </span>
          <button type="button" className="pk-btn pk-btn--gold" disabled={comparedCars.length < 2} onClick={() => setCompareOpen(true)}>Comparer</button>
          <button type="button" className="pk-tray-clear" aria-label="Vider la comparaison" onClick={() => setCompared([])}><CrossIcon /></button>
        </div>
      )}
      {compareOpen && <CarCompareDialog cars={comparedCars} covers={covers} onClose={() => setCompareOpen(false)} />}
    </>
  );
}
