/** Format conseillé : 2400 × 1000 px (minimum 1600 px de large). */
const MAX_WIDTH = 2400;
const MIN_WIDTH = 1600;

export interface PreparedImage {
  file: File;
  /** Aperçu en data: (la CSP du site n'autorise pas blob: pour les images). */
  preview: string;
  width: number;
  height: number;
  warning: string;
}

function readAsDataUrl(file: Blob): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result));
    reader.onerror = () => reject(reader.error ?? new Error("Lecture impossible."));
    reader.readAsDataURL(file);
  });
}

/** Réduit l'image à 2400 px de large et l'allège avant l'envoi. Rejette un fichier illisible. */
export async function prepareHeroImage(source: File): Promise<PreparedImage> {
  const bitmap = await createImageBitmap(source);
  const { width, height } = bitmap;
  const scale = Math.min(1, MAX_WIDTH / width);
  const canvas = document.createElement("canvas");
  canvas.width = Math.round(width * scale);
  canvas.height = Math.round(height * scale);
  canvas.getContext("2d")?.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
  bitmap.close();

  const blob = await new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, "image/webp", 0.88));
  const file = blob && (scale < 1 || blob.size < source.size)
    ? new File([blob], "accueil", { type: blob.type })
    : source;

  let warning = "";
  if (width < MIN_WIDTH) {
    warning = `Image petite (${width} px de large) : elle risque d'être floue sur grand écran. Visez 2400 px.`;
  } else if (width / height < 2) {
    warning = "Image trop haute : le haut et le bas seront coupés. Visez 2400 × 1000 px.";
  } else if (width / height > 2.9) {
    warning = "Image très allongée : les côtés seront coupés. Visez 2400 × 1000 px.";
  }
  return { file, preview: await readAsDataUrl(file), width, height, warning };
}
