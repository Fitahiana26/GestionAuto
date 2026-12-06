import { useEffect, useState } from "react";
import axios from "axios";
import { Link } from "react-router-dom";
import { getMessages, getMessagesByUser } from "../../services/messageService";
import type { Message } from "../../types/Message";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminMessageListPage.css";

function userName(message: Message): string {
  const name = [message.user?.firstName, message.user?.name].filter(Boolean).join(" ");
  return name || message.user?.email || "Utilisateur inconnu";
}

function formatDate(value: string): string {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "Date indisponible";
  return new Intl.DateTimeFormat("fr-FR", {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(date);
}

export default function AdminMessageListPage() {
  const [messages, setMessages] = useState<Message[]>([]);
  const [selectedUserId, setSelectedUserId] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reloadKey, setReloadKey] = useState(0);
  const [users, setUsers] = useState<Message[]>([]);

  useEffect(() => {
    let active = true;

    async function loadMessages() {
      setLoading(true);
      setError("");
      try {
        const allMessages = await getMessages();
        const data = selectedUserId
          ? await getMessagesByUser(selectedUserId)
          : allMessages;
        if (active) {
          setMessages(data);
          setUsers(Array.from(
            new Map(
              allMessages
                .filter((message) => message.user?.id)
                .map((message) => [message.user.id, message]),
            ).values(),
          ));
        }
      } catch (requestError: unknown) {
        if (active) {
          setError(
            axios.isAxiosError(requestError)
              ? getApiErrorMessage(requestError, "Impossible de charger les messages.")
              : "Une erreur inattendue est survenue pendant le chargement.",
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    void loadMessages();
    return () => {
      active = false;
    };
  }, [selectedUserId, reloadKey]);

  return (
    <main className="admin-messages-page">
      <header className="admin-messages-header">
        <div>
          <p className="admin-messages-eyebrow">Administration</p>
          <h1>Messages des utilisateurs</h1>
          <p>Consultez les messages envoyés depuis le formulaire de contact.</p>
        </div>
        <div className="admin-messages-actions">
          <button type="button" onClick={() => setReloadKey((key) => key + 1)} disabled={loading}>
            {loading ? "Actualisation…" : "Actualiser"}
          </button>
          <Link to="/admin/dashboard">Retour au tableau de bord</Link>
        </div>
      </header>

      <div className="admin-messages-filter">
        <label htmlFor="message-user">Filtrer par utilisateur</label>
        <select
          id="message-user"
          value={selectedUserId}
          onChange={(event) => setSelectedUserId(event.target.value)}
        >
          <option value="">Tous les utilisateurs</option>
          {users.map((message) => (
            <option key={message.user.id} value={message.user.id}>
              {userName(message)}
              {message.user.email ? ` — ${message.user.email}` : ""}
            </option>
          ))}
        </select>
      </div>

      {loading && <p className="admin-messages-status" role="status">Chargement des messages…</p>}
      {error && <p className="admin-messages-error" role="alert">{error}</p>}
      {!loading && !error && messages.length === 0 && (
        <p className="admin-messages-empty">Aucun message trouvé.</p>
      )}

      {!loading && !error && messages.length > 0 && (
        <section className="admin-messages-list" aria-label="Liste des messages">
          {messages.map((message) => (
            <article className="admin-message-card" key={message.id}>
              <header>
                <div>
                  <h2>{userName(message)}</h2>
                  {message.user?.email && <p>{message.user.email}</p>}
                </div>
                <time dateTime={message.date}>{formatDate(message.date)}</time>
              </header>
              <p className="admin-message-content">{message.message}</p>
            </article>
          ))}
        </section>
      )}
    </main>
  );
}
