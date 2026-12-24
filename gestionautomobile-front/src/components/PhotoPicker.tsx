import { type ChangeEvent, useEffect, useRef, useState } from "react";
import "./PhotoPicker.css";

interface Props {
    /** Fichiers actuellement choisis (le parent les garde dans son état). */
    files: File[];
    onChange: (files: File[]) => void;
    maxFiles?: number;
    maxSizeMb?: number;
    disabled?: boolean;
}

const ALLOWED_TYPES = ["image/jpeg", "image/png", "image/gif", "image/webp"];

/**
 * Aperçu d'un fichier local. L'adresse temporaire est créée dans l'effet,
 * placée directement dans l'<img> (aucun setState), puis libérée au nettoyage.
 */
function Thumb({ file }: { file: File }) {
    const imgRef = useRef<HTMLImageElement>(null);

    useEffect(() => {
        const url = URL.createObjectURL(file);
        if (imgRef.current) imgRef.current.src = url;
        return () => URL.revokeObjectURL(url);
    }, [file]);

    return <img ref={imgRef} alt={`Aperçu de ${file.name}`} />;
}

export default function PhotoPicker({
    files,
    onChange,
    maxFiles = 25,
    maxSizeMb = 20,
    disabled = false,
}: Props) {
    const inputRef = useRef<HTMLInputElement>(null);
    const [message, setMessage] = useState("");

    function handleSelect(event: ChangeEvent<HTMLInputElement>) {
        const selected = Array.from(event.target.files ?? []);
        event.target.value = ""; // permet de re-choisir le même fichier plus tard

        const problems: string[] = [];
        const accepted: File[] = [];

        for (const file of selected) {
            if (!ALLOWED_TYPES.includes(file.type)) {
                problems.push(`« ${file.name} » : format non accepté (JPG, PNG, GIF ou WEBP).`);
            } else if (file.size > maxSizeMb * 1024 * 1024) {
                problems.push(`« ${file.name} » : dépasse ${maxSizeMb} Mo.`);
            } else {
                accepted.push(file);
            }
        }

        const room = maxFiles - files.length;
        if (accepted.length > room) {
            problems.push(`Maximum ${maxFiles} photos : ${accepted.length - room} fichier(s) ignoré(s).`);
        }

        setMessage(problems.join(" "));
        if (accepted.length > 0 && room > 0) {
            onChange([...files, ...accepted.slice(0, room)]);
        }
    }

    function removeAt(index: number) {
        setMessage("");
        onChange(files.filter((_, i) => i !== index));
    }

    return (
        <div className="photo-picker">
            <input
                ref={inputRef}
                type="file"
                accept="image/jpeg,image/png,image/gif,image/webp"
                multiple
                hidden
                disabled={disabled}
                onChange={handleSelect}
            />
            <button
                type="button"
                className="photo-picker-add"
                disabled={disabled || files.length >= maxFiles}
                onClick={() => inputRef.current?.click()}
            >
                Choisir des photos
            </button>
            <span className="photo-picker-hint">
                {files.length} / {maxFiles} · JPG, PNG, GIF, WEBP · {maxSizeMb} Mo max par photo
            </span>

            {message && <p className="photo-picker-error" role="alert">{message}</p>}

            {files.length > 0 && (
                <ul className="photo-picker-list">
                    {files.map((file, index) => (
                        <li key={`${file.name}-${file.lastModified}-${index}`}>
                            <Thumb file={file} />
                            <button
                                type="button"
                                className="photo-picker-remove"
                                aria-label={`Retirer ${file.name}`}
                                disabled={disabled}
                                onClick={() => removeAt(index)}
                            >
                                ×
                            </button>
                        </li>
                    ))}
                </ul>
            )}
        </div>
    );
}
