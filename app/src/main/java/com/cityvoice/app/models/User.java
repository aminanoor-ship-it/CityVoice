package com.cityvoice.app.models;

/** A row of the Users table. The password hash never leaves the database layer. */
public class User {
    public static final String ROLE_CITIZEN = "citizen";
    public static final String ROLE_ADMIN = "admin";

    private long id;
    private String fullName;
    private String email;
    private String phone;
    private String role;

    public User(long id, String fullName, String email, String phone, String role) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.role = role;
    }

    public long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getRole() { return role; }
    public boolean isAdmin() { return ROLE_ADMIN.equals(role); }

    public String getFirstName() {
        return fullName.trim().split("\\s+")[0];
    }
}
