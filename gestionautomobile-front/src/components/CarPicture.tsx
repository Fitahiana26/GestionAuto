import { useState } from "react";
import type { Car } from "../types/Car";
import CarDrawing from "./CarDrawing";

/** Photo de la voiture, ou son dessin si elle n'en a pas ou si le fichier est introuvable. */
export default function CarPicture({ car, photo }: { car: Car; photo?: string }) {
  const [failed, setFailed] = useState<string>();

  return photo && photo !== failed
    ? <img src={photo} alt="" loading="lazy" referrerPolicy="no-referrer" onError={() => setFailed(photo)} />
    : <CarDrawing car={car} />;
}
