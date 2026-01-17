import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class CustomerProfilePanel extends JPanel {
    private User currentUser;
    private JLabel pointsLabel;
    private JTextArea addressArea;

    public CustomerProfilePanel(User user) {
        this.currentUser = user;

        setLayout(new BorderLayout(10, 10));
        setBackground(UIHelper.BACKGROUND_COLOR);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(UIHelper.BACKGROUND_COLOR);
        titlePanel.add(UIHelper.createTitleLabel("My Profile"));

        // Content panel
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(UIHelper.BACKGROUND_COLOR);

        // User info panel
        JPanel userInfoPanel = UIHelper.createStyledPanel();
        userInfoPanel.setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        userInfoPanel.add(UIHelper.createSubtitleLabel("Name:"), gbc);
        gbc.gridx = 1;
        userInfoPanel.add(UIHelper.createStyledLabel(currentUser.getName()), gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        userInfoPanel.add(UIHelper.createSubtitleLabel("Email:"), gbc);
        gbc.gridx = 1;
        userInfoPanel.add(UIHelper.createStyledLabel(currentUser.getEmail()), gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        userInfoPanel.add(UIHelper.createSubtitleLabel("User ID:"), gbc);
        gbc.gridx = 1;
        userInfoPanel.add(UIHelper.createStyledLabel(String.valueOf(currentUser.getUserId())), gbc);

        // Loyalty points panel
        JPanel loyaltyPanel = UIHelper.createStyledPanel();
        loyaltyPanel.setLayout(new BorderLayout(10, 10));

        JLabel loyaltyTitle = UIHelper.createSubtitleLabel("Loyalty Points");
        pointsLabel = new JLabel();
        pointsLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        pointsLabel.setForeground(UIHelper.SUCCESS_COLOR);

        JLabel infoLabel = new JLabel("Earn 1 point per $100 spent. Redeem 100 points for 10% discount!");
        infoLabel.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        infoLabel.setForeground(Color.GRAY);

        JPanel pointsContent = new JPanel();
        pointsContent.setBackground(UIHelper.PANEL_COLOR);
        pointsContent.setLayout(new BoxLayout(pointsContent, BoxLayout.Y_AXIS));
        pointsContent.add(pointsLabel);
        pointsContent.add(Box.createRigidArea(new Dimension(0, 5)));
        pointsContent.add(infoLabel);

        loyaltyPanel.add(loyaltyTitle, BorderLayout.NORTH);
        loyaltyPanel.add(pointsContent, BorderLayout.CENTER);

        // Addresses panel
        JPanel addressPanel = UIHelper.createStyledPanel();
        addressPanel.setLayout(new BorderLayout(10, 10));

        JLabel addressTitle = UIHelper.createSubtitleLabel("My Addresses");
        addressArea = UIHelper.createStyledTextArea();
        addressArea.setEditable(false);
        addressArea.setRows(6);

        JScrollPane addressScroll = new JScrollPane(addressArea);
        addressScroll.setBorder(BorderFactory.createLineBorder(UIHelper.BORDER_COLOR));

        JButton addAddressButton = UIHelper.createSuccessButton("Add Address");
        addAddressButton.setPreferredSize(new Dimension(150, 35));
        addAddressButton.addActionListener(e -> addAddress());

        JPanel addressButtonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        addressButtonPanel.setBackground(UIHelper.PANEL_COLOR);
        addressButtonPanel.add(addAddressButton);

        addressPanel.add(addressTitle, BorderLayout.NORTH);
        addressPanel.add(addressScroll, BorderLayout.CENTER);
        addressPanel.add(addressButtonPanel, BorderLayout.SOUTH);

        // Add all panels to content
        contentPanel.add(userInfoPanel);
        contentPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        contentPanel.add(loyaltyPanel);
        contentPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        contentPanel.add(addressPanel);

        JScrollPane scrollPane = new JScrollPane(contentPanel);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(titlePanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        loadProfileData();
    }

    private void loadProfileData() {
        try {
            // Load loyalty points
            int points = LoyaltyService.getPoints(currentUser.getUserId());
            pointsLabel.setText(points + " Points");

            // Load addresses
            StringBuilder addresses = new StringBuilder();
            try (Connection conn = DatabaseConnection.getConnection()) {
                String query = "SELECT * FROM Address WHERE User_ID = ? ORDER BY AddressType";
                PreparedStatement stmt = conn.prepareStatement(query);
                stmt.setInt(1, currentUser.getUserId());
                ResultSet rs = stmt.executeQuery();

                if (!rs.isBeforeFirst()) {
                    addresses.append("No addresses added yet.\nPlease add an address to place orders.");
                } else {
                    while (rs.next()) {
                        addresses.append(String.format("[%s]\n", rs.getString("AddressType")));
                        addresses.append(rs.getString("Street")).append("\n");
                        addresses.append(rs.getString("City")).append(", ");
                        addresses.append(rs.getString("PostalCode")).append("\n");
                        addresses.append("-".repeat(40)).append("\n\n");
                    }
                }
            }

            addressArea.setText(addresses.toString());

        } catch (SQLException e) {
            e.printStackTrace();
            UIHelper.showError(this, "Error loading profile: " + e.getMessage());
        }
    }

    private void addAddress() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField streetField = new JTextField(20);
        JTextField cityField = new JTextField(20);
        JTextField postalField = new JTextField(10);
        JComboBox<String> typeCombo = new JComboBox<>(new String[] { "Home", "Office", "Dorm", "Other" });

        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Street:"), gbc);
        gbc.gridx = 1;
        panel.add(streetField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("City:"), gbc);
        gbc.gridx = 1;
        panel.add(cityField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        panel.add(new JLabel("Postal Code:"), gbc);
        gbc.gridx = 1;
        panel.add(postalField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        panel.add(new JLabel("Type:"), gbc);
        gbc.gridx = 1;
        panel.add(typeCombo, gbc);

        int result = JOptionPane.showConfirmDialog(this, panel, "Add Address",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            String street = streetField.getText().trim();
            String city = cityField.getText().trim();
            String postal = postalField.getText().trim();
            String type = (String) typeCombo.getSelectedItem();

            if (street.isEmpty() || city.isEmpty() || postal.isEmpty()) {
                UIHelper.showError(this, "All fields are required!");
                return;
            }

            try (Connection conn = DatabaseConnection.getConnection()) {
                String query = "INSERT INTO Address (User_ID, Street, City, PostalCode, AddressType) VALUES (?, ?, ?, ?, ?)";
                PreparedStatement stmt = conn.prepareStatement(query);
                stmt.setInt(1, currentUser.getUserId());
                stmt.setString(2, street);
                stmt.setString(3, city);
                stmt.setString(4, postal);
                stmt.setString(5, type);
                stmt.executeUpdate();

                UIHelper.showSuccess(this, "Address added successfully!");
                loadProfileData();

            } catch (SQLException e) {
                e.printStackTrace();
                UIHelper.showError(this, "Error adding address: " + e.getMessage());
            }
        }
    }
}
