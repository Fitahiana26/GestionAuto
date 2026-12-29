import { useEffect, useMemo, useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import {
    createSetting,
    deleteSetting,
    getSettings,
    updateSetting,
} from "../../services/settingsService";
import type {
    SettingsEndpoint,
    SettingsRecord,
} from "../../types/Settings";
import HeroSlidesSettings from "../../components/HeroSlidesSettings";
import { useAuth } from "../../hooks/useAuth";
import { getApiErrorMessage } from "../../utils/errors";
import "./SettingsPage.css";

type FieldConfig = {
    name: string;
    label: string;
    placeholder: string;
    required?: boolean;
};

type TabConfig = {
    label: string;
    endpoint: SettingsEndpoint;
    fields: FieldConfig[];
    titleField: string;
};

const TABS: TabConfig[] = [
    {
        label: "Marques",
        endpoint: "brands",
        titleField: "libelle",
        fields: [
            { name: "libelle", label: "Nom de la marque", placeholder: "Ex : Toyota", required: true },
        ],
    },
    {
        label: "Catégories",
        endpoint: "categories",
        titleField: "libelle",
        fields: [
            { name: "libelle", label: "Nom de la catégorie", placeholder: "Ex : SUV", required: true },
        ],
    },
    {
        label: "Types de carburant",
        endpoint: "fuel-types",
        titleField: "libelle",
        fields: [
            { name: "libelle", label: "Type de carburant", placeholder: "Ex : Diesel", required: true },
        ],
    },
    {
        label: "Catégories de paiement",
        endpoint: "payment-categories",
        titleField: "paymentCategory",
        fields: [
            { name: "paymentCategory", label: "Catégorie de paiement", placeholder: "Ex : Espèce", required: true },
        ],
    },
    {
        label: "Rôles",
        endpoint: "roles",
        titleField: "libelle",
        fields: [
            { name: "libelle", label: "Nom du rôle", placeholder: "Ex : ADMIN", required: true },
        ],
    },
    {
        label: "Statuts",
        endpoint: "statuses",
        titleField: "libelle",
        fields: [
            { name: "libelle", label: "Nom du statut", placeholder: "Ex : Disponible", required: true },
        ],
    },
    {
        label: "Types de mouvement",
        endpoint: "movement-types",
        titleField: "movementType",
        fields: [
            { name: "movementType", label: "Type de mouvement", placeholder: "Ex : ENTREE", required: true },
        ],
    },
    {
        label: "Catégories de dépenses",
        endpoint: "expense-categories",
        titleField: "nameCategory",
        fields: [
            { name: "nameCategory", label: "Nom de la catégorie", placeholder: "Ex : Transport", required: true },
            { name: "noticed", label: "Description", placeholder: "Description facultative" },
        ],
    },
    {
        label: "Mouvements de réservation",
        endpoint: "mouvement-reservations",
        titleField: "typeMvt",
        fields: [
            { name: "typeMvt", label: "Type de mouvement", placeholder: "Ex : CONFIRMATION", required: true },
        ],
    },
];

export default function SettingsPage() {
    const [activeTab, setActiveTab] = useState(0);
    const [showHero, setShowHero] = useState(false);
    const [items, setItems] = useState<SettingsRecord[]>([]);
    const [search, setSearch] = useState("");
    const [formValues, setFormValues] = useState<Record<string, string>>({});
    const [editingId, setEditingId] = useState<string | null>(null);
    const [loading, setLoading] = useState(true);
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");
    const [reloadKey, setReloadKey] = useState(0);

    const currentTab = TABS[activeTab];
    const { user, role, can } = useAuth();
    // Les rôles portent les accès : seul le Super Administrateur peut y toucher.
    const editable = currentTab.endpoint !== "roles" || role === "SUPER_ADMIN";
    const canCreate = editable && can("PARAMETRES_CREER");
    const canUpdate = editable && can("PARAMETRES_MODIFIER");
    const canDelete = editable && can("PARAMETRES_SUPPRIMER");

    useEffect(() => {
        let ignore = false;

        getSettings<SettingsRecord>(currentTab.endpoint)
            .then((data) => {
                if (ignore) return;
                setItems(data);
                setError("");
            })
            .catch((err) => {
                if (ignore) return;
                setItems([]);
                setError(getApiErrorMessage(err, "Impossible de charger les paramètres."));
            })
            .finally(() => {
                if (!ignore) setLoading(false);
            });

        return () => {
            ignore = true;
        };
    }, [currentTab.endpoint, reloadKey]);

    const filteredItems = useMemo(() => {
        const value = search.trim().toLowerCase();

        if (!value) return items;

        return items.filter((item) =>
            Object.values(item).some((field) =>
                String(field ?? "").toLowerCase().includes(value)
            )
        );
    }, [items, search]);

    function reloadItems() {
        setReloadKey((key) => key + 1);
    }

    function resetForm() {
        setFormValues({});
        setEditingId(null);
    }

    function startEdit(item: SettingsRecord) {
        const values: Record<string, string> = {};

        currentTab.fields.forEach((field) => {
            const value = (item as unknown as Record<string, unknown>)[field.name];
            values[field.name] = value == null ? "" : String(value);
        });

        setFormValues(values);
        setEditingId(item.id);
        setError("");
        setSuccess("");
        window.scrollTo({ top: 0, behavior: "smooth" });
    }

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        setSubmitting(true);
        setError("");
        setSuccess("");

        const payload: Record<string, string | null> = {};

        currentTab.fields.forEach((field) => {
            const value = formValues[field.name]?.trim() ?? "";
            payload[field.name] = value || null;
        });

        try {
            if (editingId) {
                await updateSetting(currentTab.endpoint, editingId, payload);
                setSuccess("Le paramètre a été modifié avec succès.");
            } else {
                await createSetting(currentTab.endpoint, payload);
                setSuccess("Le paramètre a été ajouté avec succès.");
            }

            resetForm();
            reloadItems();
        } catch (err) {
            setError(getApiErrorMessage(err, "Une erreur est survenue."));
        } finally {
            setSubmitting(false);
        }
    }

    async function handleDelete(item: SettingsRecord) {
        const name = String(
            (item as unknown as Record<string, unknown>)[currentTab.titleField] ?? ""
        );

        const confirmed = window.confirm(
            `Voulez-vous vraiment supprimer "${name}" ?`
        );

        if (!confirmed) return;

        setError("");
        setSuccess("");

        try {
            await deleteSetting(currentTab.endpoint, item.id);
            setSuccess("Le paramètre a été supprimé avec succès.");
            reloadItems();

            if (editingId === item.id) {
                resetForm();
            }
        } catch (err) {
            setError(
                getApiErrorMessage(
                    err,
                    "Impossible de supprimer ce paramètre. Il est peut-être déjà utilisé."
                )
            );
        }
    }

    function changeTab(index: number) {
        setShowHero(false);
        if (index === activeTab) return;

        setActiveTab(index);
        setItems([]);
        setLoading(true);
        setSearch("");
        setError("");
        setSuccess("");
        resetForm();
    }

    return (
        <div className="settings-page">
            <div className="settings-header">
                <div>
                    <h1>Paramètres</h1>
                    <p>Gérez les données de référence et les images d’accueil.</p>
                </div>

                {!showHero && <div className="settings-total">
                    <span>{items.length}</span>
                    <small>Éléments</small>
                </div>}
            </div>

            {role === "SUPER_ADMIN" && user && (
                <section className="settings-form-card settings-header">
                    <div className="settings-field">
                        <strong>Compte Super Administrateur</strong>
                        <span>{user.email}</span>
                    </div>
                    <Link to={`/admin/utilisateurs/${encodeURIComponent(user.id)}`}>
                        Modifier l’email ou le mot de passe
                    </Link>
                </section>
            )}

            <div className="settings-tabs">
                <button type="button" className={`settings-tab ${showHero ? "active" : ""}`} onClick={() => setShowHero(true)}>
                    Images d’accueil
                </button>
                {TABS.map((tab, index) => (
                    <button
                        key={tab.endpoint}
                        type="button"
                        className={`settings-tab ${!showHero && activeTab === index ? "active" : ""}`}
                        onClick={() => changeTab(index)}
                    >
                        {tab.label}
                    </button>
                ))}
            </div>

            {showHero && <HeroSlidesSettings />}
            {!showHero && error && <div className="settings-alert settings-alert--error">{error}</div>}
            {!showHero && success && <div className="settings-alert settings-alert--success">{success}</div>}

            {!showHero && <div className="settings-layout">
                {(editingId || canCreate) && <section className="settings-form-card">
                    <div className="settings-card-heading">
                        <h2>{editingId ? "Modifier un élément" : "Ajouter un élément"}</h2>
                        <p>{currentTab.label}</p>
                    </div>

                    <form onSubmit={handleSubmit}>
                        {currentTab.fields.map((field) => (
                            <div className="settings-field" key={field.name}>
                                <label htmlFor={`setting-${field.name}`}>{field.label}</label>
                                <input
                                    id={`setting-${field.name}`}
                                    type="text"
                                    placeholder={field.placeholder}
                                    value={formValues[field.name] ?? ""}
                                    required={field.required}
                                    onChange={(event) =>
                                        setFormValues((previous) => ({
                                            ...previous,
                                            [field.name]: event.target.value,
                                        }))
                                    }
                                />
                            </div>
                        ))}

                        <div className="settings-form-actions">
                            <button type="submit" disabled={submitting}>
                                {submitting
                                    ? "Enregistrement..."
                                    : editingId
                                        ? "Enregistrer les modifications"
                                        : "Ajouter"}
                            </button>

                            {editingId && (
                                <button type="button" className="settings-cancel-btn" onClick={resetForm}>
                                    Annuler
                                </button>
                            )}
                        </div>
                    </form>
                </section>}

                <section className="settings-list-card">
                    <div className="settings-card-heading settings-list-heading">
                        <div>
                            <h2>{currentTab.label}</h2>
                            <p>{filteredItems.length} élément(s) trouvé(s)</p>
                        </div>

                        <input
                            className="settings-search"
                            type="search"
                            placeholder="Rechercher..."
                            value={search}
                            onChange={(event) => setSearch(event.target.value)}
                        />
                    </div>

                    {loading ? (
                        <div className="settings-empty">Chargement des données...</div>
                    ) : filteredItems.length === 0 ? (
                        <div className="settings-empty">Aucun élément trouvé.</div>
                    ) : (
                        <div className="settings-table-wrapper">
                            <table className="settings-table">
                                <thead>
                                    <tr>
                                        <th>Nom</th>
                                        {currentTab.endpoint === "expense-categories" && <th>Description</th>}
                                        <th>Actions</th>
                                    </tr>
                                </thead>

                                <tbody>
                                    {filteredItems.map((item) => {
                                        const record = item as unknown as Record<string, unknown>;

                                        return (
                                            <tr key={item.id}>
                                                <td>{String(record[currentTab.titleField] ?? "—")}</td>

                                                {currentTab.endpoint === "expense-categories" && (
                                                    <td>{String(record.noticed ?? "—")}</td>
                                                )}

                                                <td>
                                                    <div className="settings-actions">
                                                        {canUpdate && <button type="button" onClick={() => startEdit(item)}>
                                                            Modifier
                                                        </button>}
                                                        {canDelete && <button
                                                            type="button"
                                                            className="settings-delete-btn"
                                                            onClick={() => void handleDelete(item)}
                                                        >
                                                            Supprimer
                                                        </button>}
                                                    </div>
                                                </td>
                                            </tr>
                                        );
                                    })}
                                </tbody>
                            </table>
                        </div>
                    )}
                </section>
            </div>}
        </div>
    );
}