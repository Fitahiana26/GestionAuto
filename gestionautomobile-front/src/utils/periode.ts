export type PeriodPreset = "today" | "week" | "month" | "year" | "custom";
export type Granularity = "jour" | "mois";

export interface DateRange {
    /** yyyy-MM-dd (inclus) */
    from: string;
    /** yyyy-MM-dd (inclus) */
    to: string;
}

export const PERIOD_OPTIONS: { value: PeriodPreset; label: string }[] = [
    { value: "today", label: "Aujourd’hui" },
    { value: "week", label: "Cette semaine" },
    { value: "month", label: "Ce mois" },
    { value: "year", label: "Cette année" },
    { value: "custom", label: "Période personnalisée" },
];

function toIso(date: Date): string {
    const y = date.getFullYear();
    const m = String(date.getMonth() + 1).padStart(2, "0");
    const d = String(date.getDate()).padStart(2, "0");
    return `${y}-${m}-${d}`;
}

/** Retourne la plage de dates, ou null si la période personnalisée est incomplète/invalide. */
export function getRange(
    preset: PeriodPreset,
    customFrom: string,
    customTo: string
): DateRange | null {
    const now = new Date();
    const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());

    switch (preset) {
        case "today":
            return { from: toIso(today), to: toIso(today) };

        case "week": {
            const offset = (today.getDay() + 6) % 7; // lundi = 0
            const monday = new Date(today);
            monday.setDate(today.getDate() - offset);
            const sunday = new Date(monday);
            sunday.setDate(monday.getDate() + 6);
            return { from: toIso(monday), to: toIso(sunday) };
        }

        case "month":
            return {
                from: toIso(new Date(today.getFullYear(), today.getMonth(), 1)),
                to: toIso(new Date(today.getFullYear(), today.getMonth() + 1, 0)),
            };

        case "year":
            return {
                from: toIso(new Date(today.getFullYear(), 0, 1)),
                to: toIso(new Date(today.getFullYear(), 11, 31)),
            };

        case "custom":
            if (!customFrom || !customTo || customFrom > customTo) {
                return null;
            }
            return { from: customFrom, to: customTo };
    }
}

/** Par jour jusqu’à ~2 mois, par mois au-delà. */
export function getGranularity(range: DateRange): Granularity {
    const days =
        (Date.parse(range.to) - Date.parse(range.from)) / 86_400_000 + 1;
    return days > 62 ? "mois" : "jour";
}

function formatDate(iso: string): string {
    const [y, m, d] = iso.split("-").map(Number);
    return new Intl.DateTimeFormat("fr-FR").format(new Date(y, m - 1, d));
}

export function getPeriodLabel(preset: PeriodPreset, range: DateRange | null): string {
    switch (preset) {
        case "today":
            return "aujourd’hui";
        case "week":
            return "cette semaine";
        case "month":
            return "ce mois";
        case "year":
            return "cette année";
        case "custom":
            return range
                ? `du ${formatDate(range.from)} au ${formatDate(range.to)}`
                : "sur la période choisie";
    }
}

/** Toutes les clés de regroupement de la plage (yyyy-MM ou yyyy-MM-dd), pour afficher aussi les périodes à zéro. */
export function buildBuckets(range: DateRange, granularity: Granularity): string[] {
    const keys: string[] = [];
    const [fy, fm, fd] = range.from.split("-").map(Number);
    const [ty, tm, td] = range.to.split("-").map(Number);

    if (granularity === "mois") {
        let y = fy;
        let m = fm;
        while (y < ty || (y === ty && m <= tm)) {
            keys.push(`${y}-${String(m).padStart(2, "0")}`);
            m += 1;
            if (m > 12) {
                m = 1;
                y += 1;
            }
        }
    } else {
        const cursor = new Date(fy, fm - 1, fd);
        const end = new Date(ty, tm - 1, td);
        while (cursor <= end) {
            keys.push(toIso(cursor));
            cursor.setDate(cursor.getDate() + 1);
        }
    }

    return keys;
}
