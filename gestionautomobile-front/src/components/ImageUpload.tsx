import { useRef, useState } from "react";
import { type PickedImage, readImageFile } from "../utils/images";

interface Props {
    value: PickedImage | null;
    onChange: (image: PickedImage | null) => void;
}

export default function ImageUpload({ value, onChange }: Props) {
    const inputRef = useRef<HTMLInputElement>(null);
    const [error, setError] = useState<string | null>(null);

    const handleChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
        const file = e.target.files?.[0];
        if (!file) return;

        try {
            setError(null);
            onChange(await readImageFile(file));
        } catch (err) {
            setError((err as Error).message);
            onChange(null);
            if (inputRef.current) inputRef.current.value = "";
        }
    };

    const handleRemove = () => {
        onChange(null);
        setError(null);
        if (inputRef.current) inputRef.current.value = "";
    };

    return (
        <div>
            <label>Justificatif (image, facultatif)</label>
            <input ref={inputRef} type="file" accept="image/*" onChange={handleChange} />

            {error && <p style={{ color: "red" }}>{error}</p>}

            {value && (
                <div style={{ marginTop: 8 }}>
                    <img
                        src={`data:${value.imageType};base64,${value.imageBase64}`}
                        alt="Aperçu"
                        style={{ maxWidth: 200, maxHeight: 200, display: "block" }}
                    />
                    <button type="button" onClick={handleRemove}>Retirer l'image</button>
                </div>
            )}
        </div>
    );
}