import javax.swing.*;
import java.awt.*;

public class HomeFrame extends JFrame {

    public HomeFrame() {
        setTitle("E-Commerce Order Management System");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        // Main panel with background
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout());
        mainPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        // Title panel
        JPanel titlePanel = new JPanel();
        titlePanel.setBackground(UIHelper.PANEL_COLOR);
        titlePanel.setBorder(BorderFactory.createEmptyBorder(30, 20, 30, 20));
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));

        JLabel titleLabel = new JLabel("E-Commerce Order Management System");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        titleLabel.setForeground(UIHelper.PRIMARY_COLOR);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitleLabel = new JLabel("Welcome! Please login or sign up to continue");
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        subtitleLabel.setForeground(UIHelper.TEXT_COLOR);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        titlePanel.add(titleLabel);
        titlePanel.add(Box.createRigidArea(new Dimension(0, 10)));
        titlePanel.add(subtitleLabel);

        // Center panel with buttons
        JPanel centerPanel = new JPanel();
        centerPanel.setBackground(UIHelper.BACKGROUND_COLOR);
        centerPanel.setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(15, 15, 15, 15);
        gbc.gridx = 0;
        gbc.gridy = 0;

        JButton loginButton = UIHelper.createStyledButton("Login");
        loginButton.setPreferredSize(new Dimension(200, 50));
        loginButton.setFont(new Font("Segoe UI", Font.BOLD, 16));
        loginButton.addActionListener(e -> showLoginPanel());

        gbc.gridy = 1;
        JButton signupButton = UIHelper.createSuccessButton("Sign Up");
        signupButton.setPreferredSize(new Dimension(200, 50));
        signupButton.setFont(new Font("Segoe UI", Font.BOLD, 16));
        signupButton.addActionListener(e -> showSignupPanel());

        centerPanel.add(loginButton, gbc);
        gbc.gridy = 1;
        centerPanel.add(signupButton, gbc);

        // Footer panel
        JPanel footerPanel = new JPanel();
        footerPanel.setBackground(UIHelper.PANEL_COLOR);
        footerPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        JLabel footerLabel = new JLabel("CS202 Project - E-Commerce System");
        footerLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        footerLabel.setForeground(UIHelper.TEXT_COLOR);
        footerPanel.add(footerLabel);

        mainPanel.add(titlePanel, BorderLayout.NORTH);
        mainPanel.add(centerPanel, BorderLayout.CENTER);
        mainPanel.add(footerPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private void showLoginPanel() {
        LoginPanel loginPanel = new LoginPanel(this);
        loginPanel.setVisible(true);
    }

    private void showSignupPanel() {
        SignupPanel signupPanel = new SignupPanel(this);
        signupPanel.setVisible(true);
    }
}
