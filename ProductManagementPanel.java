import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class ProductManagementPanel extends JPanel {
    private User currentUser;
    private JTable productTable;
    private DefaultTableModel tableModel;

    public ProductManagementPanel(User user) {
        this.currentUser = user;

        setLayout(new BorderLayout(10, 10));
        setBackground(UIHelper.BACKGROUND_COLOR);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel("My Products"));

        // Table
        String[] columns = { "Product ID", "Name", "Category", "Price", "Stock", "Description" };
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
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttonPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        JButton addButton = UIHelper.createSuccessButton("Add Product");
        addButton.addActionListener(e -> addProduct());

        JButton editButton = UIHelper.createStyledButton("Edit Product");
        editButton.addActionListener(e -> editProduct());

        JButton deleteButton = UIHelper.createDangerButton("Delete Product");
        deleteButton.addActionListener(e -> deleteProduct());

        JButton restockButton = UIHelper.createStyledButton("Restock");
        restockButton.addActionListener(e -> restockProduct());

        JButton refreshButton = UIHelper.createStyledButton("Refresh");
        refreshButton.addActionListener(e -> loadProducts());

        buttonPanel.add(refreshButton);
        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(restockButton);
        buttonPanel.add(deleteButton);

        add(titlePanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        loadProducts();
    }

    private void loadProducts() {
        tableModel.setRowCount(0);

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT p.*, c.Name as CategoryName " +
                    "FROM Product p " +
                    "JOIN Category c ON p.CategoryID = c.CategoryID " +
                    "JOIN Catalog cat ON p.Catalog_ID = cat.Catalog_ID " +
                    "WHERE cat.Seller_ID = ? " +
                    "ORDER BY p.Name";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("Product_ID"));
                row.add(rs.getString("Name"));
                row.add(rs.getString("CategoryName"));
                row.add(String.format("$%.2f", rs.getDouble("Price")));
                row.add(rs.getInt("StockQuantity"));
                row.add(rs.getString("Description"));
                tableModel.addRow(row);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error loading products: " + e.getMessage());
        }
    }

    private void addProduct() {
        ProductFormDialog dialog = new ProductFormDialog((Frame) SwingUtilities.getWindowAncestor(this),
                currentUser, null);
        dialog.setVisible(true);
        loadProducts();
    }

    private void editProduct() {
        int selectedRow = productTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select a product!");
            return;
        }

        int productId = (int) tableModel.getValueAt(selectedRow, 0);
        ProductFormDialog dialog = new ProductFormDialog((Frame) SwingUtilities.getWindowAncestor(this),
                currentUser, productId);
        dialog.setVisible(true);
        loadProducts();
    }

    private void deleteProduct() {
        int selectedRow = productTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select a product!");
            return;
        }

        int productId = (int) tableModel.getValueAt(selectedRow, 0);
        String productName = (String) tableModel.getValueAt(selectedRow, 1);

        if (!UIHelper.showConfirm(this, "Are you sure you want to delete: " + productName + "?")) {
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "DELETE FROM Product WHERE Product_ID = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, productId);
            stmt.executeUpdate();

            UIHelper.showSuccess(this, "Product deleted successfully!");
            loadProducts();

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error deleting product: " + e.getMessage());
        }
    }

    private void restockProduct() {
        int selectedRow = productTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select a product!");
            return;
        }

        int productId = (int) tableModel.getValueAt(selectedRow, 0);
        String productName = (String) tableModel.getValueAt(selectedRow, 1);
        int currentStock = (int) tableModel.getValueAt(selectedRow, 4);

        String quantityStr = UIHelper.showInput(this,
                String.format("Restock %s\nCurrent Stock: %d\nEnter quantity to add:", productName, currentStock));

        if (quantityStr == null)
            return;

        try {
            int quantity = Integer.parseInt(quantityStr);
            if (quantity <= 0) {
                UIHelper.showError(this, "Quantity must be positive!");
                return;
            }

            try (Connection conn = DatabaseConnection.getConnection()) {
                String query = "UPDATE Product SET StockQuantity = StockQuantity + ? WHERE Product_ID = ?";
                PreparedStatement stmt = conn.prepareStatement(query);
                stmt.setInt(1, quantity);
                stmt.setInt(2, productId);
                stmt.executeUpdate();

                UIHelper.showSuccess(this,
                        String.format("Added %d units. New stock: %d", quantity, currentStock + quantity));
                loadProducts();
            }

        } catch (NumberFormatException e) {
            UIHelper.showError(this, "Invalid quantity!");
        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error restocking product: " + e.getMessage());
        }
    }
}
