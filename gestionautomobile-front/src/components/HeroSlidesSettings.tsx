import { useEffect, useState, type ChangeEvent, type FormEvent } from "react";
import { useAuth } from "../hooks/useAuth";
import { getVoitures } from "../services/carService";
import { deleteHeroSlide, getHeroSlides, saveHeroSlide } from "../services/heroSlideService";
import type { Car } from "../types/Car";
import type { HeroSlide, HeroSlideForm } from "../types/HeroSlide";
import { carTitle } from "../utils/carDisplay";
import { getApiErrorMessage } from "../utils/errors";
import { DEFAULT_HERO_TEXT, DEFAULT_HERO_TITLE } from "../utils/heroText";
import { prepareHeroImage, type PreparedImage } from "../utils/heroImage";
import "./HeroSlidesSettings.css";

const POSITIONS = [1, 2, 3, 4, 5];

interface CardProps {
  position: number;
  slide?: HeroSlide;
  cars: Car[];
  onChange: (position: number, slide: HeroSlide | null) => void;
}

function HeroSlideCard({ position, slide, cars, onChange }: CardProps) {
  const { can } = useAuth();
  const canEdit = can("PARAMETRES_MODIFIER");
  const [form, setForm] = useState<HeroSlideForm>({
    label: slide?.label ?? "", title: slide?.title ?? "", subtitle: slide?.subtitle ?? "", carId: slide?.carId ?? "",
  });
  const [image, setImage] = useState<PreparedImage | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const id = `hero-${position}`;
  const preview = image?.preview ?? slide?.imageUrl;

  function change(name: keyof HeroSlideForm, value: string) {
    setForm({ ...form, [name]: value });
    setSuccess("");
  }

  async function chooseImage(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    event.target.value = "";
    if (!file) return;
    setError("");
    setSuccess("");
    setBusy(true);
    try {
      setImage(await prepareHeroImage(file));
    } catch {
      setError("Ce fichier n'est pas une image lisible. Utilisez JPG, PNG ou WebP.");
    } finally {
      setBusy(false);
    }
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (!preview) {
      setError("Choisissez d'abord une image.");
      return;
    }
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      onChange(position, await saveHeroSlide(position, form, image?.file ?? null));
      setImage(null);
      setSuccess("Enregistré. L'image est visible sur l'accueil.");
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError, "Impossible d'enregistrer cette image."));
    } finally {
      setBusy(false);
    }
  }

  async function remove() {
    if (!window.confirm(`Supprimer l'image ${position} de l'accueil ?`)) return;
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      await deleteHeroSlide(position);
      setImage(null);
      setForm({ label: "", title: "", subtitle: "", carId: "" });
      onChange(position, null);
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError, "Impossible de supprimer cette image."));
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="settings-form-card hero-card" onSubmit={(event) => void submit(event)} aria-label={`Image ${position}`}>
      <div className="hero-card-media">
        <div className="hero-preview">
          {preview ? <img src={preview} alt={`Aperçu de l'image ${position}`} /> : <span>Aucune image</span>}
          <b>{position}</b>
        </div>
        {canEdit && (
          <label className="hero-file">
            {preview ? "Remplacer l'image" : "Choisir une image"}
            <input type="file" accept="image/jpeg,image/png,image/webp" disabled={busy} onChange={(event) => void chooseImage(event)} />
          </label>
        )}
        {image && (
          <p className="hero-info">
            {image.width} × {image.height} px, {Math.max(1, Math.round(image.file.size / 1024)).toLocaleString("fr-FR")} Ko à envoyer. Cliquez sur « Enregistrer ».
          </p>
        )}
        {image?.warning && <p className="hero-warning" role="status">{image.warning}</p>}
      </div>

      <fieldset className="hero-fields" disabled={!canEdit || busy}>
        <div className="settings-field">
          <label htmlFor={`${id}-title`}>Grand titre</label>
          <input id={`${id}-title`} maxLength={120} value={form.title} placeholder={DEFAULT_HERO_TITLE} onChange={(event) => change("title", event.target.value)} />
        </div>
        <div className="settings-field">
          <label htmlFor={`${id}-subtitle`}>Petit titre (explication)</label>
          <input id={`${id}-subtitle`} maxLength={160} value={form.subtitle} placeholder={DEFAULT_HERO_TEXT} onChange={(event) => change("subtitle", event.target.value)} />
        </div>
        <div className="settings-field">
          <label htmlFor={`${id}-label`}>Nom de l’onglet</label>
          <input id={`${id}-label`} maxLength={40} value={form.label} placeholder="Ex : Recharge" onChange={(event) => change("label", event.target.value)} />
        </div>
        <div className="settings-field">
          <label htmlFor={`${id}-car`}>Voiture ouverte par les boutons</label>
          <select id={`${id}-car`} value={form.carId} onChange={(event) => change("carId", event.target.value)}>
            <option value="">Aucune : ouvrir tout le catalogue</option>
            {form.carId && !cars.some((car) => car.id === form.carId) && <option value={form.carId}>Voiture absente du catalogue</option>}
            {cars.map((car) => <option key={car.id} value={car.id}>{[carTitle(car), car.years, car.color].filter(Boolean).join(", ")}</option>)}
          </select>
        </div>
      </fieldset>

      <div className="hero-card-footer">
        {error && <div role="alert" className="settings-alert settings-alert--error">{error}</div>}
        {success && <div role="status" className="settings-alert settings-alert--success">{success}</div>}
        <div className="settings-form-actions">
          {canEdit && <button type="submit" disabled={busy}>{busy ? "Patientez…" : "Enregistrer"}</button>}
          {image && <button type="button" className="settings-cancel-btn" disabled={busy} onClick={() => setImage(null)}>Annuler l’image choisie</button>}
          {slide && can("PARAMETRES_SUPPRIMER") && <button type="button" className="hero-delete" disabled={busy} onClick={() => void remove()}>Supprimer</button>}
        </div>
      </div>
    </form>
  );
}

/** Paramètres → Images d'accueil : les 5 places du carrousel. */
export default function HeroSlidesSettings() {
  const [slides, setSlides] = useState<HeroSlide[] | null>(null);
  const [cars, setCars] = useState<Car[]>([]);
  const [error, setError] = useState("");

  useEffect(() => {
    let alive = true;
    getHeroSlides()
      .then((data) => { if (alive) setSlides(data); })
      .catch((requestError: unknown) => {
        if (alive) setError(getApiErrorMessage(requestError, "Impossible de charger les images d'accueil."));
      });
    // Sans la liste des voitures, les images restent modifiables.
    getVoitures().then((data) => { if (alive) setCars(data); }).catch(() => undefined);
    return () => { alive = false; };
  }, []);

  if (error) return <div role="alert" className="settings-alert settings-alert--error">{error}</div>;
  if (!slides) return <div className="settings-empty">Chargement des images…</div>;

  return (
    <div className="hero-settings">
      <div className="settings-form-card hero-guide">
        <h2>Format des images</h2>
        <p>
          <strong>2400 × 1000 pixels</strong>, horizontale, en JPG, PNG ou WebP. Placez la voiture au centre droit (entre 35 % et 85 % de la largeur) :
          le texte s’affiche à gauche. Les images lourdes sont allégées automatiquement.
        </p>
        <p>Si vous laissez le grand titre et le petit titre vides, l’accueil affiche « {DEFAULT_HERO_TITLE} » et « {DEFAULT_HERO_TEXT} ».</p>
      </div>
      {POSITIONS.map((position) => (
        <HeroSlideCard key={position} position={position} cars={cars}
          slide={slides.find((slide) => slide.position === position)}
          onChange={(changed, slide) => setSlides((current) => [
            ...(current ?? []).filter((item) => item.position !== changed), ...(slide ? [slide] : []),
          ])} />
      ))}
    </div>
  );
}
