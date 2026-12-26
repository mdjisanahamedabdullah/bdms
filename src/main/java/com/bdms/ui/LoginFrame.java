package com.bdms.ui;

import com.bdms.dao.DBConnection;
import com.bdms.dao.UserDAO;
import com.bdms.model.User;
import com.bdms.ui.components.CardPanel;
import com.bdms.ui.components.ModernButton;
import com.bdms.util.IconUtils;
import com.bdms.util.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

/**
 * Modern Login Screen for BDMS.
 * Enables secure role-based authentication and direct access for volunteers, administrators, and guests.
 */
public class LoginFrame extends JFrame {

    private final UserDAO userDAO = new UserDAO();

    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JLabel lblError;
    private JLabel lblDbStatus;

    public LoginFrame() {
        super("BDMS - Blood Donation Management System");
        initUI();
    }

    private void initUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setIconImage(IconUtils.getAppLogoImage(64));
        setSize(510, 660);
        setResizable(false);
        setLocationRelativeTo(null);

        // Root container with subtle gradient / modern background
        JPanel rootPanel = new JPanel(new BorderLayout(0, 10));
        rootPanel.setBackground(ThemeManager.isDarkMode() ? new Color(24, 26, 30) : new Color(248, 250, 252));
        rootPanel.setBorder(new EmptyBorder(16, 25, 20, 25));

        // Top Toolbar (Theme Toggle)
        JPanel topToolBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topToolBar.setOpaque(false);
        ModernButton btnTheme = new ModernButton(ThemeManager.isDarkMode() ? "Light" : "Dark", ModernButton.Style.SECONDARY,
                IconUtils.getThemeIcon(14, ThemeManager.GRAY_MUTED, ThemeManager.isDarkMode()));
        btnTheme.setFont(ThemeManager.FONT_SMALL);
        btnTheme.setPreferredSize(new Dimension(100, 30));
        btnTheme.setToolTipText("Toggle Dark / Light Theme");
        btnTheme.addActionListener(e -> {
            ThemeManager.toggleTheme(this);
            btnTheme.setText(ThemeManager.isDarkMode() ? "Light" : "Dark");
            btnTheme.setIcon(IconUtils.getThemeIcon(14, ThemeManager.GRAY_MUTED, ThemeManager.isDarkMode()));
            rootPanel.setBackground(ThemeManager.isDarkMode() ? new Color(24, 26, 30) : new Color(248, 250, 252));
        });
        topToolBar.add(btnTheme);
        rootPanel.add(topToolBar, BorderLayout.NORTH);

        // Center Login Card
        CardPanel card = new CardPanel(22);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        // 1. Header Banner & Logo
        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setOpaque(false);
        headerPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblLogo = new JLabel(IconUtils.getAppLogoIcon(54));
        lblLogo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblTitle = new JLabel("BDMS PORTAL");
        lblTitle.setFont(ThemeManager.FONT_HEADER_LARGE);
        lblTitle.setForeground(ThemeManager.RED_PRIMARY);
        lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblSub = new JLabel("Blood Donation Management System");
        lblSub.setFont(ThemeManager.FONT_BODY_BOLD);
        lblSub.setForeground(ThemeManager.isDarkMode() ? new Color(220, 220, 220) : ThemeManager.GRAY_MUTED);
        lblSub.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblTagline = new JLabel("National Blood Donor Network & Emergency Dispatch");
        lblTagline.setFont(ThemeManager.FONT_SMALL);
        lblTagline.setForeground(ThemeManager.GRAY_MUTED);
        lblTagline.setAlignmentX(Component.CENTER_ALIGNMENT);

        headerPanel.add(lblLogo);
        headerPanel.add(Box.createVerticalStrut(8));
        headerPanel.add(lblTitle);
        headerPanel.add(Box.createVerticalStrut(4));
        headerPanel.add(lblSub);
        headerPanel.add(Box.createVerticalStrut(2));
        headerPanel.add(lblTagline);

        // 2. Form Fields
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setOpaque(false);
        formPanel.setBorder(new EmptyBorder(14, 10, 8, 10));

        JLabel lblUser = new JLabel("Username / ID");
        lblUser.setFont(ThemeManager.FONT_BODY_BOLD);
        txtUsername = new JTextField("admin");
        txtUsername.setFont(ThemeManager.FONT_BODY);
        txtUsername.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        txtUsername.setPreferredSize(new Dimension(300, 38));
        txtUsername.putClientProperty("JTextField.placeholderText", "Enter username (e.g. admin)");

        JLabel lblPass = new JLabel("Password");
        lblPass.setFont(ThemeManager.FONT_BODY_BOLD);
        txtPassword = new JPasswordField("admin123");
        txtPassword.setFont(ThemeManager.FONT_BODY);
        txtPassword.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        txtPassword.setPreferredSize(new Dimension(300, 38));
        txtPassword.putClientProperty("JTextField.placeholderText", "Enter password (e.g. admin123)");

        lblError = new JLabel(" ");
        lblError.setFont(ThemeManager.FONT_SMALL);
        lblError.setForeground(ThemeManager.RED_ACCENT);
        lblError.setPreferredSize(new Dimension(300, 18));
        lblError.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));

        formPanel.add(lblUser);
        formPanel.add(Box.createVerticalStrut(5));
        formPanel.add(txtUsername);
        formPanel.add(Box.createVerticalStrut(10));
        formPanel.add(lblPass);
        formPanel.add(Box.createVerticalStrut(5));
        formPanel.add(txtPassword);
        formPanel.add(Box.createVerticalStrut(6));
        formPanel.add(lblError);

        // Handle Enter key on password
        KeyAdapter enterListener = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    performLogin();
                }
            }
        };
        txtUsername.addKeyListener(enterListener);
        txtPassword.addKeyListener(enterListener);

        // 3. Login & Create Account Buttons
        ModernButton btnLogin = new ModernButton("Sign In to BDMS", ModernButton.Style.PRIMARY);
        btnLogin.setFont(ThemeManager.FONT_BODY_BOLD);
        btnLogin.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btnLogin.setPreferredSize(new Dimension(300, 42));
        btnLogin.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnLogin.addActionListener(e -> performLogin());

        ModernButton btnCreateAccount = new ModernButton("Create New Admin / Volunteer Account", ModernButton.Style.OUTLINE,
                IconUtils.getAddIcon(14, ThemeManager.RED_PRIMARY));
        btnCreateAccount.setFont(ThemeManager.FONT_BODY_BOLD);
        btnCreateAccount.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnCreateAccount.setPreferredSize(new Dimension(300, 38));
        btnCreateAccount.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnCreateAccount.addActionListener(e -> openCreateAccountDialog());

        // 4. Quick Demo Buttons
        JPanel demoPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        demoPanel.setOpaque(false);
        ModernButton btnAdminDemo = new ModernButton("Demo Admin", ModernButton.Style.OUTLINE);
        btnAdminDemo.setFont(ThemeManager.FONT_SMALL);
        btnAdminDemo.setToolTipText("1-Click fill: admin / admin123 (Full Administrator Privileges)");
        btnAdminDemo.addActionListener(e -> {
            txtUsername.setText("admin");
            txtPassword.setText("admin123");
            performLogin();
        });

        ModernButton btnVolunteerDemo = new ModernButton("Demo Volunteer", ModernButton.Style.OUTLINE);
        btnVolunteerDemo.setFont(ThemeManager.FONT_SMALL);
        btnVolunteerDemo.setToolTipText("1-Click fill: volunteer / volunteer123 (Volunteer Privileges)");
        btnVolunteerDemo.addActionListener(e -> {
            txtUsername.setText("volunteer");
            txtPassword.setText("volunteer123");
            performLogin();
        });

        ModernButton btnGuest = new ModernButton("Guest Mode", ModernButton.Style.SECONDARY);
        btnGuest.setFont(ThemeManager.FONT_SMALL);
        btnGuest.setToolTipText("Browse directory and radar in read-only Guest Mode");
        btnGuest.addActionListener(e -> {
            User guest = new User(0, "guest", "", "Guest Viewer", "Guest", "guest@bdms.org", null);
            launchMainApp(guest);
        });

        demoPanel.add(btnAdminDemo);
        demoPanel.add(btnVolunteerDemo);
        demoPanel.add(btnGuest);

        // 5. Database Status Indicator
        lblDbStatus = new JLabel("Checking MySQL connection...", SwingConstants.CENTER);
        lblDbStatus.setFont(ThemeManager.FONT_SMALL);
        lblDbStatus.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Assemble card
        card.add(headerPanel);
        card.add(Box.createVerticalStrut(6));
        card.add(formPanel);
        card.add(Box.createVerticalStrut(4));
        card.add(btnLogin);
        card.add(Box.createVerticalStrut(8));
        card.add(btnCreateAccount);
        card.add(Box.createVerticalStrut(12));
        card.add(new JSeparator(SwingConstants.HORIZONTAL));
        card.add(Box.createVerticalStrut(8));
        card.add(demoPanel);
        card.add(Box.createVerticalStrut(8));
        card.add(lblDbStatus);

        rootPanel.add(card, BorderLayout.CENTER);
        setContentPane(rootPanel);

        // Check DB in background
        SwingUtilities.invokeLater(this::checkDbStatus);
    }

    private void checkDbStatus() {
        new Thread(() -> {
            DBConnection.ConnectionTestResult res = DBConnection.testConnection();
            SwingUtilities.invokeLater(() -> {
                if (res.success) {
                    lblDbStatus.setIcon(IconUtils.getCheckIcon(14, ThemeManager.GREEN_SUCCESS));
                    lblDbStatus.setText(res.message);
                    lblDbStatus.setForeground(ThemeManager.GREEN_SUCCESS);
                } else {
                    lblDbStatus.setIcon(IconUtils.getAlertIcon(14, ThemeManager.RED_PRIMARY));
                    lblDbStatus.setText("Database Offline: Check DB config");
                    lblDbStatus.setForeground(ThemeManager.RED_PRIMARY);
                }
            });
        }).start();
    }

    private void performLogin() {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword()).trim();

        if (username.isEmpty() || password.isEmpty()) {
            lblError.setText("Please enter username and password.");
            return;
        }

        lblError.setText("Authenticating...");

        new Thread(() -> {
            User user = userDAO.authenticate(username, password);
            SwingUtilities.invokeLater(() -> {
                if (user != null) {
                    lblError.setText("");
                    launchMainApp(user);
                } else {
                    lblError.setText("Invalid credentials! Try admin / admin123");
                }
            });
        }).start();
    }

    private void launchMainApp(User user) {
        dispose();
        SwingUtilities.invokeLater(() -> {
            MainFrame mainFrame = new MainFrame(user);
            mainFrame.setVisible(true);
        });
    }

    private void openCreateAccountDialog() {
        JDialog dlg = new JDialog(this, "Create New Account (Admin / Volunteer)", true);
        dlg.setSize(440, 460);
        dlg.setResizable(false);
        dlg.setLocationRelativeTo(this);
        dlg.setIconImage(IconUtils.getAppLogoImage(48));

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel lblHdr = new JLabel("Register New BDMS Account", IconUtils.getAppLogoIcon(28), SwingConstants.LEFT);
        lblHdr.setFont(ThemeManager.FONT_HEADER);
        lblHdr.setForeground(ThemeManager.RED_PRIMARY);
        lblHdr.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtFull = new JTextField();
        txtFull.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        JTextField txtNewUser = new JTextField();
        txtNewUser.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        JPasswordField txtNewPass = new JPasswordField();
        txtNewPass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        JComboBox<String> cmbRole = new JComboBox<>(new String[]{"Admin", "Volunteer"});
        cmbRole.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        JTextField txtNewEmail = new JTextField();
        txtNewEmail.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        JLabel lblRegErr = new JLabel(" ");
        lblRegErr.setFont(ThemeManager.FONT_SMALL);
        lblRegErr.setForeground(ThemeManager.RED_PRIMARY);

        panel.add(lblHdr);
        panel.add(Box.createVerticalStrut(12));
        panel.add(new JLabel("Full Name:"));
        panel.add(txtFull);
        panel.add(Box.createVerticalStrut(8));
        panel.add(new JLabel("Username / ID:"));
        panel.add(txtNewUser);
        panel.add(Box.createVerticalStrut(8));
        panel.add(new JLabel("Password (min 4 characters):"));
        panel.add(txtNewPass);
        panel.add(Box.createVerticalStrut(8));
        panel.add(new JLabel("Account Role:"));
        panel.add(cmbRole);
        panel.add(Box.createVerticalStrut(8));
        panel.add(new JLabel("Email (optional):"));
        panel.add(txtNewEmail);
        panel.add(Box.createVerticalStrut(8));
        panel.add(lblRegErr);
        panel.add(Box.createVerticalStrut(10));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        ModernButton btnCancel = new ModernButton("Cancel", ModernButton.Style.SECONDARY);
        btnCancel.addActionListener(e -> dlg.dispose());
        ModernButton btnSubmit = new ModernButton("Create Account", ModernButton.Style.PRIMARY, IconUtils.getCheckIcon(14, Color.WHITE));
        btnSubmit.addActionListener(e -> {
            String full = txtFull.getText().trim();
            String uname = txtNewUser.getText().trim();
            String pass = new String(txtNewPass.getPassword()).trim();
            String role = (String) cmbRole.getSelectedItem();
            String email = txtNewEmail.getText().trim();

            if (full.isEmpty() || uname.isEmpty() || pass.length() < 4) {
                lblRegErr.setText("Enter full name, username, and password (4+ chars).");
                return;
            }
            if (userDAO.usernameExists(uname)) {
                lblRegErr.setText("Username '" + uname + "' already exists.");
                return;
            }
            User newUser = new User(0, uname, pass, full, role, email, null);
            if (userDAO.registerUser(newUser)) {
                txtUsername.setText(uname);
                txtPassword.setText(pass);
                lblError.setForeground(ThemeManager.GREEN_SUCCESS);
                lblError.setText("Account created! Signing in as " + role + "...");
                dlg.dispose();
                performLogin();
            } else {
                lblRegErr.setText("Failed to create account. Check database connection.");
            }
        });
        btnRow.add(btnCancel);
        btnRow.add(btnSubmit);
        panel.add(btnRow);

        dlg.setContentPane(panel);
        dlg.setVisible(true);
    }
}
