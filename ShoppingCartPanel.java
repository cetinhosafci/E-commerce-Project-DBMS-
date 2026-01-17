import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class ShoppingCartPanel extends JPanel {
    private User currentUser;
    private JFrame parentFrame;
    private JTable cartTable;
    private DefaultTableModel tableModel;
    private JLabel totalLabel;
    private JComboBox<String> addressComboBox;
    private JComboBox<String> paymentMethodComboBox;
    private JCheckBox redeemPointsCheckBox;

    public ShoppingCartPanel(User user, JFrame parent) {
        this.currentUser = user;
        this.parentFrame = parent;

        setLayout(new BorderLayout(10, 10));
        setBackground(UIHelper.BACKGROUND_COLOR);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel("Shopping Cart"));

        // Table
        String[] columns = { "Product ID", "Product Name", "Quantity", "Unit Price", "Subtotal" };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        cartTable = new JTable(tableModel);
        UIHelper.decorateTable(cartTable);

        JScrollPane scrollPane = new JScrollPane(cartTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UIHelper.BORDER_COLOR));

        // Order details panel
        JPanel orderDetailsPanel = UIHelper.createStyledPanel();
        orderDetailsPanel.setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Address selection
        gbc.gridx = 0;
        gbc.gridy = 0;
        orderDetailsPanel.add(UIHelper.createSubtitleLabel("Delivery Address:"), gbc);
        gbc.gridx = 1;
        addressComboBox = new JComboBox<>();
        addressComboBox.setPreferredSize(new Dimension(300, 30));
        orderDetailsPanel.add(addressComboBox, gbc);

        gbc.gridx = 2;
        JButton addAddressButton = UIHelper.createStyledButton("+");
        addAddressButton.setPreferredSize(new Dimension(40, 30));
        addAddressButton.setToolTipText("Add New Address");
        addAddressButton.addActionListener(e -> addNewAddress());
        orderDetailsPanel.add(addAddressButton, gbc);

        // Loyalty points
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 2;
        redeemPointsCheckBox = new JCheckBox("Redeem Loyalty Points (100 pts = 10% discount)");
        redeemPointsCheckBox.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        redeemPointsCheckBox.setBackground(UIHelper.PANEL_COLOR);
        redeemPointsCheckBox.addActionListener(e -> updateTotal());
        orderDetailsPanel.add(redeemPointsCheckBox, gbc);

        // Payment Method
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 1;
        orderDetailsPanel.add(UIHelper.createSubtitleLabel("Payment Method:"), gbc);
        gbc.gridx = 1;
        String[] paymentMethods = { "Credit Card", "Debit Card", "Bank Transfer", "Wallet", "Cash" };
        paymentMethodComboBox = new JComboBox<>(paymentMethods);
        paymentMethodComboBox.setPreferredSize(new Dimension(300, 30));
        orderDetailsPanel.add(paymentMethodComboBox, gbc);

        // Total
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        totalLabel = new JLabel("Total: $0.00");
        totalLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        totalLabel.setForeground(UIHelper.PRIMARY_COLOR);
        orderDetailsPanel.add(totalLabel, gbc);

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        buttonPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        JButton removeButton = UIHelper.createDangerButton("Remove Item");
        removeButton.addActionListener(e -> removeItem());

        JButton placeOrderButton = UIHelper.createSuccessButton("Place Order");
        placeOrderButton.addActionListener(e -> placeOrder());

        JButton refreshButton = UIHelper.createStyledButton("Refresh");
        refreshButton.addActionListener(e -> loadCart());

        buttonPanel.add(refreshButton);
        buttonPanel.add(removeButton);
        buttonPanel.add(placeOrderButton);

        add(titlePanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout(10, 10));
        bottomPanel.setBackground(UIHelper.BACKGROUND_COLOR);
        bottomPanel.add(orderDetailsPanel, BorderLayout.NORTH);
        bottomPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(bottomPanel, BorderLayout.SOUTH);

        loadAddresses();
        loadCart();
    }

    private void loadAddresses() {
        addressComboBox.removeAllItems();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT Address_ID, Street, City, PostalCode, AddressType FROM Address WHERE User_ID = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                String addressStr = String.format("%s, %s %s (%s) [ID: %d]",
                        rs.getString("Street"),
                        rs.getString("City"),
                        rs.getString("PostalCode"),
                        rs.getString("AddressType"),
                        rs.getInt("Address_ID"));
                addressComboBox.addItem(addressStr);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadCart() {
        tableModel.setRowCount(0);

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Check for loyalty points eligibility
            int points = LoyaltyService.getPoints(currentUser.getUserId());
            redeemPointsCheckBox.setText(
                    String.format(java.util.Locale.US,
                            "Redeem Loyalty Points (%d pts available, need 100 for 10%% discount)", points));
            redeemPointsCheckBox.setEnabled(points >= 100);

            String query = "SELECT oi.OrderItem_ID, oi.Product_ID, p.Name, oi.Quantity, oi.Price " +
                    "FROM `Order` o " +
                    "JOIN Order_Item oi ON o.Order_ID = oi.Order_ID " +
                    "JOIN Product p ON oi.Product_ID = p.Product_ID " +
                    "WHERE o.Customer_ID = ? AND o.Status = 'pending'";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            ResultSet rs = stmt.executeQuery();

            double total = 0.0;

            while (rs.next()) {
                int productId = rs.getInt("Product_ID");
                String productName = rs.getString("Name");
                int quantity = rs.getInt("Quantity");
                double price = rs.getDouble("Price");
                double subtotal = quantity * price;
                total += subtotal;

                Vector<Object> row = new Vector<>();
                row.add(productId);
                row.add(productName);
                row.add(quantity);
                row.add(String.format(java.util.Locale.US, "$%.2f", price));
                row.add(String.format(java.util.Locale.US, "$%.2f", subtotal));
                tableModel.addRow(row);
            }

            updateTotal();

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error loading cart: " + e.getMessage());
        }
    }

    private void updateTotal() {
        double total = 0.0;
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            String subtotalStr = (String) tableModel.getValueAt(i, 4);
            double subtotal = Double.parseDouble(subtotalStr.substring(1).replace(",", ".")); // Remove $ and replace
                                                                                              // comma with dot
            total += subtotal;
        }

        double discount = 0.0;
        if (redeemPointsCheckBox.isSelected() && redeemPointsCheckBox.isEnabled()) {
            discount = total * 0.10;
            total -= discount;
        }

        if (discount > 0) {
            totalLabel.setText(String.format(java.util.Locale.US, "Total: $%.2f (Discount: -$%.2f)", total, discount));
        } else {
            totalLabel.setText(String.format(java.util.Locale.US, "Total: $%.2f", total));
        }
    }

    private void removeItem() {
        int selectedRow = cartTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select an item to remove!");
            return;
        }

        int productId = (int) tableModel.getValueAt(selectedRow, 0);

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "DELETE FROM Order_Item WHERE Order_ID IN " +
                    "(SELECT Order_ID FROM `Order` WHERE Customer_ID = ? AND Status = 'pending') " +
                    "AND Product_ID = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            stmt.setInt(2, productId);
            stmt.executeUpdate();

            UIHelper.showSuccess(this, "Item removed from cart!");
            loadCart();

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error removing item: " + e.getMessage());
        }
    }

    private void placeOrder() {
        if (tableModel.getRowCount() == 0) {
            UIHelper.showError(this, "Your cart is empty!");
            return;
        }

        if (addressComboBox.getSelectedItem() == null) {
            UIHelper.showError(this, "Please add an address first!");
            return;
        }

        if (!UIHelper.showConfirm(this, "Are you sure you want to place this order?")) {
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            // Get pending order ID
            String getOrderQuery = "SELECT Order_ID FROM `Order` WHERE Customer_ID = ? AND Status = 'Pending'";
            PreparedStatement getStmt = conn.prepareStatement(getOrderQuery);
            getStmt.setInt(1, currentUser.getUserId());
            ResultSet rs = getStmt.executeQuery();

            if (!rs.next()) {
                UIHelper.showError(this, "No pending order found!");
                conn.rollback();
                return;
            }

            int orderId = rs.getInt("Order_ID");

            // Extract address ID from combo box
            String selectedAddress = (String) addressComboBox.getSelectedItem();
            int addressId = extractAddressId(selectedAddress);

            // Calculate total from Database (SQL-based integrity)
            String totalQuery = "SELECT SUM(Quantity * Price) as TotalAmount FROM Order_Item WHERE Order_ID = ?";
            PreparedStatement totalStmt = conn.prepareStatement(totalQuery);
            totalStmt.setInt(1, orderId);
            ResultSet totalRs = totalStmt.executeQuery();

            double total = 0.0;
            if (totalRs.next()) {
                total = totalRs.getDouble("TotalAmount");
            }

            // Apply discount if redeeming points
            if (redeemPointsCheckBox.isSelected() && redeemPointsCheckBox.isEnabled()) {
                double discount = LoyaltyService.redeemPoints(currentUser.getUserId(), total);
                total -= discount;
            }

            // Update order address
            String updateOrderQuery = "UPDATE `Order` SET Shipping_Address_ID = ?, Status = 'Confirmed' WHERE Order_ID = ?";
            PreparedStatement updateStmt = conn.prepareStatement(updateOrderQuery);
            updateStmt.setInt(1, addressId);
            updateStmt.setInt(2, orderId);
            updateStmt.executeUpdate();

            // Get selected payment method and map to DB enum
            String selectedMethod = (String) paymentMethodComboBox.getSelectedItem();
            String dbMethod = "Credit Card"; // default
            if (selectedMethod != null) {
                switch (selectedMethod) {
                    case "Credit Card":
                        dbMethod = "Credit Card";
                        break;
                    case "Debit Card":
                        dbMethod = "Debit Card";
                        break;
                    case "Bank Transfer":
                        dbMethod = "Bank Transfer";
                        break;
                    case "Wallet":
                        dbMethod = "Wallet";
                        break;
                    case "Cash":
                        dbMethod = "Cash";
                        break;
                }
            }

            // Create payment record
            String paymentQuery = "INSERT INTO Payment (Order_ID, Amount, Payment_Method, Status) VALUES (?, ?, ?, 'Completed')";
            PreparedStatement paymentStmt = conn.prepareStatement(paymentQuery);
            paymentStmt.setInt(1, orderId);
            paymentStmt.setDouble(2, total);
            paymentStmt.setString(3, dbMethod);
            paymentStmt.executeUpdate();

            // Award loyalty points (1 point per 100 units)
            int pointsEarned = LoyaltyService.calculatePoints(total);
            if (pointsEarned > 0 && !redeemPointsCheckBox.isSelected()) {
                LoyaltyService.addPoints(currentUser.getUserId(), pointsEarned);
            }

            // Update product stock
            String stockQuery = "UPDATE Product p " +
                    "JOIN Order_Item oi ON p.Product_ID = oi.Product_ID " +
                    "SET p.StockQuantity = p.StockQuantity - oi.Quantity " +
                    "WHERE oi.Order_ID = ?";
            PreparedStatement stockStmt = conn.prepareStatement(stockQuery);
            stockStmt.setInt(1, orderId);
            stockStmt.executeUpdate();

            conn.commit();

            String message = String.format(java.util.Locale.US,
                    "Order placed successfully!\nOrder ID: %d\nTotal: $%.2f", orderId, total);
            if (pointsEarned > 0 && !redeemPointsCheckBox.isSelected()) {
                message += String.format(java.util.Locale.US, "\nYou earned %d loyalty points!", pointsEarned);
            }
            UIHelper.showSuccess(this, message);

            loadCart();

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error placing order: " + e.getMessage());
        }
    }

    private void addNewAddress() {
        JTextField streetField = new JTextField();
        JTextField cityField = new JTextField();
        JTextField zipField = new JTextField();
        String[] types = { "Home", "Work", "Office", "Dorm", "Other" };
        JComboBox<String> typeBox = new JComboBox<>(types);

        JPanel panel = new JPanel(new GridLayout(0, 1));
        panel.add(new JLabel("Street:"));
        panel.add(streetField);
        panel.add(new JLabel("City:"));
        panel.add(cityField);
        panel.add(new JLabel("Postal Code:"));
        panel.add(zipField);
        panel.add(new JLabel("Type:"));
        panel.add(typeBox);

        int result = JOptionPane.showConfirmDialog(null, panel, "Add New Address",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            String street = streetField.getText().trim();
            String city = cityField.getText().trim();
            String zip = zipField.getText().trim();
            String type = (String) typeBox.getSelectedItem();

            if (street.isEmpty() || city.isEmpty() || zip.isEmpty()) {
                UIHelper.showError(this, "All fields are required!");
                return;
            }

            try (Connection conn = DatabaseConnection.getConnection()) {
                String query = "INSERT INTO Address (User_ID, Street, City, PostalCode, AddressType) VALUES (?, ?, ?, ?, ?)";
                PreparedStatement stmt = conn.prepareStatement(query);
                stmt.setInt(1, currentUser.getUserId());
                stmt.setString(2, street);
                stmt.setString(3, city);
                stmt.setString(4, zip);
                stmt.setString(5, type);
                stmt.executeUpdate();

                UIHelper.showSuccess(this, "Address added successfully!");
                loadAddresses(); // Refresh list

            } catch (SQLException ex) {
                ex.printStackTrace();
                UIHelper.showError(this, "Error adding address: " + ex.getMessage());
            }
        }
    }

    private int extractAddressId(String addressString) {
        // Extract ID from format: "... [ID: 123]"
        int startIndex = addressString.lastIndexOf("[ID: ") + 5;
        int endIndex = addressString.lastIndexOf("]");
        return Integer.parseInt(addressString.substring(startIndex, endIndex));
    }
}
