import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class AdminOrderPanel extends JPanel {
    private User currentUser;
    private JTable orderTable;
    private DefaultTableModel tableModel;

    public AdminOrderPanel(User user) {
        this.currentUser = user;

        setLayout(new BorderLayout(10, 10));
        setBackground(UIHelper.BACKGROUND_COLOR);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel("System order Management"));

        // Table
        String[] columns = { "Order ID", "Date", "Customer", "Seller", "Total", "Status", "Payment Method",
                "Payment Status", "Tracking Number" };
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

        JButton updateStatusButton = UIHelper.createStyledButton("Update Order Status");
        updateStatusButton.addActionListener(e -> updateOrderStatus());

        JButton viewItemsButton = UIHelper.createStyledButton("View Item Details");
        viewItemsButton.addActionListener(e -> viewItemDetails());

        JButton refreshButton = UIHelper.createStyledButton("Refresh");
        refreshButton.addActionListener(e -> loadAllOrders());

        buttonPanel.add(refreshButton);
        buttonPanel.add(viewItemsButton);
        buttonPanel.add(updateStatusButton);

        add(titlePanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        loadAllOrders();
    }

    public void loadAllOrders() {
        tableModel.setRowCount(0);

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT o.Order_ID, o.OrderDate, u.Name as CustomerName, s.CompanyName as SellerName, " +
                    "p.Amount as TotalAmount, o.Status, p.Payment_Method, p.Status as PaymentStatus, sh.TrackingNumber "
                    +
                    "FROM `Order` o " +
                    "JOIN Users u ON o.Customer_ID = u.User_ID " +
                    "JOIN Seller s ON o.Seller_ID = s.Seller_ID " +
                    "LEFT JOIN Payment p ON o.Order_ID = p.Order_ID " +
                    "LEFT JOIN Shipment sh ON o.Order_ID = sh.Order_ID " +
                    "ORDER BY o.OrderDate DESC";

            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("Order_ID"));
                row.add(rs.getTimestamp("OrderDate"));
                row.add(rs.getString("CustomerName"));
                row.add(rs.getString("SellerName"));
                row.add(String.format(java.util.Locale.US, "$%.2f", rs.getDouble("TotalAmount")));
                row.add(rs.getString("Status"));
                row.add(rs.getString("Payment_Method") != null ? rs.getString("Payment_Method") : "N/A");
                row.add(rs.getString("PaymentStatus") != null ? rs.getString("PaymentStatus") : "N/A");
                row.add(rs.getString("TrackingNumber") != null ? rs.getString("TrackingNumber") : "Not Shipped");
                tableModel.addRow(row);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error loading system orders: " + e.getMessage());
        }
    }

    private void updateOrderStatus() {
        int selectedRow = orderTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select an order!");
            return;
        }

        int orderId = (int) tableModel.getValueAt(selectedRow, 0);
        String currentStatus = (String) tableModel.getValueAt(selectedRow, 5);

        String[] statuses = { "Pending", "Confirmed", "Processing", "Shipped", "Delivered", "Cancelled" };
        String newStatus = (String) JOptionPane.showInputDialog(this,
                "Order #" + orderId + " - Current status: " + currentStatus + "\nSelect new status:",
                "Update Order Status",
                JOptionPane.PLAIN_MESSAGE,
                null,
                statuses,
                currentStatus);

        if (newStatus == null || newStatus.equals(currentStatus)) {
            return;
        }

        String trackingNumber = null;
        if (newStatus.equals("Shipped")) {
            // Check if shipment already exists
            try (Connection conn = DatabaseConnection.getConnection()) {
                String checkQuery = "SELECT 1 FROM Shipment WHERE Order_ID = ?";
                PreparedStatement checkStmt = conn.prepareStatement(checkQuery);
                checkStmt.setInt(1, orderId);
                ResultSet rs = checkStmt.executeQuery();
                if (!rs.next()) {
                    // Generate tracking number automatically
                    trackingNumber = UIHelper.generateTrackingNumber(orderId);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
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

                // 2. Cross-update Shipment if it exists, or create if needed
                String shipmentStatus = null;
                if (newStatus.equals("Cancelled")) {
                    shipmentStatus = "Returned";
                } else if (newStatus.equals("Shipped") || newStatus.equals("Delivered")) {
                    shipmentStatus = newStatus;
                }

                if (shipmentStatus != null) {
                    String updateShipmentQuery = "UPDATE Shipment SET Status = ? WHERE Order_ID = ?";
                    PreparedStatement shipStmt = conn.prepareStatement(updateShipmentQuery);
                    shipStmt.setString(1, shipmentStatus);
                    shipStmt.setInt(2, orderId);
                    int updatedRows = shipStmt.executeUpdate();

                    // If we need to insert a new shipment record (trackingNumber was collected
                    // above)
                    if (updatedRows == 0 && trackingNumber != null) {
                        String insertShipQuery = "INSERT INTO Shipment (Order_ID, Admin_ID, Status, TrackingNumber) VALUES (?, ?, ?, ?)";
                        PreparedStatement insertStmt = conn.prepareStatement(insertShipQuery);
                        insertStmt.setInt(1, orderId);
                        insertStmt.setInt(2, currentUser.getUserId());
                        insertStmt.setString(3, shipmentStatus);
                        insertStmt.setString(4, trackingNumber.trim());
                        insertStmt.executeUpdate();
                    }
                }

                conn.commit();
                UIHelper.showSuccess(this, "Order status updated and Shipment record created/synced!");
                loadAllOrders();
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

    private void viewItemDetails() {
        int selectedRow = orderTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select an order!");
            return;
        }

        int orderId = (int) tableModel.getValueAt(selectedRow, 0);

        StringBuilder details = new StringBuilder();
        details.append("Detailed Items for Order #").append(orderId).append("\n");
        details.append("=".repeat(50)).append("\n\n");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT p.Name, oi.Quantity, oi.Price, (oi.Quantity * oi.Price) as Subtotal " +
                    "FROM Order_Item oi " +
                    "JOIN Product p ON oi.Product_ID = p.Product_ID " +
                    "WHERE oi.Order_ID = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, orderId);
            ResultSet rs = stmt.executeQuery();

            boolean hasItems = false;
            while (rs.next()) {
                hasItems = true;
                details.append(String.format(java.util.Locale.US, "%-25s x%d @ $%.2f = $%.2f\n",
                        rs.getString("Name"),
                        rs.getInt("Quantity"),
                        rs.getDouble("Price"),
                        rs.getDouble("Subtotal")));
            }

            if (!hasItems)
                details.append("No items found for this order.");

        } catch (SQLException e) {
            e.printStackTrace();
            details.append("Error loading details: ").append(e.getMessage());
        }

        JTextArea textArea = new JTextArea(details.toString());
        textArea.setEditable(false);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(500, 300));

        JOptionPane.showMessageDialog(this, scrollPane, "Item details", JOptionPane.INFORMATION_MESSAGE);
    }
}
