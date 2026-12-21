import { useEffect, useRef, useState, type ChangeEvent } from "react";
import { getPaymentRule } from "../utils/paymentRules";

const MAX_SIZE = 5 * 1024 * 1024; // 5 Mo, comme le back
const ACCEPTED_TYPES = [
    "image/jpeg",
    "image/png",
    "image/webp",
    "application/pdf",
    "application/msword",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
];
const ACCEPT_ATTRIBUTE = ".jpg,.jpeg,.png,.webp,.pdf,.doc,.docx";

interface Props {
    categoryId: string;
    reference: string;
    onReferenceChange: (value: string) => void;
    file: File | null;
    onFileChange: (file: File | null) => void;
}

export default function PaymentProofFields({
    categoryId,
    reference,
    onReferenceChange,
    onFileChange,
}: Props) {
    const rule = getPaymentRule(categoryId);
    const [preview, setPreview] = useState<string | null>(null);
    const [fileName, setFileName] = useState("");
    const [fileError, setFileError] = useState("");
    const inputRef = useRef<HTMLInputElement>(null);
    const previewRef = useRef<string | null>(null);

    // Libère l'aperçu quand le composant disparaît
    useEffect(() => {
        return () => {
            if (previewRef.current) URL.revokeObjectURL(previewRef.current);
        };
    }, []);

    // Remplace l'aperçu (images seulement) en libérant l'ancien
    function updatePreview(next: File | null) {
        if (previewRef.current) URL.revokeObjectURL(previewRef.current);
        previewRef.current = next && next.type.startsWith("image/") ? URL.createObjectURL(next) : null;
        setPreview(previewRef.current);
        setFileName(next?.name ?? "");
    }

    function reject(event: ChangeEvent<HTMLInputElement>, message: string) {
        setFileError(message);
        event.target.value = "";
        updatePreview(null);
        onFileChange(null);
    }

    function handleFile(event: ChangeEvent<HTMLInputElement>) {
        const selected = event.target.files?.[0] ?? null;
        setFileError("");
        if (!selected) {
            updatePreview(null);
            onFileChange(null);
            return;
        }
        if (!ACCEPTED_TYPES.includes(selected.type)) {
            reject(event, "Format non accepté (images, PDF, Word ou Excel uniquement).");
            return;
        }
        if (selected.size > MAX_SIZE) {
            reject(event, "Le fichier dépasse 5 Mo.");
            return;
        }
        updatePreview(selected);
        onFileChange(selected);
    }

    function removeFile() {
        updatePreview(null);
        onFileChange(null);
        setFileError("");
        if (inputRef.current) inputRef.current.value = "";
    }

    return (
        <>
            <label htmlFor="payment-reference">
                {rule.referenceLabel}
                {rule.referenceRequired ? " *" : " (facultatif)"}
            </label>
            <input
                id="payment-reference"
                value={reference}
                onChange={(event) => onReferenceChange(event.target.value)}
                maxLength={50}
                required={rule.referenceRequired}
            />

            <label htmlFor="payment-proof">
                {rule.imageLabel}
                {rule.imageRequired ? " *" : " (facultatif)"}
            </label>
            <input
                id="payment-proof"
                ref={inputRef}
                type="file"
                accept={ACCEPT_ATTRIBUTE}
                onChange={handleFile}
                required={rule.imageRequired}
            />
            <small>Images, PDF, Word ou Excel — 5 Mo maximum.</small>
            {fileError && <p className="admin-reservation-payment-error" role="alert">{fileError}</p>}
            {fileName && (
                <div>
                    {preview ? (
                        <img src={preview} alt="Aperçu du justificatif" style={{ maxWidth: 220, display: "block", marginTop: 8 }} />
                    ) : (
                        <p>📄 {fileName}</p>
                    )}
                    <button type="button" onClick={removeFile}>Retirer le fichier</button>
                </div>
            )}
        </>
    );
}