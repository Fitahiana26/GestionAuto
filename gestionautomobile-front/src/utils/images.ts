export const MAX_IMAGE_SIZE = 2 * 1024 * 1024; // 2 Mo

export interface PickedImage {
    imageBase64: string; // sans préfixe "data:..."
    imageType: string;   // ex. image/png
}

export function readImageFile(file: File): Promise<PickedImage> {
    return new Promise((resolve, reject) => {
        if (!file.type.startsWith("image/")) {
            reject(new Error("Fichier image uniquement (png, jpg, webp...)."));
            return;
        }
        if (file.size > MAX_IMAGE_SIZE) {
            reject(new Error("Image trop lourde (max 2 Mo)."));
            return;
        }

        const reader = new FileReader();
        reader.onload = () => {
            const result = reader.result as string; // "data:image/png;base64,AAAA..."
            resolve({ imageBase64: result.split(",")[1], imageType: file.type });
        };
        reader.onerror = () => reject(new Error("Lecture du fichier impossible."));
        reader.readAsDataURL(file);
    });
}