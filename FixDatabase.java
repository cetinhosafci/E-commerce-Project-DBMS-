import java.sql.Connection;
import java.sql.Statement;
import java.sql.SQLException;

public class FixDatabase {
    public static void main(String[] args) {
        System.out.println("Starting Database Fix...");

        try (Connection conn = DatabaseConnection.getConnection();
                Statement stmt = conn.createStatement()) {

            if (conn == null) {
                System.out.println("Failed to connect to database!");
                return;
            }

            // 1. Temporarily relax constraints by changing to VARCHAR
            System.out.println("Step 1: Relaxing constraints (ENUM -> VARCHAR)...");
            stmt.executeUpdate("ALTER TABLE `Order` MODIFY COLUMN Status VARCHAR(50)");
            stmt.executeUpdate("ALTER TABLE Shipment MODIFY COLUMN Status VARCHAR(50)");
            stmt.executeUpdate("ALTER TABLE Payment MODIFY COLUMN Status VARCHAR(50)");
            stmt.executeUpdate("ALTER TABLE Payment MODIFY COLUMN Payment_Method VARCHAR(50)");

            // 2. Sync existing data to Proper Case
            System.out.println("Step 2: Normalizing data to Proper Case...");

            // Shipment
            stmt.executeUpdate("UPDATE Shipment SET Status = 'Preparing' WHERE Status IN ('preparing', 'Preparing')");
            stmt.executeUpdate("UPDATE Shipment SET Status = 'Shipped' WHERE Status IN ('shipped', 'Shipped')");
            stmt.executeUpdate(
                    "UPDATE Shipment SET Status = 'In Transit' WHERE Status IN ('in_transit', 'in transit', 'In Transit')");
            stmt.executeUpdate("UPDATE Shipment SET Status = 'Delivered' WHERE Status IN ('delivered', 'Delivered')");
            stmt.executeUpdate("UPDATE Shipment SET Status = 'Returned' WHERE Status IN ('returned', 'Returned')");

            // Order
            stmt.executeUpdate("UPDATE `Order` SET Status = 'Pending' WHERE Status IN ('pending', 'Pending')");
            stmt.executeUpdate("UPDATE `Order` SET Status = 'Confirmed' WHERE Status IN ('confirmed', 'Confirmed')");
            stmt.executeUpdate("UPDATE `Order` SET Status = 'Processing' WHERE Status IN ('processing', 'Processing')");
            stmt.executeUpdate("UPDATE `Order` SET Status = 'Shipped' WHERE Status IN ('shipped', 'Shipped')");
            stmt.executeUpdate("UPDATE `Order` SET Status = 'Delivered' WHERE Status IN ('delivered', 'Delivered')");
            stmt.executeUpdate("UPDATE `Order` SET Status = 'Cancelled' WHERE Status IN ('cancelled', 'Cancelled')");

            // Payment
            stmt.executeUpdate("UPDATE Payment SET Status = 'Pending' WHERE Status IN ('pending', 'Pending')");
            stmt.executeUpdate("UPDATE Payment SET Status = 'Completed' WHERE Status IN ('completed', 'Completed')");
            stmt.executeUpdate("UPDATE Payment SET Payment_Method = 'Cash' WHERE Payment_Method IN ('cash', 'Cash')");
            stmt.executeUpdate(
                    "UPDATE Payment SET Payment_Method = 'Credit Card' WHERE Payment_Method IN ('credit_card', 'Credit Card')");

            // 3. Restore strict ENUM definitions
            System.out.println("Step 3: Restoring constraints (VARCHAR -> ENUM)...");

            stmt.executeUpdate(
                    "ALTER TABLE `Order` MODIFY COLUMN Status ENUM('Pending','Confirmed','Processing','Shipped','Delivered','Cancelled','Returned') DEFAULT 'Pending'");
            stmt.executeUpdate(
                    "ALTER TABLE Shipment MODIFY COLUMN Status ENUM('Preparing','Shipped','In Transit','Delivered','Returned') DEFAULT 'Preparing'");
            stmt.executeUpdate(
                    "ALTER TABLE Payment MODIFY COLUMN Payment_Method ENUM('Credit Card','Debit Card','Bank Transfer','Wallet','Cash')");
            stmt.executeUpdate(
                    "ALTER TABLE Payment MODIFY COLUMN Status ENUM('Pending','Completed','Failed','Refunded') DEFAULT 'Pending'");

            System.out.println("SUCCESS! Database fixed successfully.");
            System.out.println("PLEASE RESTART THE APPLICATION.");

        } catch (SQLException e) {
            e.printStackTrace();
            System.out.println("Error applying fix: " + e.getMessage());
        }
    }
}
