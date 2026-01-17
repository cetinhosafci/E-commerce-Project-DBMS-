import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class ShipmentPanel extends JPanel {
    private User currentUser;
    private JTable shipmentTable;
    private DefaultTableModel tableModel;

    public ShipmentPanel(User user) {
        this.currentUser = user;

        setLayout(new BorderLayout(10, 10));
        setBackground(UIHelper.BACKGROUND_COLOR);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel("Shipment Management"));

        // Table
        String[] columns = { "Shipment ID", "Order ID", "Customer", "Tracking Number", "Status", "Payment Status",
                "Payment ID", "Pay Method", "Date" };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        shipmentTable = new JTable(tableModel);
        UIHelper.decorateTable(shipmentTable);

        JScrollPane scrollPane = new JScrollPane(shipmentTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UIHelper.BORDER_COLOR));

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttonPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        JButton createButton = UIHelper.createSuccessButton("Create Shipment");
        createButton.addActionListener(e -> createShipment());

        JButton updateStatusButton = UIHelper.createStyledButton("Update Status");
        updateStatusButton.addActionListener(e -> updateShipmentStatus());

        JButton refreshButton = UIHelper.createStyledButton("Refresh");
        refreshButton.addActionListener(e -> loadShipments());

        buttonPanel.add(refreshButton);
        buttonPanel.add(createButton);
        buttonPanel.add(updateStatusButton);

        add(titlePanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        loadShipments();
    }

    public void loadShipments() {
        tableModel.setRowCount(0);

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT s.Shipment_ID, s.Order_ID, s.Status, s.TrackingNumber, s.ShipmentDate, " +
                    "u.Name as CustomerName, p.Status as PaymentStatus, p.Payment_ID, p.Payment_Method " +
                    "FROM Shipment s " +
                    "JOIN `Order` o ON s.Order_ID = o.Order_ID " +
                    "JOIN Customer c ON o.Customer_ID = c.Customer_ID " +
                    "JOIN Users u ON c.Customer_ID = u.User_ID " +
                    "LEFT JOIN Payment p ON o.Order_ID = p.Order_ID " +
                    "ORDER BY s.ShipmentDate DESC";

            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("Shipment_ID"));
                row.add(rs.getInt("Order_ID"));
                row.add(rs.getString("CustomerName"));
                row.add(rs.getString("TrackingNumber"));
                row.add(rs.getString("Status"));
                row.add(rs.getString("PaymentStatus") != null ? rs.getString("PaymentStatus") : "N/A");
                row.add(rs.getString("Payment_ID") != null ? rs.getInt("Payment_ID") : "N/A");
                row.add(rs.getString("Payment_Method") != null ? rs.getString("Payment_Method") : "N/A");
                row.add(rs.getTimestamp("ShipmentDate"));
                tableModel.addRow(row);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error loading shipments: " + e.getMessage());
        }
    }

    private void createShipment() {
        // Get orders that don't have shipments yet
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT o.Order_ID, u.Name as CustomerName, o.Status " +
                    "FROM `Order` o " +
                    "JOIN Customer c ON o.Customer_ID = c.Customer_ID " +
                    "JOIN Users u ON c.Customer_ID = u.User_ID " +
                    "LEFT JOIN Shipment s ON o.Order_ID = s.Order_ID " +
                    "WHERE s.Shipment_ID IS NULL AND o.Status = 'Confirmed'";

            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            Vector<String> orders = new Vector<>();
            while (rs.next()) {
                String orderInfo = String.format("Order #%d - %s",
                        rs.getInt("Order_ID"),
                        rs.getString("CustomerName"));
                orders.add(orderInfo);
            }

            if (orders.isEmpty()) {
                UIHelper.showError(this, "No confirmed orders without shipments!");
                return;
            }

            String selectedOrder = (String) JOptionPane.showInputDialog(this,
                    "Select an order to create shipment:",
                    "Create Shipment",
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    orders.toArray(),
                    orders.get(0));

            if (selectedOrder == null)
                return;

            // Extract order ID
            int orderId = Integer.parseInt(selectedOrder.split(" ")[1].replace("#", ""));

            // Generate tracking number automatically
            String trackingNumber = UIHelper.generateTrackingNumber(orderId);

            // Create shipment and update order status within a transaction
            try {
                conn.setAutoCommit(false);

                // 1. Create shipment
                String insertQuery = "INSERT INTO Shipment (Order_ID, Admin_ID, Status, TrackingNumber) VALUES (?, ?, 'Preparing', ?)";
                PreparedStatement insertStmt = conn.prepareStatement(insertQuery);
                insertStmt.setInt(1, orderId);
                insertStmt.setInt(2, currentUser.getUserId());
                insertStmt.setString(3, trackingNumber.trim());
                insertStmt.executeUpdate();

                // 2. Update Order status to 'Processing'
                String updateOrderQuery = "UPDATE `Order` SET Status = 'Processing' WHERE Order_ID = ?";
                PreparedStatement updateOrderStmt = conn.prepareStatement(updateOrderQuery);
                updateOrderStmt.setInt(1, orderId);
                updateOrderStmt.executeUpdate();

                conn.commit();
                UIHelper.showSuccess(this, "Shipment created successfully!\nOrder status moved to 'Processing'.");
                loadShipments();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error creating shipment: " + e.getMessage());
        }
    }

    private void updateShipmentStatus() {
        int selectedRow = shipmentTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select a shipment!");
            return;
        }

        int shipmentId = (int) tableModel.getValueAt(selectedRow, 0);
        String currentStatus = (String) tableModel.getValueAt(selectedRow, 4);
        String paymentStatus = (String) tableModel.getValueAt(selectedRow, 5);

        // Validate payment status
        if (!paymentStatus.equalsIgnoreCase("Completed")) {
            UIHelper.showError(this, "Cannot update shipment status!\nPayment must be completed first.");
            return;
        }

        String[] statuses = { "Preparing", "Shipped", "In Transit", "Delivered", "Returned" };
        String newStatus = (String) JOptionPane.showInputDialog(this,
                "Current status: " + currentStatus + "\nSelect new status:",
                "Update Shipment Status",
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

                // 1. Update Shipment status
                String query = "UPDATE Shipment SET Status = ? WHERE Shipment_ID = ?";
                PreparedStatement stmt = conn.prepareStatement(query);
                stmt.setString(1, newStatus);
                stmt.setInt(2, shipmentId);
                stmt.executeUpdate();

                // 2. Synchronize Order status
                // If Shipped/Delivered/Returned, update Order to match
                String orderStatus = newStatus;
                if (newStatus.equals("Preparing") || newStatus.equals("In Transit")) {
                    orderStatus = "Processing";
                }

                // Get Order ID for this shipment
                int orderId = (int) tableModel.getValueAt(selectedRow, 1);
                String updateOrderQuery = "UPDATE `Order` SET Status = ? WHERE Order_ID = ?";
                PreparedStatement updateOrderStmt = conn.prepareStatement(updateOrderQuery);
                updateOrderStmt.setString(1, orderStatus);
                updateOrderStmt.setInt(2, orderId);
                updateOrderStmt.executeUpdate();

                conn.commit();
                UIHelper.showSuccess(this, "Shipment and Order status updated to: " + newStatus);
                loadShipments();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error updating shipment status: " + e.getMessage());
        }
    }
}
