import { useEffect, useState } from "react";
import axios from "axios";
import { getFaqs } from "../../services/faqService";
import type { Faq } from "../../types/Faq";
import "./FaqPage.css";

function getErrorMessage(error: unknown): string {
  if (axios.isAxiosError<{ detail?: string; message?: string }>(error)) {
    const data = error.response?.data;
    return data?.detail ?? data?.message ?? "Vérifiez que le serveur est démarré.";
  }
  return "Une erreur inattendue est survenue pendant le chargement.";
}

export default function FaqPage() {
  const [faqs, setFaqs] = useState<Faq[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;

    async function loadFaqs() {
      try {
        const data = await getFaqs();
        if (active) {
          setFaqs(data.filter((faq) => faq.statut?.trim().toUpperCase() === "ACTIF"));
        }
      } catch (requestError: unknown) {
        if (active) {
          setError(getErrorMessage(requestError));
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    loadFaqs();
    return () => {
      active = false;
    };
  }, []);

  return (
    <main className="faq-page">
      <header className="faq-header">
        <p className="faq-eyebrow">Ride Korea</p>
        <h1>Questions fréquentes</h1>
        <p>Les réponses aux questions les plus courantes sur nos véhicules et nos services.</p>
      </header>

      {loading && <p role="status">Chargement des questions…</p>}
      {error && <p role="alert">Impossible de charger la FAQ : {error}</p>}
      {!loading && !error && faqs.length === 0 && (
        <p>Aucune question fréquente n’est disponible pour le moment.</p>
      )}
      {!loading && !error && faqs.length > 0 && (
        <section className="faq-list" aria-label="Questions et réponses">
          {faqs.map((faq) => (
            <details className="faq-item" key={faq.id}>
              <summary>{faq.question}</summary>
              <p>{faq.reponse}</p>
            </details>
          ))}
        </section>
      )}

      <p className="faq-contact">
        Vous avez besoin d’aide ? <a href="/messages">Contactez-nous</a>.
      </p>
      <a className="faq-back-link" href="/home">
        Retour à l’accueil
      </a>
    </main>
  );
}
