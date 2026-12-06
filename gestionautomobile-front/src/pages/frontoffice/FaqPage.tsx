import { useEffect, useState } from "react";
import axios from "axios";
import { Link } from "react-router-dom";
import { getFaqs } from "../../services/faqService";
import type { Faq } from "../../types/Faq";
import PageHeading from "../../components/PageHeading";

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
          setFaqs(data);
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
    <main>
      <PageHeading eyebrow="Ride Korea" title="Questions fréquentes">
        Les réponses aux questions les plus courantes sur nos véhicules et nos services.
      </PageHeading>

      <div className="mx-auto max-w-[1400px] px-6 pb-24 lg:px-10">
        {loading && <p role="status" className="text-muted">Chargement des questions…</p>}
        {error && <p role="alert" className="text-red-700">Impossible de charger la FAQ : {error}</p>}
        {!loading && !error && faqs.length === 0 && (
          <p className="text-muted">Aucune question fréquente n’est disponible pour le moment.</p>
        )}
        {!loading && !error && faqs.length > 0 && (
          <section className="max-w-4xl divide-y divide-line border-y border-line" aria-label="Questions et réponses">
            {faqs.map((faq) => (
              <details className="group py-6" key={faq.id}>
                <summary className="flex cursor-pointer list-none items-center justify-between gap-6 text-xl font-light text-navy [&::-webkit-details-marker]:hidden">
                  {faq.question}
                  <span aria-hidden="true" className="text-2xl text-gold transition-transform duration-300 group-open:rotate-45">+</span>
                </summary>
                <p className="mt-4 max-w-3xl leading-relaxed text-muted">{faq.reponse}</p>
              </details>
            ))}
          </section>
        )}

        <p className="mt-14 text-muted">
          Vous avez besoin d’aide ?{" "}
          <Link to="/messages" className="font-semibold text-brand underline underline-offset-4">Contactez-nous</Link>.
        </p>
      </div>
    </main>
  );
}
