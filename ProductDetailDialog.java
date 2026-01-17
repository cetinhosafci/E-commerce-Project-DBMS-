import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class ProductDetailDialog extends JDialog {
    private int productId;

    public ProductDetailDialog(Frame parent, int productId) {
        super(parent, "Product Details", true);
        this.productId = productId;

        setSize(600, 700);
        setLocationRelativeTo(parent);
        setResizable(true);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBackground(UIHelper.BACKGROUND_COLOR);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Product info panel
        JPanel infoPanel = UIHelper.createStyledPanel();
        infoPanel.setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT p.*, c.Name as CategoryName, s.CompanyName " +
                    "FROM Product p " +
                    "JOIN Category c ON p.CategoryID = c.CategoryID " +
                    "JOIN Catalog cat ON p.Catalog_ID = cat.Catalog_ID " +
                    "JOIN Seller s ON cat.Seller_ID = s.Seller_ID " +
                    "WHERE p.Product_ID = ?";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, productId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                int row = 0;

                // Product Name
                gbc.gridx = 0;
                gbc.gridy = row;
                infoPanel.add(UIHelper.createSubtitleLabel("Product Name:"), gbc);
                gbc.gridx = 1;
                infoPanel.add(UIHelper.createStyledLabel(rs.getString("Name")), gbc);

                // Category
                row++;
                gbc.gridx = 0;
                gbc.gridy = row;
                infoPanel.add(UIHelper.createSubtitleLabel("Category:"), gbc);
                gbc.gridx = 1;
                infoPanel.add(UIHelper.createStyledLabel(rs.getString("CategoryName")), gbc);

                // Seller
                row++;
                gbc.gridx = 0;
                gbc.gridy = row;
                infoPanel.add(UIHelper.createSubtitleLabel("Seller:"), gbc);
                gbc.gridx = 1;
                infoPanel.add(UIHelper.createStyledLabel(rs.getString("CompanyName")), gbc);

                // Price
                row++;
                gbc.gridx = 0;
                gbc.gridy = row;
                infoPanel.add(UIHelper.createSubtitleLabel("Price:"), gbc);
                gbc.gridx = 1;
                JLabel priceLabel = UIHelper
                        .createStyledLabel(String.format(java.util.Locale.US, "$%.2f", rs.getDouble("Price")));
                priceLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
                priceLabel.setForeground(UIHelper.SUCCESS_COLOR);
                infoPanel.add(priceLabel, gbc);

                // Stock
                row++;
                gbc.gridx = 0;
                gbc.gridy = row;
                infoPanel.add(UIHelper.createSubtitleLabel("Stock:"), gbc);
                gbc.gridx = 1;
                infoPanel.add(UIHelper.createStyledLabel(String.valueOf(rs.getInt("StockQuantity"))), gbc);

                // Description
                row++;
                gbc.gridx = 0;
                gbc.gridy = row;
                gbc.anchor = GridBagConstraints.NORTHWEST;
                infoPanel.add(UIHelper.createSubtitleLabel("Description:"), gbc);
                gbc.gridx = 1;
                gbc.gridwidth = 2;
                JTextArea descArea = new JTextArea(rs.getString("Description"), 3, 30);
                descArea.setWrapStyleWord(true);
                descArea.setLineWrap(true);
                descArea.setEditable(false);
                descArea.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                descArea.setBackground(UIHelper.BACKGROUND_COLOR);
                infoPanel.add(descArea, gbc);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Reviews section
        JPanel reviewsPanel = UIHelper.createStyledPanel();
        reviewsPanel.setLayout(new BorderLayout());

        JLabel reviewsTitle = UIHelper.createSubtitleLabel("Customer Reviews");
        reviewsTitle.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        reviewsPanel.add(reviewsTitle, BorderLayout.NORTH);

        JTextArea reviewsArea = UIHelper.createStyledTextArea();
        reviewsArea.setEditable(false);
        reviewsArea.setRows(8);
        loadReviews(reviewsArea);

        JScrollPane reviewsScroll = new JScrollPane(reviewsArea);
        reviewsScroll.setPreferredSize(new Dimension(500, 200));
        reviewsScroll.setMinimumSize(new Dimension(500, 150)); // Ensure it doesn't collapse
        reviewsPanel.add(reviewsScroll, BorderLayout.CENTER);

        // Button
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(UIHelper.BACKGROUND_COLOR);
        JButton closeButton = UIHelper.createStyledButton("Close");
        closeButton.addActionListener(e -> dispose());
        buttonPanel.add(closeButton);

        mainPanel.add(infoPanel, BorderLayout.NORTH);
        mainPanel.add(reviewsPanel, BorderLayout.CENTER);

        // Wrap header/info/reviews in a main scroll pane
        JScrollPane mainScroll = new JScrollPane(mainPanel);
        mainScroll.setBorder(null);
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);

        // Content pane layout
        JPanel contentPane = new JPanel(new BorderLayout());
        contentPane.add(mainScroll, BorderLayout.CENTER);
        contentPane.add(buttonPanel, BorderLayout.SOUTH);

        setContentPane(contentPane);
    }

    private void loadReviews(JTextArea reviewsArea) {
        StringBuilder reviews = new StringBuilder();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT r.Rating, r.Comment, u.Name, r.ReviewDate " +
                    "FROM Review r " +
                    "JOIN Order_Item oi ON r.OrderItem_ID = oi.OrderItem_ID " +
                    "JOIN Customer c ON r.Customer_ID = c.Customer_ID " +
                    "JOIN Users u ON c.Customer_ID = u.User_ID " +
                    "WHERE oi.Product_ID = ? " +
                    "ORDER BY r.ReviewDate DESC";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, productId);
            ResultSet rs = stmt.executeQuery();

            // Calculate average rating
            String avgQuery = "SELECT AVG(r.Rating) as AvgRating, COUNT(*) as ReviewCount " +
                    "FROM Review r " +
                    "JOIN Order_Item oi ON r.OrderItem_ID = oi.OrderItem_ID " +
                    "WHERE oi.Product_ID = ?";
            PreparedStatement avgStmt = conn.prepareStatement(avgQuery);
            avgStmt.setInt(1, productId);
            ResultSet avgRs = avgStmt.executeQuery();

            if (avgRs.next()) {
                double avgRating = avgRs.getDouble("AvgRating");
                int reviewCount = avgRs.getInt("ReviewCount");
                reviews.append(String.format("Average Rating: %.1f/5.0 (%d reviews)\n", avgRating, reviewCount));
                reviews.append("=".repeat(50)).append("\n\n");
            }

            if (!rs.isBeforeFirst()) {
                reviews.append("No reviews yet.");
            } else {
                while (rs.next()) {
                    reviews.append("★".repeat(rs.getInt("Rating")));
                    reviews.append(" (").append(rs.getInt("Rating")).append("/5)\n");
                    reviews.append("By: ").append(rs.getString("Name")).append(" - ");
                    reviews.append(rs.getTimestamp("ReviewDate")).append("\n");
                    reviews.append(rs.getString("Comment")).append("\n");
                    reviews.append("-".repeat(50)).append("\n\n");
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            reviews.append("Error loading reviews.");
        }

        reviewsArea.setText(reviews.toString());
    }
}
