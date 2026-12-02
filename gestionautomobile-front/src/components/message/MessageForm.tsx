
import { useState } from "react";
import { sendMessage } from "../../services/messageService";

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

    try {
      setLoading(true);
      setError("");
      setSuccess("");

      await sendMessage(message.trim());

      setMessage("");
      setSuccess("Votre message a été envoyé avec succès !");
    } catch (err) {
      setError("Impossible d'envoyer votre message. Veuillez réessayer.");
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  return (
    <form onSubmit={handleSubmit}>
      <label htmlFor="message">Votre message</label>

      <textarea
        id="message"
        value={message}
        onChange={(e) => setMessage(e.target.value)}
        placeholder="Écrivez votre message ici..."
        rows={5}
        disabled={loading}
      />

      {error && <p style={{ color: "red" }}>{error}</p>}
      {success && <p style={{ color: "green" }}>{success}</p>}

      <button type="submit" disabled={loading}>
        {loading ? "Envoi en cours..." : "Envoyer"}
      </button>
    </form>
  );
}
