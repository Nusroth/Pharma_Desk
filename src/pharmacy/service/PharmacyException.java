package pharmacy.service;

/** Thrown when an action is not allowed, e.g. wrong password or not enough stock. */
public class PharmacyException extends Exception {

    public PharmacyException(String message) {
        super(message);
    }
}
