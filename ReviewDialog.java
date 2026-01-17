import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class ReviewDialog extends JDialog {
    private User currentUser;
    private int orderId;
    private JComboBox<String> productComboBox;
    private JComboBox<Integer> ratingComboBox;
    private JTextArea commentArea;

    public ReviewDialog(JFrame parent, User user, int orderId) {
        super(parent, "Leave Review", true);
        this.currentUser = user;
        this.orderId = orderId;

        setSize(500, 450);
        setLocationRelativeTo(parent);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBackground(UIHelper.BACKGROUND_COLOR);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel();
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel("Leave a Review"));

        // Form panel
        JPanel formPanel = UIHelper.createStyledPanel();
        formPanel.setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Product selection
        gbc.gridx = 0;
        gbc.gridy = 0;
        formPanel.add(UIHelper.createSubtitleLabel("Select Product:"), gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 2;
        productComboBox = new JComboBox<>();
        productComboBox.setPreferredSize(new Dimension(400, 30));
        formPanel.add(productComboBox, gbc);

        // Rating
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 1;
        formPanel.add(UIHelper.createSubtitleLabel("Rating:"), gbc);

        gbc.gridx = 1;
        gbc.gridy = 2;
        ratingComboBox = new JComboBox<>(new Integer[] { 1, 2, 3, 4, 5 });
        ratingComboBox.setSelectedItem(5);
        ratingComboBox.setPreferredSize(new Dimension(100, 30));
        formPanel.add(ratingComboBox, gbc);

        JLabel ratingHint = new JLabel("(1 = Poor, 5 = Excellent)");
        ratingHint.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        ratingHint.setForeground(Color.GRAY);
        gbc.gridx = 1;
        gbc.gridy = 3;
        formPanel.add(ratingHint, gbc);

        // Comment
        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.gridwidth = 2;
        formPanel.add(UIHelper.createSubtitleLabel("Comments:"), gbc);

        gbc.gridy = 5;
        commentArea = UIHelper.createStyledTextArea();
        commentArea.setRows(6);
        JScrollPane scrollPane = new JScrollPane(commentArea);
        scrollPane.setPreferredSize(new Dimension(400, 120));
        formPanel.add(scrollPane, gbc);

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttonPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        JButton submitButton = UIHelper.createSuccessButton("Submit Review");
        submitButton.addActionListener(e -> submitReview());

        JButton cancelButton = UIHelper.createDangerButton("Cancel");
        cancelButton.addActionListener(e -> dispose());

        buttonPanel.add(submitButton);
        buttonPanel.add(cancelButton);

        mainPanel.add(titlePanel, BorderLayout.NORTH);
        mainPanel.add(formPanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);

        loadProducts();
    }

    private void loadProducts() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            // Get products from order that don't have reviews yet
            String query = "SELECT oi.OrderItem_ID, p.Name " +
                    "FROM Order_Item oi " +
                    "JOIN Product p ON oi.Product_ID = p.Product_ID " +
                    "LEFT JOIN Review r ON oi.OrderItem_ID = r.OrderItem_ID " +
                    "WHERE oi.Order_ID = ? AND r.Review_ID IS NULL";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, orderId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                String item = String.format("[ID: %d] %s",
                        rs.getInt("OrderItem_ID"),
                        rs.getString("Name"));
                productComboBox.addItem(item);
            }

            if (productComboBox.getItemCount() == 0) {
                UIHelper.showError(this, "All products in this order have been reviewed!");
                dispose();
            }

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error loading products: " + e.getMessage());
        }
    }

    private void submitReview() {
        if (productComboBox.getSelectedItem() == null) {
            UIHelper.showError(this, "Please select a product!");
            return;
        }

        String selectedItem = (String) productComboBox.getSelectedItem();
        int orderItemId = extractOrderItemId(selectedItem);
        int rating = (Integer) ratingComboBox.getSelectedItem();
        String comment = commentArea.getText().trim();

        if (comment.isEmpty()) {
            UIHelper.showError(this, "Please provide a comment!");
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "INSERT INTO Review (OrderItem_ID, Customer_ID, Rating, Comment) VALUES (?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, orderItemId);
            stmt.setInt(2, currentUser.getUserId());
            stmt.setInt(3, rating);
            stmt.setString(4, comment);

            stmt.executeUpdate();

            UIHelper.showSuccess(this, "Review submitted successfully!");
            dispose();

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error submitting review: " + e.getMessage());
        }
    }

    private int extractOrderItemId(String item) {
        // Extract from format: "[ID: 123] Product Name"
        int startIndex = item.indexOf("[ID: ") + 5;
        int endIndex = item.indexOf("]");
        return Integer.parseInt(item.substring(startIndex, endIndex));
    }
}
