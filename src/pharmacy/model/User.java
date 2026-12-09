package pharmacy.model;

/** A person who can log in. The password is stored as a SHA-256 hash, never as plain text. */
public class User implements Identifiable<String> {

    private final String username;
    private final String passwordHash;
    private final Role role;

    public User(String username, String passwordHash, Role role) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public String toFileLine() {
        return username + "," + passwordHash + "," + role.name();
    }

    public static User fromFileLine(String line) {
        String[] p = line.split(",");
        return new User(p[0], p[1], Role.valueOf(p[2]));
    }

    @Override
    public String getId() { return username; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
}
