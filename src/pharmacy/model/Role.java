package pharmacy.model;

/** What a user is allowed to do. */
public enum Role {
    ADMIN, PHARMACIST;

    public boolean canEditMedicines() {
        switch (this) {
            case ADMIN:
                return true;
            case PHARMACIST:
                return false;
            default:
                return false;
        }
    }

    @Override
    public String toString() {
        return this == ADMIN ? "Admin" : "Pharmacist";
    }
}
