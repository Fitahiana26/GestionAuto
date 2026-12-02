import { useEffect, useState } from "react";
import axios from "axios";
import { getVoitures } from "../services/carService";
import type { Car } from "../types/Car";

function getErrorMessage(error: unknown): string {
  if (axios.isAxiosError<{ detail?: string; message?: string }>(error)) {
    const data = error.response?.data;
    return data?.detail ?? data?.message ?? "Vérifiez que le serveur Spring Boot est démarré.";
  }
  return "Une erreur inattendue est survenue pendant le chargement.";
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
