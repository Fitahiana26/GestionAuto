
import MessageForm from "../../components/message/MessageForm";

export default function MessagePage() {
  return (
    <main className="message-page">
      <div className="message-container">
        <h1>Nous contacter</h1>
        <p>
          Vous avez une question ? Envoyez-nous votre message.
          Notre équipe vous répondra dans les meilleurs délais.
        </p>

        <MessageForm />
      </div>
    </main>
  );
}
