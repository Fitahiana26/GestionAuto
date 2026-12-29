
import { useState } from "react";
import { sendMessage } from "../../services/messageService";
import { getApiErrorMessage } from "../../utils/errors";

const MAX_MESSAGE_LENGTH = 2000;

export default function MessageForm() {
  const [message, setMessage] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const handleSubmit = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    if (!message.trim()) {
      setError("Veuillez saisir un message.");
      return;
    }
    if (message.trim().length > MAX_MESSAGE_LENGTH) {
      setError(`Le message ne peut pas dépasser ${MAX_MESSAGE_LENGTH} caractères.`);
      return;
    }

    try {
      setLoading(true);
      setError("");
      setSuccess("");

      await sendMessage(message.trim());

      setMessage("");
      setSuccess("Votre message a été envoyé avec succès !");
    } catch (err) {
      // Pas de console.error(err) : l'erreur Axios embarque la configuration de la requête.
      setError(getApiErrorMessage(err, "Impossible d'envoyer votre message. Veuillez réessayer."));
    } finally {
      setLoading(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="grid gap-4">
      <label htmlFor="message" className="fo-label">Votre message</label>

      <textarea
        id="message"
        className="fo-field resize-y"
        value={message}
        onChange={(e) => setMessage(e.target.value)}
        placeholder="Écrivez votre message ici..."
        rows={7}
        maxLength={MAX_MESSAGE_LENGTH}
        disabled={loading}
      />

      {error && <p role="alert" className="fo-error">{error}</p>}
      {success && <p role="status" className="fo-success">{success}</p>}

      <button type="submit" disabled={loading}
        className="fo-btn justify-self-start">
        {loading ? "Envoi en cours..." : "Envoyer"}
      </button>
    </form>
  );
}
