import java.sql.*;

public class LoyaltyService {

    // Calculate points: 1 point per 100 currency units
    public static int calculatePoints(double amount) {
        return (int) (amount / 100);
    }

    // Add points to customer account
    public static boolean addPoints(int customerId, int points) throws SQLException {
        String query = "UPDATE Customer SET LoyaltyPoints = LoyaltyPoints + ? WHERE Customer_ID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setInt(1, points);
            stmt.setInt(2, customerId);

            return stmt.executeUpdate() > 0;
        }
    }

    // Get current points for a customer
    public static int getPoints(int customerId) throws SQLException {
        String query = "SELECT LoyaltyPoints FROM Customer WHERE Customer_ID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setInt(1, customerId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt("LoyaltyPoints");
            }
        }
        return 0;
    }

    // Check if customer can redeem points (requires at least 100 points)
    public static boolean canRedeemPoints(int customerId) throws SQLException {
        return getPoints(customerId) >= 100;
    }

    // Redeem points for discount (100 points = 10% discount)
    // Returns the discount amount
    public static double redeemPoints(int customerId, double orderAmount) throws SQLException {
        int points = getPoints(customerId);
        if (points < 100) {
            return 0.0;
        }

        // Deduct 100 points
        String query = "UPDATE Customer SET LoyaltyPoints = LoyaltyPoints - 100 WHERE Customer_ID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setInt(1, customerId);
            stmt.executeUpdate();
        }

        // Return 10% discount
        return orderAmount * 0.10;
    }
}
