
import { useEffect, useState, type FormEvent } from "react";
import axios from "axios";
import { Link } from "react-router-dom";
import DashboardLink from "../../components/DashboardLink";
import {
  getFaqs,
  createFaq,
  updateFaq,
  deleteFaq,
} from "../../services/faqService";
import type { Faq } from "../../types/Faq";
import { useAuth } from "../../hooks/useAuth";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminFaqPage.css";

export default function AdminFaqPage() {
  const { can } = useAuth();
  const [faqs, setFaqs] = useState<Faq[]>([]);
  const [question, setQuestion] = useState("");
  const [reponse, setReponse] = useState("");
  const [search, setSearch] = useState("");

  const [editingId, setEditingId] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [deletingId, setDeletingId] = useState<string | null>(null);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  async function loadFaqs() {
    setLoading(true);
    setError("");

    try {
      const data = await getFaqs();
      setFaqs(data);
    } catch (requestError: unknown) {
      setError(
        axios.isAxiosError(requestError)
          ? getApiErrorMessage(requestError, "Impossible de charger les FAQ.")
          : "Une erreur inattendue est survenue."
      );
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    let active = true;

    getFaqs()
      .then((data) => {
        if (active) {
          setFaqs(data);
        }
      })
      .catch((requestError: unknown) => {
        if (active) {
          setError(
            axios.isAxiosError(requestError)
              ? getApiErrorMessage(requestError, "Impossible de charger les FAQ.")
              : "Une erreur inattendue est survenue."
          );
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, []);

  function resetForm() {
    setQuestion("");
    setReponse("");
    setEditingId(null);
    setError("");
  }

  function handleEdit(faq: Faq) {
    setEditingId(faq.id);
    setQuestion(faq.question);
    setReponse(faq.reponse);
    setError("");
    setSuccess("");

    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    setError("");
    setSuccess("");

    const normalizedQuestion = question.trim();
    const normalizedAnswer = reponse.trim();

    if (!normalizedQuestion || !normalizedAnswer) {
      setError("La question et la réponse sont obligatoires.");
      return;
    }

    setSubmitting(true);

    try {
      if (editingId) {
        await updateFaq(editingId, normalizedQuestion, normalizedAnswer);
        setSuccess("La FAQ a été modifiée avec succès.");
      } else {
        await createFaq(normalizedQuestion, normalizedAnswer);
        setSuccess("La FAQ a été ajoutée avec succès.");
      }

      resetForm();
      await loadFaqs();
    } catch (requestError: unknown) {
      setError(
        axios.isAxiosError(requestError)
          ? getApiErrorMessage(
            requestError,
            "Impossible d'enregistrer la FAQ."
          )
          : "Une erreur inattendue est survenue."
      );
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(faq: Faq) {
    const confirmed = window.confirm(
      `Voulez-vous vraiment supprimer cette FAQ ?\n\n${faq.question}`
    );

    if (!confirmed) return;

    setError("");
    setSuccess("");
    setDeletingId(faq.id);

    try {
      await deleteFaq(faq.id);

      if (editingId === faq.id) {
        resetForm();
      }

      setSuccess("La FAQ a été supprimée avec succès.");
      await loadFaqs();
    } catch (requestError: unknown) {
      setError(
        axios.isAxiosError(requestError)
          ? getApiErrorMessage(
            requestError,
            "Impossible de supprimer cette FAQ."
          )
          : "Une erreur inattendue est survenue."
      );
    } finally {
      setDeletingId(null);
    }
  }

  const filteredFaqs = faqs.filter((faq) =>
    `${faq.question} ${faq.reponse}`
      .toLowerCase()
      .includes(search.toLowerCase().trim())
  );

  return (
    <main className="admin-faq-page">
      <header className="admin-faq-header">
        <div>
          <p className="admin-faq-eyebrow">Administration</p>
          <h1>Gestion des FAQ</h1>
          <p>
            Gérez les questions et réponses affichées sur votre site.
          </p>
        </div>

        <div className="admin-faq-actions">
          <Link to="/faq">Voir la FAQ publique</Link>
          <DashboardLink />
        </div>
      </header>

      {error && (
        <p className="admin-faq-error" role="alert">{error}</p>
      )}

      {success && (
        <p className="admin-faq-success" role="status">{success}</p>
      )}

      {(editingId || can("CONTENU_SITE_CREER")) && <section className="admin-faq-form-section">
        <h2>{editingId ? "Modifier une FAQ" : "Ajouter une FAQ"}</h2>

        <form className="admin-faq-form" onSubmit={handleSubmit}>
          <label htmlFor="faq-question">Question</label>
          <input
            id="faq-question"
            value={question}
            onChange={(event) => setQuestion(event.target.value)}
            maxLength={500}
            placeholder="Saisissez votre question..."
            required
          />

          <label htmlFor="faq-answer">Réponse</label>
          <textarea
            id="faq-answer"
            value={reponse}
            onChange={(event) => setReponse(event.target.value)}
            rows={5}
            placeholder="Saisissez votre réponse..."
            required
          />

          <div className="admin-faq-form-actions">
            <button type="submit" disabled={submitting}>
              {submitting
                ? "Enregistrement..."
                : editingId
                  ? "Enregistrer les modifications"
                  : "Ajouter la FAQ"}
            </button>

            {editingId && (
              <button type="button" onClick={resetForm}>
                Annuler
              </button>
            )}
          </div>
        </form>
      </section>}

      <section className="admin-faq-list-section">
        <div className="admin-faq-list-header">
          <div>
            <h2>Liste des FAQ</h2>
            <p>{faqs.length} question(s) enregistrée(s)</p>
          </div>

          <input
            type="search"
            className="admin-faq-search"
            placeholder="Rechercher une FAQ..."
            value={search}
            onChange={(event) => setSearch(event.target.value)}
          />
        </div>

        {loading ? (
          <p>Chargement des FAQ...</p>
        ) : filteredFaqs.length === 0 ? (
          <p>
            {search
              ? "Aucune FAQ ne correspond à votre recherche."
              : "Aucune FAQ enregistrée pour le moment."}
          </p>
        ) : (
          <div className="admin-faq-list">
            {filteredFaqs.map((faq) => (
              <article className="admin-faq-item" key={faq.id}>
                <div className="admin-faq-item-content">
                  <h3>{faq.question}</h3>
                  <p>{faq.reponse}</p>
                </div>

                <div className="admin-faq-item-actions">
                  {can("CONTENU_SITE_MODIFIER") && <button
                    type="button"
                    onClick={() => handleEdit(faq)}
                    disabled={submitting || deletingId !== null}
                  >
                    Modifier
                  </button>}

                  {can("CONTENU_SITE_SUPPRIMER") && <button
                    type="button"
                    onClick={() => void handleDelete(faq)}
                    disabled={deletingId !== null || submitting}
                  >
                    {deletingId === faq.id
                      ? "Suppression..."
                      : "Supprimer"}
                  </button>}
                </div>
              </article>
            ))}
          </div>
        )}
      </section>
    </main>
  );
}
