import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;

public class SignupPanel extends JDialog {
    private JTextField nameField;
    private JTextField emailField;
    private JPasswordField passwordField;
    private JPasswordField confirmPasswordField;
    private JComboBox<String> roleComboBox;
    private JTextField companyNameField;
    private JLabel companyLabel;
    private JFrame parentFrame;

    public SignupPanel(JFrame parent) {
        super(parent, "Sign Up", true);
        this.parentFrame = parent;

        setSize(500, 550);
        setLocationRelativeTo(parent);
        setResizable(false);

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout());
        mainPanel.setBackground(UIHelper.BACKGROUND_COLOR);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel();
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        JLabel titleLabel = UIHelper.createTitleLabel("Create Account");
        titlePanel.add(titleLabel);

        // Form panel
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new GridBagLayout());
        formPanel.setBackground(UIHelper.PANEL_COLOR);
        formPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIHelper.BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(30, 30, 30, 30)));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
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

        // Confirm Password
        gbc.gridx = 0;
        gbc.gridy = 3;
        formPanel.add(UIHelper.createStyledLabel("Confirm Password:"), gbc);

        gbc.gridx = 1;
        confirmPasswordField = UIHelper.createStyledPasswordField();
        formPanel.add(confirmPasswordField, gbc);

        // Role
        gbc.gridx = 0;
        gbc.gridy = 4;
        formPanel.add(UIHelper.createStyledLabel("Role:"), gbc);

        gbc.gridx = 1;
        roleComboBox = new JComboBox<>(new String[] { "Customer", "Seller" });
        roleComboBox.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        roleComboBox.setPreferredSize(new Dimension(250, 35));
        roleComboBox.addActionListener(e -> toggleCompanyField());
        formPanel.add(roleComboBox, gbc);

        // Company Name (for sellers only)
        gbc.gridx = 0;
        gbc.gridy = 5;
        companyLabel = UIHelper.createStyledLabel("Company Name:");
        companyLabel.setVisible(false);
        formPanel.add(companyLabel, gbc);

        gbc.gridx = 1;
        companyNameField = UIHelper.createStyledTextField();
        companyNameField.setVisible(false);
        formPanel.add(companyNameField, gbc);

        // Button panel
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(UIHelper.BACKGROUND_COLOR);
        buttonPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 15));

        JButton signupButton = UIHelper.createSuccessButton("Sign Up");
        signupButton.addActionListener(e -> handleSignup());

        JButton cancelButton = UIHelper.createDangerButton("Cancel");
        cancelButton.addActionListener(e -> dispose());

        buttonPanel.add(signupButton);
        buttonPanel.add(cancelButton);

        mainPanel.add(titlePanel, BorderLayout.NORTH);
        mainPanel.add(formPanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private void toggleCompanyField() {
        boolean isSeller = roleComboBox.getSelectedItem().equals("Seller");
        companyLabel.setVisible(isSeller);
        companyNameField.setVisible(isSeller);
    }

    private void handleSignup() {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirmPassword = new String(confirmPasswordField.getPassword());
        String role = (String) roleComboBox.getSelectedItem();
        String companyName = companyNameField.getText().trim();

        // Validation
        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            UIHelper.showError(this, "Please fill in all required fields!");
            return;
        }

        if (!password.equals(confirmPassword)) {
            UIHelper.showError(this, "Passwords do not match!");
            return;
        }

        if (password.length() < 6) {
            UIHelper.showError(this, "Password must be at least 6 characters long!");
            return;
        }

        if (role.equals("Seller") && companyName.isEmpty()) {
            UIHelper.showError(this, "Company name is required for sellers!");
            return;
        }

        try {
            // Check if email already exists
            if (AuthService.emailExists(email)) {
                UIHelper.showError(this, "Email already exists!");
                return;
            }

            boolean success;
            if (role.equals("Customer")) {
                success = AuthService.signupCustomer(name, email, password);
            } else {
                success = AuthService.signupSeller(name, email, password, companyName);
            }

            if (success) {
                UIHelper.showSuccess(this, "Account created successfully! Please login.");
                dispose();
            } else {
                UIHelper.showError(this, "Failed to create account!");
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
            UIHelper.showError(this, "Database error: " + ex.getMessage());
        }
    }
}
