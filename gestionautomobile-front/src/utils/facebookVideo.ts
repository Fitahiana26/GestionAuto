/** Mêmes adresses que MediaService.isFacebookUrl côté backend. */
function isFacebookHost(host: string): boolean {
  return host === "facebook.com" || host.endsWith(".facebook.com") || host === "fb.watch";
}

/**
 * Le backend stocke le lien en Base64 : on le décode puis on n'accepte que
 * les liens https vers Facebook (jamais d'URL arbitraire dans une iframe).
 */
export function decodeMediaUrl(value: string | null): string | null {
  if (typeof value !== "string" || !value.trim()) return null;
  let decoded = value.trim();
  try {
    if (!/^https?:\/\//i.test(decoded)) {
      decoded = decoded
        .replace(/^data:[^,]*;base64,/i, "")
        .replace(/-/g, "+")
        .replace(/_/g, "/")
        .replace(/\s/g, "");
      while (decoded.length % 4) decoded += "=";
      const binary = atob(decoded);
      const bytes = Uint8Array.from(binary, (char) => char.charCodeAt(0));
      decoded = new TextDecoder("utf-8").decode(bytes).trim();
    }
    const url = new URL(decoded);
    if (url.protocol !== "https:" || !isFacebookHost(url.hostname.toLowerCase())) return null;
    return url.href;
  } catch {
    return null;
  }
}

/** Adresse du lecteur Facebook à placer dans une iframe. */
export function facebookEmbedUrl(url: string): string {
  return `https://www.facebook.com/plugins/video.php?${new URLSearchParams({ href: url, show_text: "false" })}`;
}

export function videoDateLabel(value: string | null): string {
  if (!value) return "Date non renseignée";
  const date = new Date(`${value}T00:00:00`);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString("fr-FR");
}
