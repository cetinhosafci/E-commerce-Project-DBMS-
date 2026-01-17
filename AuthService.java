import java.sql.*;

public class AuthService {

    public static User login(String email, String password) throws SQLException {
        String query = "SELECT u.User_ID, u.RoleID, u.Name, u.Email, r.RoleName " +
                "FROM Users u " +
                "JOIN Roles r ON u.RoleID = r.RoleID " +
                "WHERE u.Email = ? AND u.Password = ?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, email);
            stmt.setString(2, password);

            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return new User(
                        rs.getInt("User_ID"),
                        rs.getInt("RoleID"),
                        rs.getString("Name"),
                        rs.getString("Email"),
                        rs.getString("RoleName"));
            }
        }
        return null;
    }

    public static boolean signupCustomer(String name, String email, String password) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        try {
            conn.setAutoCommit(false);

            // Insert into Users table
            String userQuery = "INSERT INTO Users (RoleID, Name, Email, Password) VALUES (3, ?, ?, ?)";
            PreparedStatement userStmt = conn.prepareStatement(userQuery, Statement.RETURN_GENERATED_KEYS);
            userStmt.setString(1, name);
            userStmt.setString(2, email);
            userStmt.setString(3, password);

            int rowsAffected = userStmt.executeUpdate();
            if (rowsAffected == 0) {
                conn.rollback();
                return false;
            }

            // Get generated User_ID
            ResultSet generatedKeys = userStmt.getGeneratedKeys();
            int userId;
            if (generatedKeys.next()) {
                userId = generatedKeys.getInt(1);
            } else {
                conn.rollback();
                return false;
            }

            // Insert into Customer table
            String customerQuery = "INSERT INTO Customer (Customer_ID) VALUES (?)";
            PreparedStatement customerStmt = conn.prepareStatement(customerQuery);
            customerStmt.setInt(1, userId);
            customerStmt.executeUpdate();

            // Initialize loyalty points
            String loyaltyQuery = "UPDATE Customer SET LoyaltyPoints = 0 WHERE Customer_ID = ?";
            PreparedStatement loyaltyStmt = conn.prepareStatement(loyaltyQuery);
            loyaltyStmt.setInt(1, userId);
            loyaltyStmt.executeUpdate();

            conn.commit();
            conn.setAutoCommit(true);
            return true;

        } catch (SQLException e) {
            conn.rollback();
            conn.setAutoCommit(true);
            throw e;
        }
    }

    public static boolean signupSeller(String name, String email, String password, String companyName)
            throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        try {
            conn.setAutoCommit(false);

            // Insert into Users table
            String userQuery = "INSERT INTO Users (RoleID, Name, Email, Password) VALUES (2, ?, ?, ?)";
            PreparedStatement userStmt = conn.prepareStatement(userQuery, Statement.RETURN_GENERATED_KEYS);
            userStmt.setString(1, name);
            userStmt.setString(2, email);
            userStmt.setString(3, password);

            int rowsAffected = userStmt.executeUpdate();
            if (rowsAffected == 0) {
                conn.rollback();
                return false;
            }

            // Get generated User_ID
            ResultSet generatedKeys = userStmt.getGeneratedKeys();
            int userId;
            if (generatedKeys.next()) {
                userId = generatedKeys.getInt(1);
            } else {
                conn.rollback();
                return false;
            }

            // Insert into Seller table
            String sellerQuery = "INSERT INTO Seller (Seller_ID, CompanyName) VALUES (?, ?)";
            PreparedStatement sellerStmt = conn.prepareStatement(sellerQuery);
            sellerStmt.setInt(1, userId);
            sellerStmt.setString(2, companyName);
            sellerStmt.executeUpdate();

            // Create catalog for seller
            String catalogQuery = "INSERT INTO Catalog (Seller_ID) VALUES (?)";
            PreparedStatement catalogStmt = conn.prepareStatement(catalogQuery);
            catalogStmt.setInt(1, userId);
            catalogStmt.executeUpdate();

            conn.commit();
            conn.setAutoCommit(true);
            return true;

        } catch (SQLException e) {
            conn.rollback();
            conn.setAutoCommit(true);
            throw e;
        }
    }

    public static boolean emailExists(String email) throws SQLException {
        String query = "SELECT COUNT(*) FROM Users WHERE Email = ?";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        }
        return false;
    }
}
