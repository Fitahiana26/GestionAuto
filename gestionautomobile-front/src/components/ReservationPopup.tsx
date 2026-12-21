import { useEffect, useRef } from "react";
import "./ReservationPopup.css";

interface ReservationPopupProps {
    open: boolean;
    onClose: () => void;
    reservationRef?: string;
}

export default function ReservationPopup({ open, onClose, reservationRef }: ReservationPopupProps) {
    const buttonRef = useRef<HTMLButtonElement>(null);

    // Fermeture avec la touche Échap + focus sur le bouton à l'ouverture.
    useEffect(() => {
        if (!open) return;
        buttonRef.current?.focus();

        function onKeyDown(event: KeyboardEvent) {
            if (event.key === "Escape") onClose();
        }
        window.addEventListener("keydown", onKeyDown);
        return () => window.removeEventListener("keydown", onKeyDown);
    }, [open, onClose]);

    if (!open) return null;

    return (
        <div className="reservation-popup-overlay" onClick={onClose}>
            <div
                className="reservation-popup"
                role="dialog"
                aria-modal="true"
                aria-labelledby="reservation-popup-title"
                onClick={(event) => event.stopPropagation()}
            >
                <div className="reservation-popup-icon" aria-hidden="true">⏳</div>

                <h2 id="reservation-popup-title">Réservation enregistrée</h2>

                <p className="reservation-popup-text">
                    Votre réservation{reservationRef ? ` n° ${reservationRef}` : ""} a bien été enregistrée.
                    Toutefois, celle-ci est <strong>en attente de confirmation</strong>.
                </p>

                <p className="reservation-popup-text">
                    Afin de finaliser et de confirmer votre réservation, nous vous invitons à contacter
                    notre service commercial au <strong>+261 11 121 12</strong>.
                </p>

                <p className="reservation-popup-text">
                    Notre équipe reste à votre disposition pour vous accompagner dans les prochaines étapes.
                </p>

                <button
                    ref={buttonRef}
                    type="button"
                    className="reservation-popup-button"
                    onClick={onClose}
                >
                    J’ai compris
                </button>
            </div>
        </div>
    );
}