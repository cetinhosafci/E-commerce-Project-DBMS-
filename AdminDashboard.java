import javax.swing.*;
import java.awt.*;

public class AdminDashboard extends JFrame {
    private User currentUser;

    public AdminDashboard(User user) {
        this.currentUser = user;

        setTitle("Admin Dashboard - " + user.getName());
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

        JLabel welcomeLabel = new JLabel("Admin Panel - " + user.getName());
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

        tabbedPane.addTab("User Management", new UserManagementPanel(currentUser));
        tabbedPane.addTab("Category Management", new CategoryManagementPanel());
        AdminOrderPanel orderPanel = new AdminOrderPanel(currentUser);
        tabbedPane.addTab("Order Management", orderPanel);
        ShipmentPanel shipmentPanel = new ShipmentPanel(currentUser);
        tabbedPane.addTab("Shipments", shipmentPanel);
        tabbedPane.addTab("System Statistics", new AdminStatsPanel());

        tabbedPane.addChangeListener(e -> {
            int index = tabbedPane.getSelectedIndex();
            if (index == 2) { // Order Management
                orderPanel.loadAllOrders();
            } else if (index == 3) { // Shipments
                shipmentPanel.loadShipments();
            }
        });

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
