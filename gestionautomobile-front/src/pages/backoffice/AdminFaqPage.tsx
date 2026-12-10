import { useState, type FormEvent } from "react";
import axios from "axios";
import { Link } from "react-router-dom";
import { createFaq } from "../../services/faqService";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminFaqPage.css";

export default function AdminFaqPage() {
  const [question, setQuestion] = useState("");
  const [reponse, setReponse] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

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
      await createFaq(normalizedQuestion, normalizedAnswer);
      setQuestion("");
      setReponse("");
      setSuccess("La question fréquente a été ajoutée.");
    } catch (requestError: unknown) {
      setError(
        axios.isAxiosError(requestError)
          ? getApiErrorMessage(requestError, "Impossible d’ajouter la question fréquente.")
          : "Une erreur inattendue est survenue pendant l’ajout.",
      );
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="admin-faq-page">
      <header className="admin-faq-header">
        <div>
          <p className="admin-faq-eyebrow">Administration</p>
          <h1>Ajouter une question fréquente</h1>
          <p>Rédigez une question et sa réponse pour la page FAQ publique.</p>
        </div>
        <div className="admin-faq-actions">
          <Link to="/faq">Voir la FAQ publique</Link>
          <Link to="/admin/dashboard">Retour au tableau de bord</Link>
        </div>
      </header>

      <form className="admin-faq-form" onSubmit={handleSubmit}>
        <label htmlFor="faq-question">Question</label>
        <input
          id="faq-question"
          value={question}
          onChange={(event) => setQuestion(event.target.value)}
          maxLength={500}
          required
        />

        <label htmlFor="faq-answer">Réponse</label>
        <textarea
          id="faq-answer"
          value={reponse}
          onChange={(event) => setReponse(event.target.value)}
          rows={8}
          required
        />

        <button type="submit" disabled={submitting}>
          {submitting ? "Ajout en cours…" : "Ajouter la question"}
        </button>
      </form>

      {error && <p className="admin-faq-error" role="alert">{error}</p>}
      {success && <p className="admin-faq-success" role="status">{success}</p>}
    </main>
  );
}
