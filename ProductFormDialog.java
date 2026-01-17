import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class ProductFormDialog extends JDialog {
    private User currentUser;
    private Integer productId; // null for new product
    private JTextField nameField;
    private JTextArea descriptionArea;
    private JTextField priceField;
    private JTextField stockField;
    private JComboBox<String> categoryComboBox;

    public ProductFormDialog(Frame parent, User user, Integer productId) {
        super(parent, productId == null ? "Add Product" : "Edit Product", true);
        this.currentUser = user;
        this.productId = productId;

        setSize(500, 550);
        setLocationRelativeTo(parent);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBackground(UIHelper.BACKGROUND_COLOR);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel();
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel(productId == null ? "Add New Product" : "Edit Product"));

        // Form panel
        JPanel formPanel = UIHelper.createStyledPanel();
        formPanel.setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Name
        gbc.gridx = 0;
        gbc.gridy = 0;
        formPanel.add(UIHelper.createStyledLabel("Name:"), gbc);
        gbc.gridx = 1;
        nameField = UIHelper.createStyledTextField();
        formPanel.add(nameField, gbc);

        // Category
        gbc.gridx = 0;
        gbc.gridy = 1;
        formPanel.add(UIHelper.createStyledLabel("Category:"), gbc);
        gbc.gridx = 1;
        categoryComboBox = new JComboBox<>();
        categoryComboBox.setPreferredSize(new Dimension(250, 30));
        formPanel.add(categoryComboBox, gbc);

        // Price
        gbc.gridx = 0;
        gbc.gridy = 2;
        formPanel.add(UIHelper.createStyledLabel("Price:"), gbc);
        gbc.gridx = 1;
        priceField = UIHelper.createStyledTextField();
        formPanel.add(priceField, gbc);

        // Stock
        gbc.gridx = 0;
        gbc.gridy = 3;
        formPanel.add(UIHelper.createStyledLabel("Stock Quantity:"), gbc);
        gbc.gridx = 1;
        stockField = UIHelper.createStyledTextField();
        formPanel.add(stockField, gbc);

        // Description
        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.gridwidth = 2;
        formPanel.add(UIHelper.createStyledLabel("Description:"), gbc);

        gbc.gridy = 5;
        descriptionArea = UIHelper.createStyledTextArea();
        descriptionArea.setRows(6);
        JScrollPane scrollPane = new JScrollPane(descriptionArea);
        scrollPane.setPreferredSize(new Dimension(400, 120));
        formPanel.add(scrollPane, gbc);

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttonPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        JButton saveButton = UIHelper.createSuccessButton(productId == null ? "Add" : "Update");
        saveButton.addActionListener(e -> saveProduct());

        JButton cancelButton = UIHelper.createDangerButton("Cancel");
        cancelButton.addActionListener(e -> dispose());

        buttonPanel.add(saveButton);
        buttonPanel.add(cancelButton);

        mainPanel.add(titlePanel, BorderLayout.NORTH);
        mainPanel.add(formPanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);

        loadCategories();
        if (productId != null) {
            loadProductData();
        }
    }

    private void loadCategories() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT CategoryID, Name FROM Category ORDER BY Name";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            while (rs.next()) {
                String item = String.format("[ID:%d] %s", rs.getInt("CategoryID"), rs.getString("Name"));
                categoryComboBox.addItem(item);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadProductData() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT * FROM Product WHERE Product_ID = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, productId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                nameField.setText(rs.getString("Name"));
                descriptionArea.setText(rs.getString("Description"));
                priceField.setText(String.valueOf(rs.getDouble("Price")));
                stockField.setText(String.valueOf(rs.getInt("StockQuantity")));

                // Set category
                int categoryId = rs.getInt("CategoryID");
                for (int i = 0; i < categoryComboBox.getItemCount(); i++) {
                    String item = categoryComboBox.getItemAt(i);
                    if (item.startsWith("[ID:" + categoryId + "]")) {
                        categoryComboBox.setSelectedIndex(i);
                        break;
                    }
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void saveProduct() {
        String name = nameField.getText().trim();
        String description = descriptionArea.getText().trim();
        String priceStr = priceField.getText().trim();
        String stockStr = stockField.getText().trim();

        if (name.isEmpty() || priceStr.isEmpty() || stockStr.isEmpty()) {
            UIHelper.showError(this, "Please fill in all required fields!");
            return;
        }

        if (categoryComboBox.getSelectedItem() == null) {
            UIHelper.showError(this, "Please select a category!");
            return;
        }

        try {
            double price = Double.parseDouble(priceStr.replace(",", "."));
            int stock = Integer.parseInt(stockStr);

            if (price < 0 || stock < 0) {
                UIHelper.showError(this, "Price and stock must be non-negative!");
                return;
            }

            String categoryItem = (String) categoryComboBox.getSelectedItem();
            int categoryId = extractCategoryId(categoryItem);

            try (Connection conn = DatabaseConnection.getConnection()) {
                if (productId == null) {
                    // Add new product
                    // First get catalog ID for seller
                    String catalogQuery = "SELECT Catalog_ID FROM Catalog WHERE Seller_ID = ?";
                    PreparedStatement catalogStmt = conn.prepareStatement(catalogQuery);
                    catalogStmt.setInt(1, currentUser.getUserId());
                    ResultSet rs = catalogStmt.executeQuery();

                    if (!rs.next()) {
                        UIHelper.showError(this, "Catalog not found!");
                        return;
                    }

                    int catalogId = rs.getInt("Catalog_ID");

                    String query = "INSERT INTO Product (Catalog_ID, CategoryID, Name, Description, Price, StockQuantity) "
                            +
                            "VALUES (?, ?, ?, ?, ?, ?)";
                    PreparedStatement stmt = conn.prepareStatement(query);
                    stmt.setInt(1, catalogId);
                    stmt.setInt(2, categoryId);
                    stmt.setString(3, name);
                    stmt.setString(4, description);
                    stmt.setDouble(5, price);
                    stmt.setInt(6, stock);
                    stmt.executeUpdate();

                    UIHelper.showSuccess(this, "Product added successfully!");
                } else {
                    // Update existing product
                    String query = "UPDATE Product SET CategoryID = ?, Name = ?, Description = ?, Price = ?, StockQuantity = ? "
                            +
                            "WHERE Product_ID = ?";
                    PreparedStatement stmt = conn.prepareStatement(query);
                    stmt.setInt(1, categoryId);
                    stmt.setString(2, name);
                    stmt.setString(3, description);
                    stmt.setDouble(4, price);
                    stmt.setInt(5, stock);
                    stmt.setInt(6, productId);
                    stmt.executeUpdate();

                    UIHelper.showSuccess(this, "Product updated successfully!");
                }

                dispose();
            }

        } catch (NumberFormatException e) {
            UIHelper.showError(this, "Invalid price or stock quantity!");
        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error saving product: " + e.getMessage());
        }
    }

    private int extractCategoryId(String categoryItem) {
        // Extract from format: "[ID:123] Category Name"
        int startIndex = categoryItem.indexOf("[ID:") + 4;
        int endIndex = categoryItem.indexOf("]");
        return Integer.parseInt(categoryItem.substring(startIndex, endIndex));
    }
}
