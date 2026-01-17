import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FixDeleteConstraints {
    public static void main(String[] args) {
        System.out.println("Starting Constraint Fixes...");

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            // 1. Identify constraints to drop
            // Format: Table -> RefTable -> NewConstraintType
            // We want to switch all the following to ON DELETE CASCADE

            String[][] targets = {
                    { "Order", "Customer",
                            "FOREIGN KEY (Customer_ID) REFERENCES Customer(Customer_ID) ON DELETE CASCADE" },
                    { "Order", "Seller", "FOREIGN KEY (Seller_ID) REFERENCES Seller(Seller_ID) ON DELETE CASCADE" },
                    { "Order", "Address",
                            "FOREIGN KEY (Shipping_Address_ID) REFERENCES Address(Address_ID) ON DELETE CASCADE" },
                    { "Payment", "Order", "FOREIGN KEY (Order_ID) REFERENCES `Order`(Order_ID) ON DELETE CASCADE" },
                    { "Shipment", "Order", "FOREIGN KEY (Order_ID) REFERENCES `Order`(Order_ID) ON DELETE CASCADE" },
                    { "Review", "Customer",
                            "FOREIGN KEY (Customer_ID) REFERENCES Customer(Customer_ID) ON DELETE CASCADE" },
                    { "Product", "Catalog",
                            "FOREIGN KEY (Catalog_ID) REFERENCES Catalog(Catalog_ID) ON DELETE CASCADE" },
                    { "Order_Item", "Product",
                            "FOREIGN KEY (Product_ID) REFERENCES Product(Product_ID) ON DELETE CASCADE" }
            };

            for (String[] target : targets) {
                String tableName = target[0];
                String refTable = target[1];
                String newDef = target[2];

                System.out.println("Processing " + tableName + " -> " + refTable);

                // Find existing constraint name
                String constraintName = null;
                String query = "SELECT CONSTRAINT_NAME FROM information_schema.KEY_COLUMN_USAGE " +
                        "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND REFERENCED_TABLE_NAME = ?";

                try (PreparedStatement stmt = conn.prepareStatement(query)) {
                    stmt.setString(1, tableName);
                    stmt.setString(2, refTable);
                    ResultSet rs = stmt.executeQuery();
                    if (rs.next()) {
                        constraintName = rs.getString(1);
                    }
                }

                // If not found in information_schema, try brute force assumption or skip?
                // The issue might be case sensitivity again. info_schema usually stores tables
                // in lowercase on Windows/MySQL config dependent.
                if (constraintName == null) {
                    try (PreparedStatement stmt = conn.prepareStatement(query)) {
                        stmt.setString(1, tableName.toLowerCase());
                        stmt.setString(2, refTable.toLowerCase()); // Try lowercase
                        ResultSet rs = stmt.executeQuery();
                        if (rs.next()) {
                            constraintName = rs.getString(1);
                        }
                    }
                }

                if (constraintName != null) {
                    System.out.println("  Found constraint: " + constraintName);

                    // Drop it
                    String dropSql = "ALTER TABLE `" + tableName + "` DROP FOREIGN KEY `" + constraintName + "`";
                    try (Statement stmt = conn.createStatement()) {
                        System.out.println("  Dropping: " + dropSql);
                        stmt.executeUpdate(dropSql);
                    }

                    // Add new
                    String addSql = "ALTER TABLE `" + tableName + "` ADD " + newDef;
                    try (Statement stmt = conn.createStatement()) {
                        System.out.println("  Adding: " + addSql);
                        stmt.executeUpdate(addSql);
                    }

                } else {
                    System.out.println(
                            "  WARNING: Could not find constraint for " + tableName + " referencing " + refTable);
                    // Fallback: Try to add it anyway? No, it might duplicate.
                    // But maybe the table name in DDL is `Order` (quoted).
                }
            }

            conn.commit();
            System.out.println("Constraint fixes applied successfully!");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
