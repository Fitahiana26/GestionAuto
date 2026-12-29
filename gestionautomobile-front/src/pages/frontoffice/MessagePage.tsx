import { Link } from "react-router-dom";
import MessageForm from "../../components/message/MessageForm";
import PageHeading from "../../components/PageHeading";

export default function MessagePage() {
  return (
    <main>
      <PageHeading eyebrow="Contact" title="Nous contacter">
        Vous avez une question ? Envoyez-nous votre message. Notre équipe vous répondra dans les meilleurs délais.
      </PageHeading>
      <div className="fo-wrap py-10 lg:py-14">
        <div className="grid items-start gap-8 lg:grid-cols-[1.6fr_1fr] lg:gap-12">
          <div className="fo-panel p-6 sm:p-8">
            <MessageForm />
          </div>
          <aside className="border-l-2 border-gold pl-6">
            <h2 className="text-xl font-semibold tracking-tight text-navy">Avant d’écrire</h2>
            <p className="mt-2 leading-relaxed text-muted">
              La réponse est peut-être déjà dans notre foire aux questions. Si votre message concerne un véhicule,
              indiquez sa marque et son modèle.
            </p>
            <p className="mt-4"><Link to="/faq" className="fo-link">Consulter la FAQ</Link></p>
          </aside>
        </div>
      </div>
    </main>
  );
}
