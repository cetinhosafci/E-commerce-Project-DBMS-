import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;

public class LoginPanel extends JDialog {
    private JTextField emailField;
    private JPasswordField passwordField;
    private JFrame parentFrame;

    public LoginPanel(JFrame parent) {
        super(parent, "Login", true);
        this.parentFrame = parent;

        setSize(450, 400);
        setLocationRelativeTo(parent);
        setResizable(false);

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout());
        mainPanel.setBackground(UIHelper.BACKGROUND_COLOR);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel();
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        JLabel titleLabel = UIHelper.createTitleLabel("Login");
        titlePanel.add(titleLabel);

        // Form panel
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new GridBagLayout());
        formPanel.setBackground(UIHelper.PANEL_COLOR);
        formPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIHelper.BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(30, 30, 30, 30)));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Email
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        formPanel.add(UIHelper.createStyledLabel("Email:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        emailField = UIHelper.createStyledTextField();
        emailField.setPreferredSize(new Dimension(300, 35));
        formPanel.add(emailField, gbc);

        // Password
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        formPanel.add(UIHelper.createStyledLabel("Password:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        passwordField = UIHelper.createStyledPasswordField();
        passwordField.setPreferredSize(new Dimension(300, 35));
        formPanel.add(passwordField, gbc);

        // Button panel
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(UIHelper.BACKGROUND_COLOR);
        buttonPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 15));

        JButton loginButton = UIHelper.createStyledButton("Login");
        loginButton.addActionListener(e -> handleLogin());

        JButton cancelButton = UIHelper.createDangerButton("Cancel");
        cancelButton.addActionListener(e -> dispose());

        buttonPanel.add(loginButton);
        buttonPanel.add(cancelButton);

        // Add direct Register link
        JButton registerButton = new JButton("<html><u>Don't have an account? Sign Up</u></html>");
        registerButton.setBorderPainted(false);
        registerButton.setContentAreaFilled(false);
        registerButton.setFocusPainted(false);
        registerButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        registerButton.setForeground(UIHelper.PRIMARY_COLOR);
        registerButton.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        registerButton.addActionListener(e -> switchToSignup());

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(UIHelper.BACKGROUND_COLOR);
        bottomPanel.add(buttonPanel, BorderLayout.CENTER);
        bottomPanel.add(registerButton, BorderLayout.SOUTH);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 15, 0));

        mainPanel.add(titlePanel, BorderLayout.NORTH);
        mainPanel.add(formPanel, BorderLayout.CENTER);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private void handleLogin() {
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (email.isEmpty() || password.isEmpty()) {
            UIHelper.showError(this, "Please fill in all fields!");
            return;
        }

        try {
            // Test database connection first
            if (DatabaseConnection.getConnection() == null) {
                UIHelper.showError(this,
                        "Cannot connect to database!\n\nPlease check:\n1. MySQL is running\n2. Database 'ECommerceDB2' exists\n3. Password in DatabaseConnection.java is correct");
                return;
            }

            User user = AuthService.login(email, password);

            if (user == null) {
                UIHelper.showError(this,
                        "Invalid email or password!\n\nTest account:\nEmail: mert@mail.com\nPassword: pass123");
                return;
            }

            // Route to appropriate dashboard based on role
            dispose();
            parentFrame.dispose();

            if (user.isAdmin()) {
                AdminDashboard dashboard = new AdminDashboard(user);
                dashboard.setVisible(true);
            } else if (user.isSeller()) {
                SellerDashboard dashboard = new SellerDashboard(user);
                dashboard.setVisible(true);
            } else if (user.isCustomer()) {
                CustomerDashboard dashboard = new CustomerDashboard(user);
                dashboard.setVisible(true);
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
            UIHelper.showError(this,
                    "Database error: " + ex.getMessage() + "\n\nMake sure you ran DDL.sql and DML.sql scripts!");
        } catch (Exception ex) {
            ex.printStackTrace();
            UIHelper.showError(this, "Unexpected error: " + ex.getMessage());
        }
    }

    private void switchToSignup() {
        dispose();
        new SignupPanel(parentFrame).setVisible(true);
    }
}
