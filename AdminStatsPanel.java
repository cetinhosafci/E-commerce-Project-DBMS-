import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class AdminStatsPanel extends JPanel {

    public AdminStatsPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UIHelper.BACKGROUND_COLOR);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel("System Statistics"));

        // Stats panel
        JPanel statsPanel = new JPanel();
        statsPanel.setLayout(new BoxLayout(statsPanel, BoxLayout.Y_AXIS));
        statsPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        // Total Sales
        JPanel salesPanel = createStatPanel("Total Sales", getTotalSales());
        statsPanel.add(salesPanel);
        statsPanel.add(Box.createRigidArea(new Dimension(0, 15)));

        // Top-Selling Categories
        JPanel categoriesPanel = createStatPanel("Top-Selling Categories", getTopCategories());
        statsPanel.add(categoriesPanel);
        statsPanel.add(Box.createRigidArea(new Dimension(0, 15)));

        // Top Sellers
        JPanel sellersPanel = createStatPanel("Top Sellers by Revenue", getTopSellers());
        statsPanel.add(sellersPanel);
        statsPanel.add(Box.createRigidArea(new Dimension(0, 15)));

        // Most Popular Items
        JPanel itemsPanel = createStatPanel("Most Popular Items", getMostPopularItems());
        statsPanel.add(itemsPanel);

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

    private String getTotalSales() {
        StringBuilder result = new StringBuilder();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT SUM(Amount) as total_sales, COUNT(*) as total_orders, " +
                    "AVG(Amount) as avg_order " +
                    "FROM Payment WHERE Status = 'completed'";

            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            if (rs.next()) {
                double totalSales = rs.getDouble("total_sales");
                int totalOrders = rs.getInt("total_orders");
                double avgOrder = rs.getDouble("avg_order");

                result.append("Overall System Performance:\n\n");
                result.append(String.format(java.util.Locale.US, "Total Revenue: $%.2f\n", totalSales));
                result.append(String.format(java.util.Locale.US, "Total Completed Orders: %d\n", totalOrders));
                result.append(String.format(java.util.Locale.US, "Average Order Value: $%.2f\n", avgOrder));
            } else {
                result.append("No sales data available.");
            }

        } catch (SQLException e) {
            e.printStackTrace();
            result.append("Error loading data: ").append(e.getMessage());
        }

        return result.toString();
    }

    private String getTopCategories() {
        StringBuilder result = new StringBuilder();
        result.append(String.format("%-30s %15s %15s\n", "Category", "Units Sold", "Revenue"));
        result.append("-".repeat(65)).append("\n");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT c.Name, SUM(oi.Quantity) as total_sold, " +
                    "SUM(oi.Quantity * oi.Price) as revenue " +
                    "FROM Order_Item oi " +
                    "JOIN Product p ON oi.Product_ID = p.Product_ID " +
                    "JOIN Category c ON p.CategoryID = c.CategoryID " +
                    "GROUP BY c.CategoryID " +
                    "ORDER BY total_sold DESC " +
                    "LIMIT 10";

            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            if (!rs.isBeforeFirst()) {
                result.append("No category data available.");
            } else {
                while (rs.next()) {
                    result.append(String.format(java.util.Locale.US, "%-30s %15d $%14.2f\n",
                            rs.getString("Name"),
                            rs.getInt("total_sold"),
                            rs.getDouble("revenue")));
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            result.append("Error loading data: ").append(e.getMessage());
        }

        return result.toString();
    }

    private String getTopSellers() {
        StringBuilder result = new StringBuilder();
        result.append(String.format("%-30s %15s %15s\n", "Company Name", "Orders", "Total Revenue"));
        result.append("-".repeat(65)).append("\n");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT s.CompanyName, COUNT(DISTINCT o.Order_ID) as order_count, " +
                    "SUM(p.Amount) as revenue " +
                    "FROM Payment p " +
                    "JOIN `Order` o ON p.Order_ID = o.Order_ID " +
                    "JOIN Seller s ON o.Seller_ID = s.Seller_ID " +
                    "WHERE p.Status = 'completed' " +
                    "GROUP BY s.Seller_ID " +
                    "ORDER BY revenue DESC " +
                    "LIMIT 10";

            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            if (!rs.isBeforeFirst()) {
                result.append("No seller data available.");
            } else {
                while (rs.next()) {
                    result.append(String.format(java.util.Locale.US, "%-30s %15d $%14.2f\n",
                            rs.getString("CompanyName"),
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

    private String getMostPopularItems() {
        StringBuilder result = new StringBuilder();
        result.append(String.format("%-35s %12s %15s\n", "Product Name", "Times Sold", "Revenue"));
        result.append("-".repeat(65)).append("\n");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT p.Name, SUM(oi.Quantity) as times_ordered, " +
                    "SUM(oi.Quantity * oi.Price) as revenue " +
                    "FROM Order_Item oi " +
                    "JOIN Product p ON oi.Product_ID = p.Product_ID " +
                    "GROUP BY p.Product_ID " +
                    "ORDER BY times_ordered DESC " +
                    "LIMIT 15";

            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            if (!rs.isBeforeFirst()) {
                result.append("No product data available.");
            } else {
                while (rs.next()) {
                    result.append(String.format(java.util.Locale.US, "%-35s %12d $%14.2f\n",
                            rs.getString("Name"),
                            rs.getInt("times_ordered"),
                            rs.getDouble("revenue")));
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            result.append("Error loading data: ").append(e.getMessage());
        }

        return result.toString();
    }
}
