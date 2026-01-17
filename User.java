public class User {
    private int userId;
    private int roleId;
    private String name;
    private String email;
    private String roleName;

    public User(int userId, int roleId, String name, String email, String roleName) {
        this.userId = userId;
        this.roleId = roleId;
        this.name = name;
        this.email = email;
        this.roleName = roleName;
    }

    public int getUserId() {
        return userId;
    }

    public int getRoleId() {
        return roleId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getRoleName() {
        return roleName;
    }

    public boolean isAdmin() {
        return roleId == 1;
    }

    public boolean isSeller() {
        return roleId == 2;
    }

    public boolean isCustomer() {
        return roleId == 3;
    }
}
