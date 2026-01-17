import java.sql.*;

public class InspectConstraints {
    public static void main(String[] args) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String[] tables = { "Order", "Payment", "Shipment" };
            for (String table : tables) {
                System.out.println("Schema for table: " + table);
                String sql = "SHOW CREATE TABLE `" + table + "`";
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    System.out.println(rs.getString(2));
                }
                System.out.println("-------------------");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
