import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class OrderHistoryPanel extends JPanel {
    private User currentUser;
    private JFrame parentFrame;
    private JTable orderTable;
    private DefaultTableModel tableModel;

    public OrderHistoryPanel(User user, JFrame parent) {
        this.currentUser = user;
        this.parentFrame = parent;

        setLayout(new BorderLayout(10, 10));
        setBackground(UIHelper.BACKGROUND_COLOR);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel("Order History"));

        // Table
        String[] columns = { "Order ID", "Date", "Seller", "Status", "Total Amount", "Items" };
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

        JButton leaveReviewButton = UIHelper.createSuccessButton("Leave Review");
        leaveReviewButton.addActionListener(e -> leaveReview());

        JButton refreshButton = UIHelper.createStyledButton("Refresh");
        refreshButton.addActionListener(e -> loadOrders());

        buttonPanel.add(refreshButton);
        buttonPanel.add(viewDetailsButton);
        buttonPanel.add(leaveReviewButton);

        add(titlePanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        loadOrders();
    }

    private void loadOrders() {
        tableModel.setRowCount(0);

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT o.Order_ID, o.OrderDate, o.Status, sel.CompanyName, " +
                    "COALESCE(p.Amount, 0) as Amount, COUNT(oi.OrderItem_ID) as ItemCount " +
                    "FROM `Order` o " +
                    "JOIN Seller sel ON o.Seller_ID = sel.Seller_ID " +
                    "LEFT JOIN Payment p ON o.Order_ID = p.Order_ID " +
                    "LEFT JOIN Order_Item oi ON o.Order_ID = oi.Order_ID " +
                    "WHERE o.Customer_ID = ? " +
                    "GROUP BY o.Order_ID " +
                    "ORDER BY o.OrderDate DESC";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("Order_ID"));
                row.add(rs.getTimestamp("OrderDate"));
                row.add(rs.getString("Status"));
                row.add(rs.getString("CompanyName"));
                row.add(String.format(java.util.Locale.US, "$%.2f", rs.getDouble("Amount")));
                row.add(rs.getInt("ItemCount") + " items");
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
            String orderQuery = "SELECT o.*, sel.CompanyName, a.Street, a.City, a.PostalCode " +
                    "FROM `Order` o " +
                    "JOIN Seller sel ON o.Seller_ID = sel.Seller_ID " +
                    "JOIN Address a ON o.Shipping_Address_ID = a.Address_ID " +
                    "WHERE o.Order_ID = ?";
            PreparedStatement stmt = conn.prepareStatement(orderQuery);
            stmt.setInt(1, orderId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                details.append("Order ID: ").append(rs.getInt("Order_ID")).append("\n");
                details.append("Date: ").append(rs.getTimestamp("OrderDate")).append("\n");
                details.append("Status: ").append(rs.getString("Status")).append("\n");
                details.append("Seller: ").append(rs.getString("CompanyName")).append("\n");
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
                details.append(String.format(java.util.Locale.US, "%-30s x%d @ $%.2f = $%.2f\n",
                        itemsRs.getString("Name"),
                        itemsRs.getInt("Quantity"),
                        itemsRs.getDouble("Price"),
                        itemsRs.getDouble("Subtotal")));
            }

            // Payment info
            String paymentQuery = "SELECT Amount, Payment_Method, Status FROM Payment WHERE Order_ID = ?";
            PreparedStatement paymentStmt = conn.prepareStatement(paymentQuery);
            paymentStmt.setInt(1, orderId);
            ResultSet paymentRs = paymentStmt.executeQuery();

            if (paymentRs.next()) {
                details.append("\nPayment Information:\n");
                details.append("-".repeat(60)).append("\n");
                details.append("Total Amount: $")
                        .append(String.format(java.util.Locale.US, "%.2f", paymentRs.getDouble("Amount")))
                        .append("\n");
                details.append("Payment Method: ").append(paymentRs.getString("Payment_Method")).append("\n");
                details.append("Payment Status: ").append(paymentRs.getString("Status")).append("\n");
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

    private void leaveReview() {
        int selectedRow = orderTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select an order!");
            return;
        }

        int orderId = (int) tableModel.getValueAt(selectedRow, 0);
        String status = (String) tableModel.getValueAt(selectedRow, 2);

        // Check if order is shipped
        if (!status.equalsIgnoreCase("Shipped") && !status.equalsIgnoreCase("Delivered")) {
            UIHelper.showError(this, "You can only leave reviews for shipped orders!");
            return;
        }

        // Show dialog to select product and leave review
        ReviewDialog reviewDialog = new ReviewDialog(parentFrame, currentUser, orderId);
        reviewDialog.setVisible(true);

        loadOrders();
    }
}
