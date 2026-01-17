import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class ProductBrowserPanel extends JPanel {
    private User currentUser;
    private JTable productTable;
    private DefaultTableModel tableModel;
    private JComboBox<String> categoryFilter;
    private JComboBox<String> sellerFilter;

    public ProductBrowserPanel(User user) {
        this.currentUser = user;
        setLayout(new BorderLayout(10, 10));
        setBackground(UIHelper.BACKGROUND_COLOR);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel("Product Catalog"));

        // Filter panel
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        filterPanel.setBackground(UIHelper.PANEL_COLOR);
        filterPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIHelper.BORDER_COLOR),
                BorderFactory.createEmptyBorder(10, 15, 10, 15)));

        filterPanel.add(UIHelper.createStyledLabel("Category:"));
        categoryFilter = new JComboBox<>();
        categoryFilter.setPreferredSize(new Dimension(150, 30));
        filterPanel.add(categoryFilter);

        filterPanel.add(UIHelper.createStyledLabel("Seller:"));
        sellerFilter = new JComboBox<>();
        sellerFilter.setPreferredSize(new Dimension(150, 30));
        filterPanel.add(sellerFilter);

        JButton filterButton = UIHelper.createStyledButton("Apply Filter");
        filterButton.setPreferredSize(new Dimension(130, 30));
        filterButton.addActionListener(e -> loadProducts());
        filterPanel.add(filterButton);

        JButton resetButton = UIHelper.createSuccessButton("Reset");
        resetButton.setPreferredSize(new Dimension(100, 30));
        resetButton.addActionListener(e -> {
            categoryFilter.setSelectedIndex(0);
            sellerFilter.setSelectedIndex(0);
            loadProducts();
        });
        filterPanel.add(resetButton);

        // Table
        String[] columns = { "Product ID", "Name", "Category", "Seller", "Price", "Stock", "Description" };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        productTable = new JTable(tableModel);
        UIHelper.decorateTable(productTable);

        JScrollPane scrollPane = new JScrollPane(productTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UIHelper.BORDER_COLOR));

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        buttonPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        JButton viewDetailsButton = UIHelper.createStyledButton("View Details");
        viewDetailsButton.addActionListener(e -> viewProductDetails());

        JButton addToCartButton = UIHelper.createSuccessButton("Add to Cart");
        addToCartButton.addActionListener(e -> addToCart());

        buttonPanel.add(viewDetailsButton);
        buttonPanel.add(addToCartButton);

        add(titlePanel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.setBackground(UIHelper.BACKGROUND_COLOR);
        centerPanel.add(filterPanel, BorderLayout.NORTH);
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        centerPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(centerPanel, BorderLayout.CENTER);

        loadFilters();
        loadProducts();
    }

    private void loadFilters() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            // Load categories
            categoryFilter.addItem("All Categories");
            String categoryQuery = "SELECT Name FROM Category ORDER BY Name";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(categoryQuery);
            while (rs.next()) {
                categoryFilter.addItem(rs.getString("Name"));
            }

            // Load sellers
            sellerFilter.addItem("All Sellers");
            String sellerQuery = "SELECT DISTINCT CompanyName FROM Seller ORDER BY CompanyName";
            ResultSet rs2 = stmt.executeQuery(sellerQuery);
            while (rs2.next()) {
                sellerFilter.addItem(rs2.getString("CompanyName"));
            }

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error loading filters: " + e.getMessage());
        }
    }

    private void loadProducts() {
        tableModel.setRowCount(0);

        StringBuilder query = new StringBuilder(
                "SELECT p.Product_ID, p.Name, c.Name as CategoryName, s.CompanyName, " +
                        "p.Price, p.StockQuantity, p.Description " +
                        "FROM Product p " +
                        "JOIN Category c ON p.CategoryID = c.CategoryID " +
                        "JOIN Catalog cat ON p.Catalog_ID = cat.Catalog_ID " +
                        "JOIN Seller s ON cat.Seller_ID = s.Seller_ID " +
                        "WHERE p.StockQuantity > 0");

        Vector<Object> params = new Vector<>();

        // Apply category filter
        String selectedCategory = (String) categoryFilter.getSelectedItem();
        if (selectedCategory != null && !selectedCategory.equals("All Categories")) {
            query.append(" AND c.Name = ?");
            params.add(selectedCategory);
        }

        // Apply seller filter
        String selectedSeller = (String) sellerFilter.getSelectedItem();
        if (selectedSeller != null && !selectedSeller.equals("All Sellers")) {
            query.append(" AND s.CompanyName = ?");
            params.add(selectedSeller);
        }

        query.append(" ORDER BY p.Name");

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(query.toString())) {

            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }

            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("Product_ID"));
                row.add(rs.getString("Name"));
                row.add(rs.getString("CategoryName"));
                row.add(rs.getString("CompanyName"));
                row.add(String.format(java.util.Locale.US, "$%.2f", rs.getDouble("Price")));
                row.add(rs.getInt("StockQuantity"));
                row.add(rs.getString("Description"));
                tableModel.addRow(row);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error loading products: " + e.getMessage());
        }
    }

    private void viewProductDetails() {
        int selectedRow = productTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select a product!");
            return;
        }

        int productId = (int) tableModel.getValueAt(selectedRow, 0);
        ProductDetailDialog dialog = new ProductDetailDialog((Frame) SwingUtilities.getWindowAncestor(this), productId);
        dialog.setVisible(true);
    }

    private void addToCart() {
        int selectedRow = productTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select a product!");
            return;
        }

        int productId = (int) tableModel.getValueAt(selectedRow, 0);
        String productName = (String) tableModel.getValueAt(selectedRow, 1);

        String quantityStr = UIHelper.showInput(this, "Enter quantity for " + productName + ":");
        if (quantityStr == null)
            return;

        try {
            int quantity = Integer.parseInt(quantityStr);
            if (quantity <= 0) {
                UIHelper.showError(this, "Quantity must be positive!");
                return;
            }

            // Check stock
            int stock = (int) tableModel.getValueAt(selectedRow, 5);
            if (quantity > stock) {
                UIHelper.showError(this, "Not enough stock! Available: " + stock);
                return;
            }

            // Add to cart logic
            addProductToCart(productId, quantity);

        } catch (NumberFormatException e) {
            UIHelper.showError(this, "Invalid quantity!");
        }
    }

    private void addProductToCart(int productId, int quantity) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            // Check for existing pending order
            String checkOrderQuery = "SELECT Order_ID, Seller_ID FROM `Order` WHERE Customer_ID = ? AND Status = 'pending'";
            PreparedStatement checkStmt = conn.prepareStatement(checkOrderQuery);
            checkStmt.setInt(1, currentUser.getUserId());
            ResultSet rs = checkStmt.executeQuery();

            int orderId;
            int existingSellerId = -1;

            if (rs.next()) {
                orderId = rs.getInt("Order_ID");
                existingSellerId = rs.getInt("Seller_ID");
            } else {
                // Create new pending order - need to get seller and address
                int sellerId = getSellerIdForProduct(productId);
                int addressId = getDefaultAddressId();

                if (addressId == -1) {
                    UIHelper.showError(this, "Please add an address first!");
                    conn.rollback();
                    return;
                }

                String createOrderQuery = "INSERT INTO `Order` (Customer_ID, Seller_ID, Shipping_Address_ID, Status) VALUES (?, ?, ?, 'pending')";
                PreparedStatement createStmt = conn.prepareStatement(createOrderQuery, Statement.RETURN_GENERATED_KEYS);
                createStmt.setInt(1, currentUser.getUserId());
                createStmt.setInt(2, sellerId);
                createStmt.setInt(3, addressId);
                createStmt.executeUpdate();

                ResultSet generatedKeys = createStmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    orderId = generatedKeys.getInt(1);
                    existingSellerId = sellerId;
                } else {
                    conn.rollback();
                    UIHelper.showError(this, "Failed to create order!");
                    return;
                }
            }

            // Validate single seller constraint
            int newSellerId = getSellerIdForProduct(productId);
            if (newSellerId != existingSellerId) {
                // If the order is empty, we can change the seller instead of erroring
                if (isOrderEmpty(conn, orderId)) {
                    String updateSellerQuery = "UPDATE `Order` SET Seller_ID = ? WHERE Order_ID = ?";
                    try (PreparedStatement updateSellerStmt = conn.prepareStatement(updateSellerQuery)) {
                        updateSellerStmt.setInt(1, newSellerId);
                        updateSellerStmt.setInt(2, orderId);
                        updateSellerStmt.executeUpdate();
                    }
                } else {
                    UIHelper.showError(this,
                            "You can only add products from one seller per order!\nPlease complete your current order first.");
                    conn.rollback();
                    return;
                }
            }

            // Get product price
            double price = getProductPrice(productId);

            // Check if product already in order
            String checkItemQuery = "SELECT OrderItem_ID, Quantity FROM Order_Item WHERE Order_ID = ? AND Product_ID = ?";
            PreparedStatement checkItemStmt = conn.prepareStatement(checkItemQuery);
            checkItemStmt.setInt(1, orderId);
            checkItemStmt.setInt(2, productId);
            ResultSet itemRs = checkItemStmt.executeQuery();

            if (itemRs.next()) {
                // Update quantity
                int currentQty = itemRs.getInt("Quantity");
                String updateQuery = "UPDATE Order_Item SET Quantity = ? WHERE Order_ID = ? AND Product_ID = ?";
                PreparedStatement updateStmt = conn.prepareStatement(updateQuery);
                updateStmt.setInt(1, currentQty + quantity);
                updateStmt.setInt(2, orderId);
                updateStmt.setInt(3, productId);
                updateStmt.executeUpdate();
            } else {
                // Add new item
                String insertQuery = "INSERT INTO Order_Item (Order_ID, Product_ID, Quantity, Price) VALUES (?, ?, ?, ?)";
                PreparedStatement insertStmt = conn.prepareStatement(insertQuery);
                insertStmt.setInt(1, orderId);
                insertStmt.setInt(2, productId);
                insertStmt.setInt(3, quantity);
                insertStmt.setDouble(4, price);
                insertStmt.executeUpdate();
            }

            conn.commit();
            UIHelper.showSuccess(this, "Product added to cart successfully!");

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error adding to cart: " + e.getMessage());
        }
    }

    private boolean isOrderEmpty(Connection conn, int orderId) throws SQLException {
        String query = "SELECT COUNT(*) FROM Order_Item WHERE Order_ID = ?";
        try (PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, orderId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) == 0;
            }
        }
        return true;
    }

    private int getSellerIdForProduct(int productId) throws SQLException {
        String query = "SELECT cat.Seller_ID FROM Product p JOIN Catalog cat ON p.Catalog_ID = cat.Catalog_ID WHERE p.Product_ID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, productId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("Seller_ID");
            }
        }
        return -1;
    }

    private double getProductPrice(int productId) throws SQLException {
        String query = "SELECT Price FROM Product WHERE Product_ID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, productId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getDouble("Price");
            }
        }
        return 0.0;
    }

    private int getDefaultAddressId() throws SQLException {
        String query = "SELECT Address_ID FROM Address WHERE User_ID = ? LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, currentUser.getUserId());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("Address_ID");
            }
        }
        return -1;
    }
}
