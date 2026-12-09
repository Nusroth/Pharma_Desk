package pharmacy.model;

/** The health problem a medicine is used for. */
public enum Category {
    HEADACHE, FEVER, ALLERGY, GASTRIC, COLD_COUGH, DIABETES, HEART, ANTIBIOTIC, VITAMIN;

    /** Name shown on screen. */
    public String label() {
        switch (this) {
            case HEADACHE:   return "Headache & Pain";
            case FEVER:      return "Fever";
            case ALLERGY:    return "Allergy";
            case GASTRIC:    return "Gastric";
            case COLD_COUGH: return "Cold & Cough";
            case DIABETES:   return "Diabetes";
            case HEART:      return "Heart & BP";
            case ANTIBIOTIC: return "Antibiotic";
            case VITAMIN:    return "Vitamin";
            default:         return name();
        }
    }

    /** These medicines must only be sold with a doctor's prescription. */
    public boolean needsPrescription() {
        switch (this) {
            case ANTIBIOTIC:
            case HEART:
            case DIABETES:
                return true;
            default:
                return false;
        }
    }

    @Override
    public String toString() {
        return label();
    }
}
