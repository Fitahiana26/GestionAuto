import { useEffect, useState } from "react";
import { getVoitures } from "../services/carService";
import type { Car } from "../types/Car";
import { getApiErrorMessage } from "../utils/errors";

function getErrorMessage(error: unknown): string {
  return getApiErrorMessage(error, "Impossible de charger les voitures pour le moment.");
}

export function useVoitures() {
  const [voitures, setVoitures] = useState<Car[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let alive = true;

    async function chargerVoitures() {
      try {
        setLoading(true);
        setError(null);

        const data = await getVoitures();

        if (alive) {
          setVoitures(data);
        }
      } catch (requestError: unknown) {
        if (alive) {
          setError(getErrorMessage(requestError));
        }
      } finally {
        if (alive) {
          setLoading(false);
        }
      }
    }

    chargerVoitures();

    return () => {
      alive = false;
    };
  }, []);

  return { voitures, loading, error };
}
