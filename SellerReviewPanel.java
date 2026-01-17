import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class SellerReviewPanel extends JPanel {
    private User currentUser;
    private JTable reviewTable;
    private DefaultTableModel tableModel;

    public SellerReviewPanel(User user) {
        this.currentUser = user;

        setLayout(new BorderLayout(10, 10));
        setBackground(UIHelper.BACKGROUND_COLOR);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel("Customer Reviews"));

        // Table
        String[] columns = { "Product", "Customer", "Rating", "Comment", "Date" };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        reviewTable = new JTable(tableModel);
        UIHelper.decorateTable(reviewTable);

        // Adjust column widths
        reviewTable.getColumnModel().getColumn(0).setPreferredWidth(150);
        reviewTable.getColumnModel().getColumn(1).setPreferredWidth(120);
        reviewTable.getColumnModel().getColumn(2).setPreferredWidth(60);
        reviewTable.getColumnModel().getColumn(3).setPreferredWidth(300);
        reviewTable.getColumnModel().getColumn(4).setPreferredWidth(130);

        JScrollPane scrollPane = new JScrollPane(reviewTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UIHelper.BORDER_COLOR));

        // Stats panel
        JPanel statsPanel = UIHelper.createStyledPanel();
        statsPanel.setLayout(new FlowLayout(FlowLayout.LEFT, 20, 10));

        JLabel totalReviewsLabel = new JLabel();
        JLabel avgRatingLabel = new JLabel();

        totalReviewsLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        avgRatingLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));

        statsPanel.add(totalReviewsLabel);
        statsPanel.add(avgRatingLabel);

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttonPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        JButton refreshButton = UIHelper.createStyledButton("Refresh");
        refreshButton.addActionListener(e -> loadReviews(totalReviewsLabel, avgRatingLabel));

        buttonPanel.add(refreshButton);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(UIHelper.BACKGROUND_COLOR);
        bottomPanel.add(statsPanel, BorderLayout.NORTH);
        bottomPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(titlePanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        loadReviews(totalReviewsLabel, avgRatingLabel);
    }

    private void loadReviews(JLabel totalLabel, JLabel avgLabel) {
        tableModel.setRowCount(0);

        try (Connection conn = DatabaseConnection.getConnection()) {
            // 1. Get Stats via SQL
            String statsQuery = "SELECT COUNT(r.Review_ID) as review_count, COALESCE(AVG(r.Rating), 0) as avg_rating " +
                    "FROM Review r " +
                    "JOIN Order_Item oi ON r.OrderItem_ID = oi.OrderItem_ID " +
                    "JOIN Product p ON oi.Product_ID = p.Product_ID " +
                    "JOIN Catalog c ON p.Catalog_ID = c.Catalog_ID " +
                    "WHERE c.Seller_ID = ?";

            PreparedStatement statsStmt = conn.prepareStatement(statsQuery);
            statsStmt.setInt(1, currentUser.getUserId());
            ResultSet statsRs = statsStmt.executeQuery();

            if (statsRs.next()) {
                int count = statsRs.getInt("review_count");
                double avg = statsRs.getDouble("avg_rating");

                totalLabel.setText("Total Reviews: " + count);
                if (count > 0) {
                    avgLabel.setText(String.format("Average Rating: %.2f/5.0", avg));
                    avgLabel.setForeground(avg >= 4.0 ? UIHelper.SUCCESS_COLOR : UIHelper.WARNING_COLOR);
                } else {
                    avgLabel.setText("Average Rating: N/A");
                    avgLabel.setForeground(UIHelper.TEXT_COLOR); // Reset color if no reviews
                }
            }

            // 2. Load Reviews for Table
            String query = "SELECT r.Rating, r.Comment, r.ReviewDate, p.Name as ProductName, u.Name as CustomerName " +
                    "FROM Review r " +
                    "JOIN Order_Item oi ON r.OrderItem_ID = oi.OrderItem_ID " +
                    "JOIN Product p ON oi.Product_ID = p.Product_ID " +
                    "JOIN Catalog c ON p.Catalog_ID = c.Catalog_ID " +
                    "JOIN Customer cust ON r.Customer_ID = cust.Customer_ID " +
                    "JOIN Users u ON cust.Customer_ID = u.User_ID " +
                    "WHERE c.Seller_ID = ? " +
                    "ORDER BY r.ReviewDate DESC";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getString("ProductName"));
                row.add(rs.getString("CustomerName"));

                int rating = rs.getInt("Rating");
                row.add("★".repeat(rating) + " (" + rating + "/5)");

                row.add(rs.getString("Comment"));
                row.add(rs.getTimestamp("ReviewDate"));
                tableModel.addRow(row);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error loading reviews: " + e.getMessage());
        }
    }
}
