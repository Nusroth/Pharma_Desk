package pharmacy.model;

/** State of a medicine on the shelf. */
public enum StockStatus {
    OK("In stock"),
    LOW("Low stock"),
    OUT("Out of stock"),
    EXPIRED("Expired");

    private final String label;

    StockStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
