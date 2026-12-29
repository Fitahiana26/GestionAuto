import { useId } from "react";
import type { Car } from "../types/Car";
import { carColor, carShape } from "../utils/carDisplay";

/** Tracés de profil repris de public/site-voitures 3/catalogue.js. */
const SHAPES = {
  coupe: { body: "M40 164L40 142Q42 120 72 114L192 100Q236 60 304 52L382 52Q444 56 494 94L548 106Q566 110 566 132L566 164Q563 172 550 172L512 172A52 52 0 0 0 408 172L196 172A52 52 0 0 0 92 172L54 172Q40 172 40 164Z", win: "M210 100Q246 66 304 60L334 60L334 100ZM346 60L380 60Q432 64 470 96L470 100L346 100Z", light: "M42 132Q50 122 76 118L78 126Q56 130 44 138Z", shine: "M80 126L548 118L548 122L80 131Z", tail: "M554 112h12v14h-12z", extra: "", a: 144, b: 460, y: 172, r: 42 },
  suv: { body: "M36 162L36 126Q38 106 64 102L168 94L218 48Q224 42 236 42L498 42Q518 42 528 58L556 98Q566 102 566 120L566 162Q564 170 552 170L514 170A54 54 0 0 0 406 170L198 170A54 54 0 0 0 90 170L48 170Q36 170 36 162Z", win: "M182 94L226 52L300 52L300 94ZM312 52L404 52L404 94L312 94ZM416 52L494 52Q508 52 516 64L536 94L416 94Z", light: "M38 116Q44 106 66 104L68 112Q50 114 40 122Z", shine: "M70 120L556 114L556 118L70 125Z", tail: "M556 108h10v18h-10z", extra: "M240 36h250v5h-250z", a: 144, b: 460, y: 170, r: 44 },
  hatch: { body: "M50 164L50 132Q52 114 80 110L172 100Q214 54 282 48L432 48Q470 50 498 80L530 114Q540 120 540 138L540 164Q538 172 526 172L488 172A50 50 0 0 0 388 172L208 172A50 50 0 0 0 108 172L62 172Q50 172 50 164Z", win: "M188 100Q224 62 282 56L330 56L330 100ZM342 56L428 56Q462 58 486 86L496 100L342 100Z", light: "M52 124Q58 114 82 112L84 120Q64 122 54 130Z", shine: "M84 128L534 124L534 128L84 133Z", tail: "M530 118h10v16h-10z", extra: "", a: 158, b: 438, y: 172, r: 40 },
  pickup: { body: "M30 160L30 122Q32 104 58 100L160 92L206 46Q212 40 224 40L330 40Q344 40 346 54L350 98L566 98Q572 98 572 106L572 160Q570 170 558 170L512 170A52 52 0 0 0 408 170L196 170A52 52 0 0 0 92 170L42 170Q30 170 30 160Z", win: "M174 92L214 50L262 50L262 92ZM274 50L330 50Q336 50 337 58L340 92L274 92Z", light: "M32 112Q38 102 60 100L62 108Q44 110 34 118Z", shine: "M64 118L566 114L566 118L64 123Z", tail: "M564 108h8v18h-8z", extra: "M350 98L566 98L566 106L350 106Z", a: 144, b: 460, y: 170, r: 42 },
};

/** Dessin décoratif d'une voiture, affiché quand elle n'a pas de photo. */
export default function CarDrawing({ car }: { car: Car }) {
  const uid = useId();
  const shape = SHAPES[carShape(car)];
  const color = carColor(car);
  const rim = Math.round(shape.r * 0.62);

  return (
    <svg className="pk-drawing" viewBox="0 0 600 236" aria-hidden="true">
      <defs>
        <linearGradient id={`b${uid}`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor={`color-mix(in srgb, ${color} 62%, #fff)`} />
          <stop offset=".48" stopColor={color} />
          <stop offset="1" stopColor={`color-mix(in srgb, ${color} 62%, #000)`} />
        </linearGradient>
        <linearGradient id={`w${uid}`} x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#465264" /><stop offset=".5" stopColor="#141920" /><stop offset="1" stopColor="#26303c" />
        </linearGradient>
        <radialGradient id={`r${uid}`} cx=".38" cy=".32" r=".85">
          <stop offset="0" stopColor="#eef1f4" /><stop offset=".6" stopColor="#a3aab4" /><stop offset="1" stopColor="#5f656e" />
        </radialGradient>
      </defs>
      <ellipse cx="300" cy={shape.y + shape.r} rx="272" ry="10" opacity=".2" />
      <path d={shape.body} fill={`url(#b${uid})`} />
      <path d={shape.win} fill={`url(#w${uid})`} />
      {shape.extra && <path d={shape.extra} opacity=".25" />}
      <path d={shape.shine} fill="#fff" opacity=".38" />
      <path d={shape.light} fill="#fff7da" />
      <path d={shape.tail} fill="#e5372b" />
      {[shape.a, shape.b].map((cx) => (
        <g key={cx} className="pk-wheel" style={{ transformOrigin: `${cx}px ${shape.y}px` }}>
          <circle cx={cx} cy={shape.y} r={shape.r} fill="#16181c" />
          <circle cx={cx} cy={shape.y} r={shape.r - 6} fill="#23262b" />
          <circle cx={cx} cy={shape.y} r={rim} fill={`url(#r${uid})`} />
          {[0, 72, 144, 216, 288].map((angle) => (
            <rect key={angle} x={cx - 3} y={shape.y - rim + 3} width="6" height={rim - 5} rx="3"
              fill="#6b727c" transform={`rotate(${angle} ${cx} ${shape.y})`} />
          ))}
          <circle cx={cx} cy={shape.y} r={Math.round(shape.r * 0.17)} fill="#3a3e46" />
        </g>
      ))}
    </svg>
  );
}
