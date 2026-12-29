import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import type { Car } from "../types/Car";
import type { HeroSlide } from "../types/HeroSlide";
import { heroText } from "../utils/heroText";
import "./HeroCarousel.css";

const DELAY_MS = 6000;

interface Props {
  slides: HeroSlide[];
  voitures: Car[];
}

function Arrow({ d }: { d: string }) {
  return <svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d={d} /></svg>;
}

/** Carrousel de la page d'accueil. Les images se changent dans Paramètres → Images d'accueil. */
export default function HeroCarousel({ slides, voitures }: Props) {
  const [index, setIndex] = useState(0);
  const [stopped, setStopped] = useState(() => window.matchMedia("(prefers-reduced-motion: reduce)").matches);
  const [hovered, setHovered] = useState(false);
  const touchStart = useRef<number | null>(null);
  const count = slides.length;
  const slide = slides[index];
  const { title, text } = heroText(slide);
  const car = voitures.find((item) => item.id === slide.carId);

  const go = (step: number) => setIndex((current) => (current + step + count) % count);

  useEffect(() => {
    if (count < 2 || stopped || hovered) return;
    const timer = window.setTimeout(() => setIndex((current) => (current + 1) % count), DELAY_MS);
    return () => window.clearTimeout(timer);
  }, [index, count, stopped, hovered]);

  return (
    <section className="hc" aria-roledescription="carrousel" aria-label="À la une"
      onMouseEnter={() => setHovered(true)} onMouseLeave={() => setHovered(false)}
      onFocus={() => setHovered(true)} onBlur={() => setHovered(false)}
      onTouchStart={(event) => { touchStart.current = event.touches[0].clientX; }}
      onTouchEnd={(event) => {
        const distance = event.changedTouches[0].clientX - (touchStart.current ?? event.changedTouches[0].clientX);
        touchStart.current = null;
        if (count > 1 && Math.abs(distance) > 50) go(distance < 0 ? 1 : -1);
      }}>
      <div className="hc-images">
        {slides.map((item, position) => (
          <img key={item.position} src={item.imageUrl} alt="" className={position === index ? "is-active" : ""}
            fetchPriority={position === 0 ? "high" : "low"} />
        ))}
      </div>

      <div className="fo-wrap hc-body">
        <div key={slide.position} className="hc-text">
          <h1 className={title.length > 30 ? "is-long" : undefined}>{title}</h1>
          {text && <p>{text}</p>}
          <div className="hc-buttons">
            <Link to={car ? `/voitures/${encodeURIComponent(car.id)}` : "/voitures"} className="fo-btn fo-btn--light">Découvrir</Link>
            <Link to={car ? `/reservation?carId=${encodeURIComponent(car.id)}` : "/reservation"} className="fo-btn fo-btn--ghost">Réserver</Link>
          </div>
        </div>

        {count > 1 && (
          <div className="hc-nav">
            <div className="hc-tabs">
              {slides.map((item, position) => (
                <button key={item.position} type="button" aria-current={position === index}
                  aria-label={`Image ${position + 1} sur ${count}${item.label ? ` : ${item.label}` : ""}`}
                  onClick={() => setIndex(position)}>
                  <span>{item.label}</span>
                </button>
              ))}
            </div>
            <button type="button" className="hc-pause" aria-label={stopped ? "Relancer le défilement" : "Arrêter le défilement"}
              onClick={() => setStopped(!stopped)}>
              <Arrow d={stopped ? "M8 5l11 7-11 7z" : "M8 5v14M16 5v14"} />
            </button>
          </div>
        )}
      </div>

      {count > 1 && (
        <>
          <button type="button" className="hc-arrow hc-arrow--prev" aria-label="Image précédente" onClick={() => go(-1)}><Arrow d="M15 5l-7 7 7 7" /></button>
          <button type="button" className="hc-arrow hc-arrow--next" aria-label="Image suivante" onClick={() => go(1)}><Arrow d="M9 5l7 7-7 7" /></button>
        </>
      )}
    </section>
  );
}
