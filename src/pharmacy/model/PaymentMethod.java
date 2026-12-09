package pharmacy.model;

/** How the customer pays. */
public enum PaymentMethod {
    CASH, BKASH, NAGAD, CARD;

    /** Text for the extra box the seller fills in. */
    public String referenceLabel() {
        switch (this) {
            case CASH:  return "Cash received (Tk):";
            case BKASH: return "bKash number:";
            case NAGAD: return "Nagad number:";
            case CARD:  return "Card last 4 digits:";
            default:    return "Reference:";
        }
    }

    @Override
    public String toString() {
        switch (this) {
            case BKASH: return "bKash";
            case NAGAD: return "Nagad";
            case CARD:  return "Card";
            default:    return "Cash";
        }
    }
}
