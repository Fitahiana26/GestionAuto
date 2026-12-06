import MessageForm from "../../components/message/MessageForm";
import PageHeading from "../../components/PageHeading";

export default function MessagePage() {
  return (
    <main>
      <PageHeading eyebrow="Contact" title="Nous contacter">
        Vous avez une question ? Envoyez-nous votre message. Notre équipe vous répondra dans les meilleurs délais.
      </PageHeading>
      <div className="mx-auto max-w-[1400px] px-6 pb-24 lg:px-10">
        <div className="max-w-2xl">
          <MessageForm />
        </div>
      </div>
    </main>
  );
}
