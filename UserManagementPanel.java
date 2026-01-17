import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class UserManagementPanel extends JPanel {
    private User currentUser;
    private JTable userTable;
    private DefaultTableModel tableModel;

    public UserManagementPanel(User user) {
        this.currentUser = user;

        setLayout(new BorderLayout(10, 10));
        setBackground(UIHelper.BACKGROUND_COLOR);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel("User Management"));

        // Table
        String[] columns = { "User ID", "Name", "Email", "Role", "Company (Sellers)" };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        userTable = new JTable(tableModel);
        UIHelper.decorateTable(userTable);

        JScrollPane scrollPane = new JScrollPane(userTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UIHelper.BORDER_COLOR));

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttonPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        JButton addButton = UIHelper.createSuccessButton("Add User");
        addButton.addActionListener(e -> addUser());

        JButton editButton = UIHelper.createStyledButton("Edit User");
        editButton.addActionListener(e -> editUser());

        JButton deleteButton = UIHelper.createDangerButton("Delete User");
        deleteButton.addActionListener(e -> deleteUser());

        JButton refreshButton = UIHelper.createStyledButton("Refresh");
        refreshButton.addActionListener(e -> loadUsers());

        buttonPanel.add(refreshButton);
        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);

        add(titlePanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        loadUsers();
    }

    private void loadUsers() {
        tableModel.setRowCount(0);

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT u.User_ID, u.Name, u.Email, r.RoleName, s.CompanyName " +
                    "FROM Users u " +
                    "JOIN Roles r ON u.RoleID = r.RoleID " +
                    "LEFT JOIN Seller s ON u.User_ID = s.Seller_ID " +
                    "ORDER BY u.User_ID";

            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("User_ID"));
                row.add(rs.getString("Name"));
                row.add(rs.getString("Email"));
                row.add(rs.getString("RoleName"));
                row.add(rs.getString("CompanyName") != null ? rs.getString("CompanyName") : "");
                tableModel.addRow(row);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error loading users: " + e.getMessage());
        }
    }

    private void addUser() {
        UserFormDialog dialog = new UserFormDialog((Frame) SwingUtilities.getWindowAncestor(this), null);
        dialog.setVisible(true);
        loadUsers();
    }

    private void editUser() {
        int selectedRow = userTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select a user!");
            return;
        }

        int userId = (int) tableModel.getValueAt(selectedRow, 0);
        UserFormDialog dialog = new UserFormDialog((Frame) SwingUtilities.getWindowAncestor(this), userId);
        dialog.setVisible(true);
        loadUsers();
    }

    private void deleteUser() {
        int selectedRow = userTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select a user!");
            return;
        }

        int userId = (int) tableModel.getValueAt(selectedRow, 0);
        String userName = (String) tableModel.getValueAt(selectedRow, 1);

        if (userId == currentUser.getUserId()) {
            UIHelper.showError(this, "You cannot delete your own account!");
            return;
        }

        if (!UIHelper.showConfirm(this,
                "Are you sure you want to delete: " + userName + "?\nThis will cascade delete all related data!")) {
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "DELETE FROM Users WHERE User_ID = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, userId);
            stmt.executeUpdate();

            UIHelper.showSuccess(this, "User deleted successfully!");
            loadUsers();

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error deleting user: " + e.getMessage());
        }
    }
}
