package ovh.devolaie.lms.database.enums;

import lombok.Getter;

@Getter
public enum UserRole {
    USER("ROLE_USER"),
    ADMIN("ROLE_ADMIN"),
    INSTRUCTOR("ROLE_INSTRUCTOR");

    private final String authority;

    UserRole(String authority) {
        this.authority = authority;
    }

    public static UserRole fromAuthority(String authority) {
        for (UserRole role : values()) {
            if (role.authority.equals(authority)) {
                return role;
            }
        }

        throw new IllegalArgumentException("Invalid role: " + authority);
    }
}
