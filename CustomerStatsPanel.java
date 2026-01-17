import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class CustomerStatsPanel extends JPanel {
    private User currentUser;

    public CustomerStatsPanel(User user) {
        this.currentUser = user;

        setLayout(new BorderLayout(10, 10));
        setBackground(UIHelper.BACKGROUND_COLOR);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel("My Statistics"));

        // Stats panel
        JPanel statsPanel = new JPanel();
        statsPanel.setLayout(new BoxLayout(statsPanel, BoxLayout.Y_AXIS));
        statsPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        // Monthly Purchase Amount
        JPanel monthlyPanel = createStatPanel("Monthly Purchase Amount", getMonthlyPurchases());
        statsPanel.add(monthlyPanel);
        statsPanel.add(Box.createRigidArea(new Dimension(0, 15)));

        // Most Purchased Category
        JPanel categoryPanel = createStatPanel("Most Purchased Product Category", getMostPurchasedCategory());
        statsPanel.add(categoryPanel);
        statsPanel.add(Box.createRigidArea(new Dimension(0, 15)));

        // Average Monthly Purchase
        JPanel avgPanel = createStatPanel("Average Monthly Purchase Amount", getAverageMonthlyPurchase());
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

    private String getMonthlyPurchases() {
        StringBuilder result = new StringBuilder();
        result.append(String.format("%-15s %-10s %15s\n", "Year-Month", "Orders", "Total Amount"));
        result.append("-".repeat(50)).append("\n");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT YEAR(o.OrderDate) as yr, MONTH(o.OrderDate) as mon, " +
                    "COUNT(DISTINCT o.Order_ID) as order_count, " +
                    "SUM(p.Amount) as total " +
                    "FROM `Order` o " +
                    "JOIN Payment p ON o.Order_ID = p.Order_ID " +
                    "WHERE o.Customer_ID = ? AND p.Status = 'completed' " +
                    "GROUP BY yr, mon " +
                    "ORDER BY yr DESC, mon DESC";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            ResultSet rs = stmt.executeQuery();

            if (!rs.isBeforeFirst()) {
                result.append("No purchase history available.");
            } else {
                while (rs.next()) {
                    String yearMonth = String.format("%d-%02d", rs.getInt("yr"), rs.getInt("mon"));
                    result.append(String.format(java.util.Locale.US, "%-15s %-10d $%14.2f\n",
                            yearMonth,
                            rs.getInt("order_count"),
                            rs.getDouble("total")));
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            result.append("Error loading data: ").append(e.getMessage());
        }

        return result.toString();
    }

    private String getMostPurchasedCategory() {
        StringBuilder result = new StringBuilder();
        result.append(String.format("%-30s %15s\n", "Category", "Times Purchased"));
        result.append("-".repeat(50)).append("\n");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT c.Name, COUNT(*) as purchases " +
                    "FROM Order_Item oi " +
                    "JOIN Product p ON oi.Product_ID = p.Product_ID " +
                    "JOIN Category c ON p.CategoryID = c.CategoryID " +
                    "JOIN `Order` o ON oi.Order_ID = o.Order_ID " +
                    "WHERE o.Customer_ID = ? " +
                    "GROUP BY c.CategoryID " +
                    "ORDER BY purchases DESC " +
                    "LIMIT 5";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            ResultSet rs = stmt.executeQuery();

            if (!rs.isBeforeFirst()) {
                result.append("No purchase history available.");
            } else {
                while (rs.next()) {
                    result.append(String.format("%-30s %15d\n",
                            rs.getString("Name"),
                            rs.getInt("purchases")));
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            result.append("Error loading data: ").append(e.getMessage());
        }

        return result.toString();
    }

    private String getAverageMonthlyPurchase() {
        StringBuilder result = new StringBuilder();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT AVG(monthly_total) as avg_monthly " +
                    "FROM ( " +
                    "    SELECT SUM(p.Amount) as monthly_total " +
                    "    FROM `Order` o " +
                    "    JOIN Payment p ON o.Order_ID = p.Order_ID " +
                    "    WHERE o.Customer_ID = ? AND p.Status = 'completed' " +
                    "    GROUP BY YEAR(o.OrderDate), MONTH(o.OrderDate) " +
                    ") as monthly_sums";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                double avgMonthly = rs.getDouble("avg_monthly");
                if (avgMonthly > 0) {
                    result.append("Based on your purchase history:\n\n");
                    result.append(
                            String.format(java.util.Locale.US, "Average Monthly Spending: $%.2f\n\n", avgMonthly));
                    result.append("This is calculated from all months where you made purchases.");
                } else {
                    result.append("No purchase history available yet.");
                }
            } else {
                result.append("No purchase history available yet.");
            }

        } catch (SQLException e) {
            e.printStackTrace();
            result.append("Error loading data: ").append(e.getMessage());
        }

        return result.toString();
    }
}
