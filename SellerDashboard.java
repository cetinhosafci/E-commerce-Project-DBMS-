import javax.swing.*;
import java.awt.*;

public class SellerDashboard extends JFrame {
    private User currentUser;

    public SellerDashboard(User user) {
        this.currentUser = user;

        setTitle("Seller Dashboard - " + user.getName());
        setSize(1200, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // Main panel
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        // Header panel
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(UIHelper.PANEL_COLOR);
        headerPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        JLabel welcomeLabel = new JLabel("Welcome, " + user.getName() + "!");
        welcomeLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        welcomeLabel.setForeground(UIHelper.PRIMARY_COLOR);

        JButton logoutButton = UIHelper.createDangerButton("Logout");
        logoutButton.setPreferredSize(new Dimension(120, 35));
        logoutButton.addActionListener(e -> logout());

        headerPanel.add(welcomeLabel, BorderLayout.WEST);
        headerPanel.add(logoutButton, BorderLayout.EAST);

        // Tabbed pane
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 14));
        tabbedPane.setBackground(UIHelper.PANEL_COLOR);

        tabbedPane.addTab("My Products", new ProductManagementPanel(currentUser));
        tabbedPane.addTab("Orders", new SellerOrderPanel(currentUser));
        tabbedPane.addTab("Reviews", new SellerReviewPanel(currentUser));
        tabbedPane.addTab("Statistics", new SellerStatsPanel(currentUser));

        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(tabbedPane, BorderLayout.CENTER);

        add(mainPanel);
    }

    private void logout() {
        if (UIHelper.showConfirm(this, "Are you sure you want to logout?")) {
            dispose();
            HomeFrame homeFrame = new HomeFrame();
            homeFrame.setVisible(true);
        }
    }
}
