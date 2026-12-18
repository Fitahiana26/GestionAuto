import { useState } from "react";
import { getExpenseImage } from "../services/expenseService";
import { getApiErrorMessage } from "../utils/errors";

interface ExpenseImageViewerProps {
    expenseId: string;
    hasImage?: boolean;
}

export default function ExpenseImageViewer({ expenseId, hasImage }: ExpenseImageViewerProps) {
    const [src, setSrc] = useState<string | null>(null);
    const [loading, setLoading] = useState(false);
    const [open, setOpen] = useState(false);
    const [error, setError] = useState("");

    if (!hasImage) return <span>—</span>;

    async function show() {
        setError("");
        if (src) {
            setOpen(true);
            return;
        }
        setLoading(true);
        try {
            const data = await getExpenseImage(expenseId);
            setSrc(`data:${data.imageType};base64,${data.imageBase64}`);
            setOpen(true);
        } catch (err: unknown) {
            setError(getApiErrorMessage(err, "Impossible de charger l'image."));
        } finally {
            setLoading(false);
        }
    }

    return (
        <>
            <button type="button" className="admin-expenses-secondary" onClick={show} disabled={loading}>
                {loading ? "Chargement…" : "Voir l'image"}
            </button>
            {error && <span role="alert"> {error}</span>}

            {open && src && (
                <div
                    onClick={() => setOpen(false)}
                    style={{
                        position: "fixed",
                        inset: 0,
                        background: "rgba(0, 0, 0, 0.7)",
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "center",
                        zIndex: 1000,
                        cursor: "zoom-out",
                    }}
                >
                    <img src={src} alt="Justificatif" style={{ maxWidth: "90%", maxHeight: "90%" }} />
                </div>
            )}
        </>
    );
}