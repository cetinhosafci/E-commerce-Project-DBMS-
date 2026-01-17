import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class SellerStatsPanel extends JPanel {
    private User currentUser;

    public SellerStatsPanel(User user) {
        this.currentUser = user;

        setLayout(new BorderLayout(10, 10));
        setBackground(UIHelper.BACKGROUND_COLOR);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel("Sales Statistics"));

        // Stats panel
        JPanel statsPanel = new JPanel();
        statsPanel.setLayout(new BoxLayout(statsPanel, BoxLayout.Y_AXIS));
        statsPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        // Monthly Revenue
        JPanel revenuePanel = createStatPanel("Total Revenue Per Month", getMonthlyRevenue());
        statsPanel.add(revenuePanel);
        statsPanel.add(Box.createRigidArea(new Dimension(0, 15)));

        // Best-Selling Products
        JPanel bestSellingPanel = createStatPanel("Best-Selling Products", getBestSellingProducts());
        statsPanel.add(bestSellingPanel);
        statsPanel.add(Box.createRigidArea(new Dimension(0, 15)));

        // Most Rated Products
        JPanel mostRatedPanel = createStatPanel("Most Rated Products", getMostRatedProducts());
        statsPanel.add(mostRatedPanel);
        statsPanel.add(Box.createRigidArea(new Dimension(0, 15)));

        // Average Order Value
        JPanel avgPanel = createStatPanel("Average Order Value", getAverageOrderValue());
        statsPanel.add(avgPanel);

        JScrollPane scrollPane = new JScrollPane(statsPanel);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(titlePanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
    }

    private JPanel createStatPanel(String title, String content) {
        JPanel panel = UIHelper.createStyledPanel();
        panel.setLayout(new BorderLayout(10, 10));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 250));

        JLabel titleLabel = UIHelper.createSubtitleLabel(title);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));

        JTextArea contentArea = new JTextArea(content);
        contentArea.setEditable(false);
        contentArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        contentArea.setBackground(UIHelper.BACKGROUND_COLOR);
        contentArea.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        JScrollPane scrollPane = new JScrollPane(contentArea);
        scrollPane.setBorder(BorderFactory.createLineBorder(UIHelper.BORDER_COLOR));
        scrollPane.setPreferredSize(new Dimension(0, 150));

        panel.add(titleLabel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private String getMonthlyRevenue() {
        StringBuilder result = new StringBuilder();
        result.append(String.format("%-15s %-10s %15s\n", "Year-Month", "Orders", "Revenue"));
        result.append("-".repeat(50)).append("\n");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT YEAR(o.OrderDate) as yr, MONTH(o.OrderDate) as mon, " +
                    "COUNT(DISTINCT o.Order_ID) as order_count, " +
                    "SUM(p.Amount) as revenue " +
                    "FROM `Order` o " +
                    "JOIN Payment p ON o.Order_ID = p.Order_ID " +
                    "WHERE o.Seller_ID = ? AND p.Status = 'completed' " +
                    "GROUP BY yr, mon " +
                    "ORDER BY yr DESC, mon DESC";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            ResultSet rs = stmt.executeQuery();

            if (!rs.isBeforeFirst()) {
                result.append("No sales data available.");
            } else {
                while (rs.next()) {
                    String yearMonth = String.format("%d-%02d", rs.getInt("yr"), rs.getInt("mon"));
                    result.append(String.format(java.util.Locale.US, "%-15s %-10d $%14.2f\n",
                            yearMonth,
                            rs.getInt("order_count"),
                            rs.getDouble("revenue")));
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            result.append("Error loading data: ").append(e.getMessage());
        }

        return result.toString();
    }

    private String getBestSellingProducts() {
        StringBuilder result = new StringBuilder();
        result.append(String.format("%-40s %15s\n", "Product Name", "Units Sold"));
        result.append("-".repeat(60)).append("\n");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT p.Name, SUM(oi.Quantity) as sold " +
                    "FROM Order_Item oi " +
                    "JOIN Product p ON oi.Product_ID = p.Product_ID " +
                    "JOIN `Order` o ON oi.Order_ID = o.Order_ID " +
                    "WHERE o.Seller_ID = ? " +
                    "GROUP BY p.Product_ID " +
                    "ORDER BY sold DESC " +
                    "LIMIT 10";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            ResultSet rs = stmt.executeQuery();

            if (!rs.isBeforeFirst()) {
                result.append("No sales data available.");
            } else {
                while (rs.next()) {
                    result.append(String.format("%-40s %15d\n",
                            rs.getString("Name"),
                            rs.getInt("sold")));
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            result.append("Error loading data: ").append(e.getMessage());
        }

        return result.toString();
    }

    private String getMostRatedProducts() {
        StringBuilder result = new StringBuilder();
        result.append(String.format("%-35s %10s %10s\n", "Product Name", "Reviews", "Avg Rating"));
        result.append("-".repeat(60)).append("\n");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT p.Name, COUNT(r.Review_ID) as review_count, " +
                    "COALESCE(AVG(r.Rating), 0) as avg_rating " +
                    "FROM Product p " +
                    "JOIN Catalog c ON p.Catalog_ID = c.Catalog_ID " +
                    "LEFT JOIN Order_Item oi ON p.Product_ID = oi.Product_ID " +
                    "LEFT JOIN Review r ON oi.OrderItem_ID = r.OrderItem_ID " +
                    "WHERE c.Seller_ID = ? " +
                    "GROUP BY p.Product_ID " +
                    "HAVING review_count > 0 " +
                    "ORDER BY review_count DESC " +
                    "LIMIT 10";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            ResultSet rs = stmt.executeQuery();

            if (!rs.isBeforeFirst()) {
                result.append("No reviews available yet.");
            } else {
                while (rs.next()) {
                    result.append(String.format(java.util.Locale.US, "%-35s %10d %10.2f/5.0\n",
                            rs.getString("Name"),
                            rs.getInt("review_count"),
                            rs.getDouble("avg_rating")));
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            result.append("Error loading data: ").append(e.getMessage());
        }

        return result.toString();
    }

    private String getAverageOrderValue() {
        StringBuilder result = new StringBuilder();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT AVG(p.Amount) as avg_order_value, " +
                    "COUNT(DISTINCT o.Order_ID) as total_orders, " +
                    "SUM(p.Amount) as total_revenue " +
                    "FROM `Order` o " +
                    "JOIN Payment p ON o.Order_ID = p.Order_ID " +
                    "WHERE o.Seller_ID = ? AND p.Status = 'completed'";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                double avgValue = rs.getDouble("avg_order_value");
                int totalOrders = rs.getInt("total_orders");
                double totalRevenue = rs.getDouble("total_revenue");

                if (totalOrders > 0) {
                    result.append("Sales Performance Summary:\n\n");
                    result.append(String.format(java.util.Locale.US, "Total Completed Orders: %d\n", totalOrders));
                    result.append(String.format(java.util.Locale.US, "Total Revenue: $%.2f\n", totalRevenue));
                    result.append(String.format(java.util.Locale.US, "Average Order Value: $%.2f\n\n", avgValue));
                    result.append("This represents the average amount customers spend per order.");
                } else {
                    result.append("No completed orders yet.");
                }
            } else {
                result.append("No sales data available yet.");
            }

        } catch (SQLException e) {
            e.printStackTrace();
            result.append("Error loading data: ").append(e.getMessage());
        }

        return result.toString();
    }
}
