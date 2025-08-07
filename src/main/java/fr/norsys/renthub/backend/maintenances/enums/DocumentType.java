package fr.norsys.renthub.backend.maintenances.enums;

public enum DocumentType {
    BON_COMMANDE("Purchase order"),
    FACTURE("Supplier invoice"),
    AVOIR("Credit note");

    private final String displayName;

    DocumentType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}