import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class CategoryManagementPanel extends JPanel {
    private JTable categoryTable;
    private DefaultTableModel tableModel;

    public CategoryManagementPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UIHelper.BACKGROUND_COLOR);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel("Category Management"));

        // Table
        String[] columns = { "Category ID", "Name", "Description" };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        categoryTable = new JTable(tableModel);
        UIHelper.decorateTable(categoryTable);

        JScrollPane scrollPane = new JScrollPane(categoryTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UIHelper.BORDER_COLOR));

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttonPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        JButton addButton = UIHelper.createSuccessButton("Add Category");
        addButton.addActionListener(e -> addCategory());

        JButton editButton = UIHelper.createStyledButton("Edit Category");
        editButton.addActionListener(e -> editCategory());

        JButton deleteButton = UIHelper.createDangerButton("Delete Category");
        deleteButton.addActionListener(e -> deleteCategory());

        JButton refreshButton = UIHelper.createStyledButton("Refresh");
        refreshButton.addActionListener(e -> loadCategories());

        buttonPanel.add(refreshButton);
        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);

        add(titlePanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        loadCategories();
    }

    private void loadCategories() {
        tableModel.setRowCount(0);

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT * FROM Category ORDER BY Name";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("CategoryID"));
                row.add(rs.getString("Name"));
                row.add(rs.getString("Description"));
                tableModel.addRow(row);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error loading categories: " + e.getMessage());
        }
    }

    private void addCategory() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField nameField = new JTextField(20);
        JTextArea descArea = new JTextArea(3, 20);
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);

        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Name:"), gbc);
        gbc.gridx = 1;
        panel.add(nameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("Description:"), gbc);
        gbc.gridx = 1;
        panel.add(new JScrollPane(descArea), gbc);

        int result = JOptionPane.showConfirmDialog(this, panel, "Add Category",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            String name = nameField.getText().trim();
            String description = descArea.getText().trim();

            if (name.isEmpty()) {
                UIHelper.showError(this, "Category name is required!");
                return;
            }

            try (Connection conn = DatabaseConnection.getConnection()) {
                String query = "INSERT INTO Category (Name, Description) VALUES (?, ?)";
                PreparedStatement stmt = conn.prepareStatement(query);
                stmt.setString(1, name);
                stmt.setString(2, description);
                stmt.executeUpdate();

                UIHelper.showSuccess(this, "Category added successfully!");
                loadCategories();

            } catch (SQLException e) {
                e.printStackTrace();
                UIHelper.showError(this, "Error adding category: " + e.getMessage());
            }
        }
    }

    private void editCategory() {
        int selectedRow = categoryTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select a category!");
            return;
        }

        int categoryId = (int) tableModel.getValueAt(selectedRow, 0);
        String currentName = (String) tableModel.getValueAt(selectedRow, 1);
        String currentDesc = (String) tableModel.getValueAt(selectedRow, 2);

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField nameField = new JTextField(currentName, 20);
        JTextArea descArea = new JTextArea(currentDesc, 3, 20);
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);

        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Name:"), gbc);
        gbc.gridx = 1;
        panel.add(nameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("Description:"), gbc);
        gbc.gridx = 1;
        panel.add(new JScrollPane(descArea), gbc);

        int result = JOptionPane.showConfirmDialog(this, panel, "Edit Category",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            String name = nameField.getText().trim();
            String description = descArea.getText().trim();

            if (name.isEmpty()) {
                UIHelper.showError(this, "Category name is required!");
                return;
            }

            try (Connection conn = DatabaseConnection.getConnection()) {
                String query = "UPDATE Category SET Name = ?, Description = ? WHERE CategoryID = ?";
                PreparedStatement stmt = conn.prepareStatement(query);
                stmt.setString(1, name);
                stmt.setString(2, description);
                stmt.setInt(3, categoryId);
                stmt.executeUpdate();

                UIHelper.showSuccess(this, "Category updated successfully!");
                loadCategories();

            } catch (SQLException e) {
                e.printStackTrace();
                UIHelper.showError(this, "Error updating category: " + e.getMessage());
            }
        }
    }

    private void deleteCategory() {
        int selectedRow = categoryTable.getSelectedRow();
        if (selectedRow == -1) {
            UIHelper.showError(this, "Please select a category!");
            return;
        }

        int categoryId = (int) tableModel.getValueAt(selectedRow, 0);
        String categoryName = (String) tableModel.getValueAt(selectedRow, 1);

        if (!UIHelper.showConfirm(this, "Are you sure you want to delete: " + categoryName + "?")) {
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "DELETE FROM Category WHERE CategoryID = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, categoryId);
            stmt.executeUpdate();

            UIHelper.showSuccess(this, "Category deleted successfully!");
            loadCategories();

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error deleting category: " + e.getMessage());
        }
    }
}
