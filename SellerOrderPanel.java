import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class SellerOrderPanel extends JPanel {
    private User currentUser;
    private JTable orderTable;
    private DefaultTableModel tableModel;

    public SellerOrderPanel(User user) {
        this.currentUser = user;

        setLayout(new BorderLayout(10, 10));
        setBackground(UIHelper.BACKGROUND_COLOR);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel("Orders"));

        // Table
        String[] columns = { "Order ID", "Date", "Customer", "Status", "Items", "Total" };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        orderTable = new JTable(tableModel);
        UIHelper.decorateTable(orderTable);

        JScrollPane scrollPane = new JScrollPane(orderTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UIHelper.BORDER_COLOR));

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttonPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        JButton viewDetailsButton = UIHelper.createStyledButton("View Details");
        viewDetailsButton.addActionListener(e -> viewOrderDetails());

        JButton updateStatusButton = UIHelper.createSuccessButton("Update Status");
        updateStatusButton.addActionListener(e -> updateOrderStatus());

        JButton refreshButton = UIHelper.createStyledButton("Refresh");
        refreshButton.addActionListener(e -> loadOrders());

        buttonPanel.add(refreshButton);
        buttonPanel.add(viewDetailsButton);
        buttonPanel.add(updateStatusButton);

        add(titlePanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        loadOrders();
    }

    private void loadOrders() {
        tableModel.setRowCount(0);

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT o.Order_ID, o.OrderDate, o.Status, u.Name as CustomerName, " +
                    "COALESCE(p.Amount, 0) as Amount, COUNT(oi.OrderItem_ID) as ItemCount " +
                    "FROM `Order` o " +
                    "JOIN Customer c ON o.Customer_ID = c.Customer_ID " +
                    "JOIN Users u ON c.Customer_ID = u.User_ID " +
                    "LEFT JOIN Payment p ON o.Order_ID = p.Order_ID " +
                    "LEFT JOIN Order_Item oi ON o.Order_ID = oi.Order_ID " +
                    "WHERE o.Seller_ID = ? " +
                    "GROUP BY o.Order_ID " +
                    "ORDER BY o.OrderDate DESC";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("Order_ID"));
                row.add(rs.getTimestamp("OrderDate"));
                row.add(rs.getString("CustomerName"));
                row.add(rs.getString("Status"));
                row.add(rs.getInt("ItemCount") + " items");
                row.add(String.format("$%.2f", rs.getDouble("Amount")));
                tableModel.addRow(row);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error loading orders: " + e.getMessage());
        }
    }

    private void viewOrderDetails() {
        int selectedRow = orderTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select an order!");
            return;
        }

        int orderId = (int) tableModel.getValueAt(selectedRow, 0);

        StringBuilder details = new StringBuilder();
        details.append("Order Details\n");
        details.append("=".repeat(60)).append("\n\n");

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Order info
            String orderQuery = "SELECT o.*, u.Name as CustomerName, u.Email, a.Street, a.City, a.PostalCode " +
                    "FROM `Order` o " +
                    "JOIN Customer c ON o.Customer_ID = c.Customer_ID " +
                    "JOIN Users u ON c.Customer_ID = u.User_ID " +
                    "JOIN Address a ON o.Shipping_Address_ID = a.Address_ID " +
                    "WHERE o.Order_ID = ?";
            PreparedStatement stmt = conn.prepareStatement(orderQuery);
            stmt.setInt(1, orderId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                details.append("Order ID: ").append(rs.getInt("Order_ID")).append("\n");
                details.append("Date: ").append(rs.getTimestamp("OrderDate")).append("\n");
                details.append("Status: ").append(rs.getString("Status")).append("\n");
                details.append("Customer: ").append(rs.getString("CustomerName"));
                details.append(" (").append(rs.getString("Email")).append(")\n");
                details.append("Shipping Address: ").append(rs.getString("Street")).append(", ");
                details.append(rs.getString("City")).append(" ").append(rs.getString("PostalCode")).append("\n\n");
            }

            // Order items
            details.append("Items:\n");
            details.append("-".repeat(60)).append("\n");
            String itemsQuery = "SELECT p.Name, oi.Quantity, oi.Price, (oi.Quantity * oi.Price) as Subtotal " +
                    "FROM Order_Item oi " +
                    "JOIN Product p ON oi.Product_ID = p.Product_ID " +
                    "WHERE oi.Order_ID = ?";
            PreparedStatement itemsStmt = conn.prepareStatement(itemsQuery);
            itemsStmt.setInt(1, orderId);
            ResultSet itemsRs = itemsStmt.executeQuery();

            while (itemsRs.next()) {
                details.append(String.format("%-30s x%d @ $%.2f = $%.2f\n",
                        itemsRs.getString("Name"),
                        itemsRs.getInt("Quantity"),
                        itemsRs.getDouble("Price"),
                        itemsRs.getDouble("Subtotal")));
            }

        } catch (SQLException e) {
            e.printStackTrace();
            details.append("\nError loading order details.");
        }

        JTextArea textArea = new JTextArea(details.toString());
        textArea.setEditable(false);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(600, 400));

        JOptionPane.showMessageDialog(this, scrollPane, "Order Details", JOptionPane.INFORMATION_MESSAGE);
    }

    private void updateOrderStatus() {
        int selectedRow = orderTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select an order!");
            return;
        }

        int orderId = (int) tableModel.getValueAt(selectedRow, 0);
        String currentStatus = (String) tableModel.getValueAt(selectedRow, 3);

        String[] statuses = { "Pending", "Confirmed", "Processing", "Shipped", "Delivered", "Cancelled" };
        String newStatus = (String) JOptionPane.showInputDialog(this,
                "Current status: " + currentStatus + "\nSelect new status:",
                "Update Order Status",
                JOptionPane.PLAIN_MESSAGE,
                null,
                statuses,
                currentStatus);

        if (newStatus == null || newStatus.equals(currentStatus)) {
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            try {
                conn.setAutoCommit(false);

                // 1. Update Order status
                String query = "UPDATE `Order` SET Status = ? WHERE Order_ID = ?";
                PreparedStatement stmt = conn.prepareStatement(query);
                stmt.setString(1, newStatus);
                stmt.setInt(2, orderId);
                stmt.executeUpdate();

                // 2. Automate Shipment for Shipped/Delivered
                if (newStatus.equals("Shipped") || newStatus.equals("Delivered")) {
                    String checkQuery = "SELECT 1 FROM Shipment WHERE Order_ID = ?";
                    PreparedStatement checkStmt = conn.prepareStatement(checkQuery);
                    checkStmt.setInt(1, orderId);
                    ResultSet rs = checkStmt.executeQuery();

                    if (!rs.next()) {
                        // Create shipment record
                        // Find any admin ID (required by schema)
                        String adminQuery = "SELECT Admin_ID FROM Administrator LIMIT 1";
                        Statement adminStmt = conn.createStatement();
                        ResultSet adminRs = adminStmt.executeQuery(adminQuery);
                        int adminId = 1; // Fallback
                        if (adminRs.next()) {
                            adminId = adminRs.getInt("Admin_ID");
                        }

                        String trackingNumber = UIHelper.generateTrackingNumber(orderId);
                        String insertShipQuery = "INSERT INTO Shipment (Order_ID, Admin_ID, Status, TrackingNumber) VALUES (?, ?, ?, ?)";
                        PreparedStatement insertStmt = conn.prepareStatement(insertShipQuery);
                        insertStmt.setInt(1, orderId);
                        insertStmt.setInt(2, adminId);
                        insertStmt.setString(3, newStatus);
                        insertStmt.setString(4, trackingNumber);
                        insertStmt.executeUpdate();
                    }
                }

                conn.commit();
                UIHelper.showSuccess(this, "Order status updated and Shipment synced!");
                loadOrders();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error updating order status: " + e.getMessage());
        }
    }
}
