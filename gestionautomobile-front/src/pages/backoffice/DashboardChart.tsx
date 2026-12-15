import { useMemo } from "react";
import {
    Bar,
    BarChart,
    CartesianGrid,
    Legend,
    Line,
    LineChart,
    ResponsiveContainer,
    Tooltip,
    XAxis,
    YAxis,
} from "recharts";
import type { DashboardSeriesPoint } from "../../types/DashboardStats";
import { buildBuckets, type DateRange, type Granularity } from "../../utils/periode";

const COLORS = {
    sales: "#2563eb",
    revenue: "#2563eb",
    expenses: "#dc2626",
    grid: "#e5e7eb",
};

const amountFormatter = new Intl.NumberFormat("fr-FR", { maximumFractionDigits: 2 });
const compactFormatter = new Intl.NumberFormat("fr-FR", {
    notation: "compact",
    maximumFractionDigits: 1,
});

function formatBucket(key: string, granularity: Granularity): string {
    const [y, m, d] = key.split("-").map(Number);

    if (granularity === "mois") {
        return new Intl.DateTimeFormat("fr-FR", { month: "short", year: "2-digit" }).format(
            new Date(y, m - 1, 1)
        );
    }

    return new Intl.DateTimeFormat("fr-FR", { day: "2-digit", month: "short" }).format(
        new Date(y, m - 1, d)
    );
}

interface DashboardChartsProps {
    series: DashboardSeriesPoint[];
    range: DateRange;
    granularity: Granularity;
}

export default function DashboardCharts({ series, range, granularity }: DashboardChartsProps) {
    const data = useMemo(() => {
        const byKey = new Map(series.map((point) => [point.periode, point]));

        return buildBuckets(range, granularity).map((key) => {
            const point = byKey.get(key);
            return {
                key,
                label: formatBucket(key, granularity),
                nombreVentes: point?.nombreVentes ?? 0,
                chiffreAffaires: point?.chiffreAffaires ?? 0,
                depenses: point?.depenses ?? 0,
            };
        });
    }, [series, range, granularity]);

    const isEmpty = data.every(
        (row) => row.nombreVentes === 0 && row.chiffreAffaires === 0 && row.depenses === 0
    );

    const unit = granularity === "mois" ? "par mois" : "par jour";

    return (
        <section className="dashboard-panels" aria-label="Graphiques">
            <article className="dashboard-panel">
                <h2>Évolution des ventes</h2>
                <p className="dashboard-panel-sub">Nombre de ventes {unit}</p>

                {isEmpty ? (
                    <p className="dashboard-chart-empty">Aucune vente ni dépense sur cette période.</p>
                ) : (
                    <div className="dashboard-chart">
                        <ResponsiveContainer width="100%" height="100%">
                            <LineChart data={data} margin={{ top: 8, right: 12, bottom: 0, left: -12 }}>
                                <CartesianGrid stroke={COLORS.grid} strokeDasharray="3 3" vertical={false} />
                                <XAxis dataKey="label" tickLine={false} minTickGap={16} fontSize={12} />
                                <YAxis allowDecimals={false} tickLine={false} axisLine={false} fontSize={12} />
                                <Tooltip formatter={(value) => [Number(value), "Ventes"]} />
                                <Line
                                    type="monotone"
                                    dataKey="nombreVentes"
                                    name="Ventes"
                                    stroke={COLORS.sales}
                                    strokeWidth={2}
                                    dot={data.length <= 31}
                                    activeDot={{ r: 5 }}
                                />
                            </LineChart>
                        </ResponsiveContainer>
                    </div>
                )}
            </article>

            <article className="dashboard-panel">
                <h2>Recettes et dépenses</h2>
                <p className="dashboard-panel-sub">Comparaison {unit}, en Ar</p>

                {isEmpty ? (
                    <p className="dashboard-chart-empty">Aucune vente ni dépense sur cette période.</p>
                ) : (
                    <div className="dashboard-chart">
                        <ResponsiveContainer width="100%" height="100%">
                            <BarChart data={data} margin={{ top: 8, right: 12, bottom: 0, left: -4 }}>
                                <CartesianGrid stroke={COLORS.grid} strokeDasharray="3 3" vertical={false} />
                                <XAxis dataKey="label" tickLine={false} minTickGap={16} fontSize={12} />
                                <YAxis
                                    tickLine={false}
                                    axisLine={false}
                                    fontSize={12}
                                    tickFormatter={(value) => compactFormatter.format(Number(value))}
                                />
                                <Tooltip formatter={(value) => `${amountFormatter.format(Number(value))} Ar`} />
                                <Legend />
                                <Bar
                                    dataKey="chiffreAffaires"
                                    name="Recettes"
                                    fill={COLORS.revenue}
                                    radius={[3, 3, 0, 0]}
                                />
                                <Bar
                                    dataKey="depenses"
                                    name="Dépenses"
                                    fill={COLORS.expenses}
                                    radius={[3, 3, 0, 0]}
                                />
                            </BarChart>
                        </ResponsiveContainer>
                    </div>
                )}
            </article>
        </section>
    );
}
