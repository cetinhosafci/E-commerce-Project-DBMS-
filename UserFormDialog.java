import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class UserFormDialog extends JDialog {
    private Integer userId; // null for new user
    private JTextField nameField;
    private JTextField emailField;
    private JPasswordField passwordField;
    private JComboBox<String> roleComboBox;
    private JTextField companyNameField;
    private JLabel companyLabel;

    public UserFormDialog(Frame parent, Integer userId) {
        super(parent, userId == null ? "Add User" : "Edit User", true);
        this.userId = userId;

        setSize(500, 500);
        setLocationRelativeTo(parent);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBackground(UIHelper.BACKGROUND_COLOR);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel();
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel(userId == null ? "Add New User" : "Edit User"));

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

        // Email
        gbc.gridx = 0;
        gbc.gridy = 1;
        formPanel.add(UIHelper.createStyledLabel("Email:"), gbc);
        gbc.gridx = 1;
        emailField = UIHelper.createStyledTextField();
        formPanel.add(emailField, gbc);

        // Password
        gbc.gridx = 0;
        gbc.gridy = 2;
        formPanel.add(UIHelper.createStyledLabel("Password:"), gbc);
        gbc.gridx = 1;
        passwordField = UIHelper.createStyledPasswordField();
        formPanel.add(passwordField, gbc);

        // Role
        gbc.gridx = 0;
        gbc.gridy = 3;
        formPanel.add(UIHelper.createStyledLabel("Role:"), gbc);
        gbc.gridx = 1;
        roleComboBox = new JComboBox<>(new String[] { "Admin", "Seller", "Customer" });
        roleComboBox.setPreferredSize(new Dimension(250, 30));
        roleComboBox.addActionListener(e -> toggleCompanyField());
        formPanel.add(roleComboBox, gbc);

        // Company Name (for sellers only)
        gbc.gridx = 0;
        gbc.gridy = 4;
        companyLabel = UIHelper.createStyledLabel("Company Name:");
        companyLabel.setVisible(false);
        formPanel.add(companyLabel, gbc);

        gbc.gridx = 1;
        companyNameField = UIHelper.createStyledTextField();
        companyNameField.setVisible(false);
        formPanel.add(companyNameField, gbc);

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttonPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        JButton saveButton = UIHelper.createSuccessButton(userId == null ? "Add" : "Update");
        saveButton.addActionListener(e -> saveUser());

        JButton cancelButton = UIHelper.createDangerButton("Cancel");
        cancelButton.addActionListener(e -> dispose());

        buttonPanel.add(saveButton);
        buttonPanel.add(cancelButton);

        mainPanel.add(titlePanel, BorderLayout.NORTH);
        mainPanel.add(formPanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);

        if (userId != null) {
            loadUserData();
        }
    }

    private void toggleCompanyField() {
        boolean isSeller = roleComboBox.getSelectedItem().equals("Seller");
        companyLabel.setVisible(isSeller);
        companyNameField.setVisible(isSeller);
    }

    private void loadUserData() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT u.*, r.RoleName, s.CompanyName " +
                    "FROM Users u " +
                    "JOIN Roles r ON u.RoleID = r.RoleID " +
                    "LEFT JOIN Seller s ON u.User_ID = s.Seller_ID " +
                    "WHERE u.User_ID = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                nameField.setText(rs.getString("Name"));
                emailField.setText(rs.getString("Email"));
                passwordField.setText(rs.getString("Password"));

                String roleName = rs.getString("RoleName");
                roleComboBox.setSelectedItem(roleName);

                String companyName = rs.getString("CompanyName");
                if (companyName != null) {
                    companyNameField.setText(companyName);
                }

                toggleCompanyField();
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void saveUser() {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword());
        String role = (String) roleComboBox.getSelectedItem();
        String companyName = companyNameField.getText().trim();

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            UIHelper.showError(this, "Please fill in all required fields!");
            return;
        }

        if (role.equals("Seller") && companyName.isEmpty()) {
            UIHelper.showError(this, "Company name is required for sellers!");
            return;
        }

        try {
            if (userId == null) {
                // Add new user
                if (role.equals("Customer")) {
                    AuthService.signupCustomer(name, email, password);
                } else if (role.equals("Seller")) {
                    AuthService.signupSeller(name, email, password, companyName);
                } else { // Admin
                    createAdmin(name, email, password);
                }
                UIHelper.showSuccess(this, "User added successfully!");
            } else {
                // Update existing user
                updateUser(name, email, password, role, companyName);
                UIHelper.showSuccess(this, "User updated successfully!");
            }
            dispose();

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error saving user: " + e.getMessage());
        }
    }

    private void createAdmin(String name, String email, String password) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        try {
            conn.setAutoCommit(false);

            String userQuery = "INSERT INTO Users (RoleID, Name, Email, Password) VALUES (1, ?, ?, ?)";
            PreparedStatement userStmt = conn.prepareStatement(userQuery, Statement.RETURN_GENERATED_KEYS);
            userStmt.setString(1, name);
            userStmt.setString(2, email);
            userStmt.setString(3, password);
            userStmt.executeUpdate();

            ResultSet generatedKeys = userStmt.getGeneratedKeys();
            if (generatedKeys.next()) {
                int newUserId = generatedKeys.getInt(1);

                String adminQuery = "INSERT INTO Administrator (Admin_ID) VALUES (?)";
                PreparedStatement adminStmt = conn.prepareStatement(adminQuery);
                adminStmt.setInt(1, newUserId);
                adminStmt.executeUpdate();
            }

            conn.commit();
            conn.setAutoCommit(true);

        } catch (SQLException e) {
            conn.rollback();
            conn.setAutoCommit(true);
            throw e;
        }
    }

    private void updateUser(String name, String email, String password, String role, String companyName)
            throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "UPDATE Users SET Name = ?, Email = ?, Password = ? WHERE User_ID = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, name);
            stmt.setString(2, email);
            stmt.setString(3, password);
            stmt.setInt(4, userId);
            stmt.executeUpdate();

            // Update company name if seller
            if (role.equals("Seller")) {
                String sellerQuery = "UPDATE Seller SET CompanyName = ? WHERE Seller_ID = ?";
                PreparedStatement sellerStmt = conn.prepareStatement(sellerQuery);
                sellerStmt.setString(1, companyName);
                sellerStmt.setInt(2, userId);
                sellerStmt.executeUpdate();
            }
        }
    }
}
