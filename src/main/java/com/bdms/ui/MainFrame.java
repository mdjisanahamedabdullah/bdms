package com.bdms.ui;

import com.bdms.dao.BloodRequestDAO;
import com.bdms.dao.DBConnection;
import com.bdms.dao.DonationRecordDAO;
import com.bdms.dao.DonorDAO;
import com.bdms.model.BloodGroupCompatibility;
import com.bdms.model.BloodRequest;
import com.bdms.model.DonationRecord;
import com.bdms.model.Donor;
import com.bdms.model.User;
import com.bdms.service.DonorService;
import com.bdms.service.ExportService;
import com.bdms.service.KhulnaApiService;
import com.bdms.service.LocationService;
import com.bdms.service.SearchController;
import com.bdms.ui.components.CardPanel;
import com.bdms.ui.components.ModernButton;
import com.bdms.ui.components.StatCard;
import com.bdms.ui.components.StatusBadge;
import com.bdms.util.DateUtils;
import com.bdms.util.IconUtils;
import com.bdms.util.ThemeManager;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Main Application Window for Blood Donation Management System (BDMS).
 * Built according to Swing GUI Building instructions (JFrame container, JPanel,
 * JLabels, JTextFields, JButtons, ActionListeners, Event Handling, TitledBorders).
 * 
 * BDMS - Production-grade Swing GUI for voluntary blood donor registry and emergency dispatch.
 */
public class MainFrame extends JFrame {

    private final User currentUser;
    private final DonorDAO donorDAO = new DonorDAO();
    private final DonationRecordDAO donationDAO = new DonationRecordDAO();
    private final BloodRequestDAO requestDAO = new BloodRequestDAO();
    private final DonorService donorService = new DonorService(donorDAO);
    private final SearchController searchController = new SearchController(donorService);

    // Navigation Cards
    private CardLayout cardLayout;
    private JPanel mainContentArea;

    // Sidebar navigation buttons
    private JButton btnNavDashboard;
    private JButton btnNavDirectory;
    private JButton btnNavNearby;
    private JButton btnNavForm;
    private JButton btnNavEmergency;
    private JButton btnNavSerology;
    private JButton btnNavRequests;
    private JButton btnNavHistory;
    private JButton btnNavKhulnaApi;

    // Top Header Components
    private JLabel lblDbStatus;
    private JLabel lblUserBadge;
    private JLabel lblLiveWeatherPill;

    // Khulna Free API Panel
    private KhulnaApiPanel khulnaApiPanel;

    // Nearby Donor Radar Panel (10 km radius + dynamic Bangladesh location)
    private NearbyDonorRadarPanel nearbyRadarPanel;

    // Serological Antigen & Antibody Cross-Matching Panel
    private SerologyMatchPanel serologyMatchPanel;

    // --- Form Fields (JFrame Form / NetBeans Tutorial Components) ---
    private JTextField txtDonorId;
    private JTextField txtDonorCode;
    private JTextField txtName;
    private JComboBox<String> cmbBloodGroup;
    private JComboBox<String> cmbGender;
    private JSpinner spnAge;
    private JTextField txtPhone;
    private JTextField txtEmail;
    private JTextField txtCity;
    private JTextField txtAddress;
    private JTextField txtLastDonationDate;
    private JCheckBox chkAvailable;
    private JTextArea txtMedicalNotes;
    private JLabel lblFormStatus;

    // Form Action Buttons
    private ModernButton btnSaveDonor;
    private ModernButton btnUpdateDonor;
    private ModernButton btnClearForm;
    private ModernButton btnDeleteDonor;
    private ModernButton btnRecordDonation;

    // --- Directory / Search Panel Components ---
    private JTextField txtSearchQuery;
    private JComboBox<String> cmbFilterBlood;
    private JComboBox<String> cmbFilterCity;
    private JComboBox<String> cmbFilterEligibility;
    private JTable tblDonors;
    private DefaultTableModel donorTableModel;
    private JLabel lblTableCount;

    // --- Emergency Matcher Components ---
    private JComboBox<String> cmbEmergBlood;
    private JTextField txtEmergLocation;
    private JTable tblEmergMatches;
    private DefaultTableModel emergTableModel;
    private JLabel lblEmergCount;

    // --- Dashboard Stat Cards ---
    private StatCard cardTotalDonors;
    private StatCard cardEligibleDonors;
    private StatCard cardWaitingDonors;
    private StatCard cardActiveRequests;
    private JPanel pnlBloodGrid;
    private JTable tblRecentDonors;
    private DefaultTableModel recentTableModel;

    // --- Requests Components ---
    private JTable tblRequests;
    private DefaultTableModel requestsTableModel;

    // --- History Components ---
    private JTable tblHistory;
    private DefaultTableModel historyTableModel;

    public MainFrame(User user) {
        super("Blood Donation Management System (BDMS)");
        this.currentUser = (user != null) ? user : new User(0, "guest", "", "Guest User", "Viewer", "", null);

        initUI();
        refreshAllData();
    }

    private void initUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setIconImage(IconUtils.getAppLogoImage(64));
        setSize(1300, 840);
        setMinimumSize(new Dimension(1120, 720));
        setLocationRelativeTo(null);

        // Main layout container
        JPanel rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(ThemeManager.isDarkMode() ? new Color(30, 31, 34) : new Color(245, 247, 250));

        // 1. Build Top Header
        rootPanel.add(buildTopHeader(), BorderLayout.NORTH);

        // 2. Build Sidebar & Main Workspace
        JPanel workspace = new JPanel(new BorderLayout());
        workspace.setOpaque(false);
        workspace.add(buildSidebar(), BorderLayout.WEST);

        // Card layout for views
        cardLayout = new CardLayout();
        mainContentArea = new JPanel(cardLayout);
        mainContentArea.setOpaque(false);
        mainContentArea.setBorder(new EmptyBorder(12, 16, 16, 16));

        // Add sub-panels
        mainContentArea.add(buildDashboardPanel(), "DASHBOARD");
        mainContentArea.add(buildDirectoryPanel(), "DIRECTORY");
        mainContentArea.add(buildDonorFormPanel(), "FORM");
        mainContentArea.add(buildEmergencyMatcherPanel(), "EMERGENCY");
        mainContentArea.add(buildRequestsPanel(), "REQUESTS");
        mainContentArea.add(buildHistoryPanel(), "HISTORY");

        // Nearby Donor Radar (10 km Proximity & Live Location)
        nearbyRadarPanel = new NearbyDonorRadarPanel(this);
        mainContentArea.add(nearbyRadarPanel, "NEARBY");

        // Serological Antigen & Antibody Cross-Matching Engine
        serologyMatchPanel = new SerologyMatchPanel(this);
        mainContentArea.add(serologyMatchPanel, "SEROLOGY");

        // Live Free API Panel for Bangladesh Regional Data & Needed Hospitals
        khulnaApiPanel = new KhulnaApiPanel(this, () -> {
            cardLayout.show(mainContentArea, "REQUESTS");
            highlightNavButton(btnNavRequests);
            addNewBloodRequestDialog();
        });
        mainContentArea.add(khulnaApiPanel, "KHULNA_API");

        workspace.add(mainContentArea, BorderLayout.CENTER);
        rootPanel.add(workspace, BorderLayout.CENTER);

        setContentPane(rootPanel);

        // Setup NetBeans Menu Bar
        setJMenuBar(buildMenuBar());
    }

    // ====================================================================
    // TOP HEADER
    // ====================================================================
    private JPanel buildTopHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(ThemeManager.RED_PRIMARY);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));

        // Left Branding
        JPanel leftBrand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftBrand.setOpaque(false);

        JLabel lblLogo = new JLabel(IconUtils.getAppLogoIcon(32));
        JLabel lblTitle = new JLabel("BDMS");
        lblTitle.setFont(ThemeManager.FONT_HEADER);
        lblTitle.setForeground(Color.WHITE);

        JLabel lblSubtitle = new JLabel("| National Blood Network");
        lblSubtitle.setFont(ThemeManager.FONT_BODY);
        lblSubtitle.setForeground(new Color(255, 235, 238));

        leftBrand.add(lblLogo);
        leftBrand.add(lblTitle);
        leftBrand.add(lblSubtitle);

        // Right Actions (DB Status, Weather Pill, User Info, Theme Toggle, Exit)
        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightActions.setOpaque(false);

        // DB Status Indicator
        lblDbStatus = new JLabel("● MySQL Connected", SwingConstants.CENTER);
        lblDbStatus.setFont(ThemeManager.FONT_SMALL);
        lblDbStatus.setForeground(Color.WHITE);
        lblDbStatus.setOpaque(true);
        lblDbStatus.setBackground(new Color(46, 125, 50));
        lblDbStatus.setBorder(new EmptyBorder(4, 10, 4, 10));
        lblDbStatus.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblDbStatus.setToolTipText("Click to re-test XAMPP MySQL connection");
        lblDbStatus.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                checkDatabaseConnection();
            }
        });

        // Live Khulna Weather API Pill
        lblLiveWeatherPill = new JLabel("Khulna: --°C", IconUtils.getGlobeIcon(13, Color.WHITE), SwingConstants.CENTER);
        lblLiveWeatherPill.setIconTextGap(6);
        lblLiveWeatherPill.setFont(ThemeManager.FONT_SMALL);
        lblLiveWeatherPill.setForeground(Color.WHITE);
        lblLiveWeatherPill.setOpaque(true);
        lblLiveWeatherPill.setBackground(new Color(183, 28, 28));
        lblLiveWeatherPill.setBorder(new EmptyBorder(4, 10, 4, 10));
        lblLiveWeatherPill.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblLiveWeatherPill.setToolTipText("Live Khulna Weather from Open-Meteo API. Click to view regional details.");
        lblLiveWeatherPill.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                cardLayout.show(mainContentArea, "KHULNA_API");
                highlightNavButton(btnNavKhulnaApi);
            }
        });

        // Quick File Upload Button directly in Top Header
        ModernButton btnQuickUpload = new ModernButton("Upload File", ModernButton.Style.SECONDARY, IconUtils.getDownloadIcon(14, ThemeManager.isDarkMode() ? Color.WHITE : new Color(33, 33, 33)));
        btnQuickUpload.setFont(ThemeManager.FONT_SMALL);
        btnQuickUpload.setPreferredSize(new Dimension(125, 30));
        btnQuickUpload.setToolTipText("Directly upload Excel or PDF donor lists into MySQL without manual entry");
        btnQuickUpload.addActionListener(e -> openImportDialog());

        // Current User badge with subtle translucent pill styling
        lblUserBadge = new JLabel(currentUser.getFullName() + " (" + currentUser.getRole() + ")");
        lblUserBadge.setFont(ThemeManager.FONT_BODY_BOLD);
        lblUserBadge.setForeground(Color.WHITE);
        lblUserBadge.setOpaque(true);
        lblUserBadge.setBackground(new Color(255, 255, 255, 35));
        lblUserBadge.setBorder(new EmptyBorder(5, 10, 5, 10));

        // Theme Toggle Button
        ModernButton btnTheme = new ModernButton(ThemeManager.isDarkMode() ? "Light" : "Dark", ModernButton.Style.SECONDARY,
                IconUtils.getThemeIcon(14, ThemeManager.GRAY_MUTED, ThemeManager.isDarkMode()));
        btnTheme.setFont(ThemeManager.FONT_SMALL);
        btnTheme.setPreferredSize(new Dimension(96, 30));
        btnTheme.setToolTipText("Toggle Dark or Light interface appearance");
        btnTheme.addActionListener(e -> {
            ThemeManager.toggleTheme(this);
            btnTheme.setText(ThemeManager.isDarkMode() ? "Light" : "Dark");
            btnTheme.setIcon(IconUtils.getThemeIcon(14, ThemeManager.GRAY_MUTED, ThemeManager.isDarkMode()));
        });

        // Logout Button
        ModernButton btnLogout = new ModernButton("Sign Out", ModernButton.Style.DANGER);
        btnLogout.setFont(ThemeManager.FONT_SMALL);
        btnLogout.setPreferredSize(new Dimension(85, 30));
        btnLogout.setToolTipText("Sign out and return to BDMS login portal");
        btnLogout.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to sign out?", "Confirm Sign Out", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                dispose();
                new LoginFrame().setVisible(true);
            }
        });

        rightActions.add(lblDbStatus);
        rightActions.add(lblLiveWeatherPill);
        rightActions.add(btnQuickUpload);
        rightActions.add(lblUserBadge);
        rightActions.add(btnTheme);
        rightActions.add(btnLogout);

        header.add(leftBrand, BorderLayout.WEST);
        header.add(rightActions, BorderLayout.EAST);
        return header;
    }

    // ====================================================================
    // SIDEBAR NAVIGATION
    // ====================================================================
    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(238, 0));
        sidebar.setBackground(ThemeManager.isDarkMode() ? new Color(38, 40, 43) : Color.WHITE);
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, ThemeManager.isDarkMode() ? new Color(55, 57, 60) : ThemeManager.GRAY_BORDER),
                new EmptyBorder(15, 10, 15, 10)
        ));

        JLabel lblNav = new JLabel("NAVIGATION");
        lblNav.setFont(ThemeManager.FONT_SMALL);
        lblNav.setForeground(ThemeManager.GRAY_MUTED);
        lblNav.setBorder(new EmptyBorder(0, 10, 8, 0));

        Color navIconColor = ThemeManager.isDarkMode() ? Color.LIGHT_GRAY : new Color(71, 85, 105);
        btnNavDashboard = createSidebarButton("Dashboard", IconUtils.getDashboardIcon(16, navIconColor), "DASHBOARD");
        btnNavDirectory = createSidebarButton("Search Donors", IconUtils.getSearchIcon(16, navIconColor), "DIRECTORY");
        btnNavNearby = createSidebarButton("Nearby Radar (10 km)", IconUtils.getRadarIcon(16, navIconColor), "NEARBY");
        btnNavForm = createSidebarButton("Register / Edit", IconUtils.getEditIcon(16, navIconColor), "FORM");
        btnNavEmergency = createSidebarButton("Emergency Match", IconUtils.getAlertIcon(16, navIconColor), "EMERGENCY");
        btnNavSerology = createSidebarButton("Serological Match", IconUtils.getSerologyIcon(16, navIconColor), "SEROLOGY");
        btnNavRequests = createSidebarButton("Blood Requests", IconUtils.getHospitalIcon(16, navIconColor), "REQUESTS");
        btnNavHistory = createSidebarButton("Donation Log", IconUtils.getHistoryIcon(16, navIconColor), "HISTORY");
        btnNavKhulnaApi = createSidebarButton("Regional API Data", IconUtils.getGlobeIcon(16, navIconColor), "KHULNA_API");

        // Action button for direct Excel/PDF upload
        JButton btnNavUpload = new JButton("Upload File", IconUtils.getUploadIcon(16, navIconColor));
        btnNavUpload.setIconTextGap(10);
        btnNavUpload.setFont(ThemeManager.FONT_BODY_BOLD);
        btnNavUpload.setHorizontalAlignment(SwingConstants.LEFT);
        btnNavUpload.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btnNavUpload.setPreferredSize(new Dimension(218, 40));
        btnNavUpload.setFocusPainted(false);
        btnNavUpload.setBorderPainted(false);
        btnNavUpload.setContentAreaFilled(false);
        btnNavUpload.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnNavUpload.setBorder(new EmptyBorder(8, 12, 8, 12));
        btnNavUpload.setForeground(ThemeManager.isDarkMode() ? Color.LIGHT_GRAY : new Color(51, 65, 85));
        btnNavUpload.addActionListener(e -> openImportDialog());

        sidebar.add(lblNav);
        sidebar.add(btnNavDashboard);
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(btnNavDirectory);
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(btnNavNearby);
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(btnNavForm);
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(btnNavEmergency);
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(btnNavSerology);
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(btnNavRequests);
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(btnNavHistory);
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(btnNavKhulnaApi);
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(btnNavUpload);

        // Highlight dashboard by default
        highlightNavButton(btnNavDashboard);

        return sidebar;
    }

    private JButton createSidebarButton(String text, Icon icon, String cardName) {
        JButton btn = new JButton(text, icon);
        btn.setIconTextGap(10);
        btn.setFont(ThemeManager.FONT_BODY_BOLD);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setPreferredSize(new Dimension(218, 40));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 12, 8, 12));

        btn.addActionListener(e -> {
            cardLayout.show(mainContentArea, cardName);
            highlightNavButton(btn);
            if ("DASHBOARD".equals(cardName)) refreshDashboard();
            if ("DIRECTORY".equals(cardName)) applySearchFilter();
            if ("NEARBY".equals(cardName) && nearbyRadarPanel != null) nearbyRadarPanel.refreshRadar();
            if ("REQUESTS".equals(cardName)) loadBloodRequests();
            if ("HISTORY".equals(cardName)) loadDonationHistory();
            if ("SEROLOGY".equals(cardName) && serologyMatchPanel != null) serologyMatchPanel.runCrossMatch();
            if ("KHULNA_API".equals(cardName) && khulnaApiPanel != null) khulnaApiPanel.refreshLiveData();
        });

        return btn;
    }

    private void highlightNavButton(JButton activeBtn) {
        JButton[] all = {btnNavDashboard, btnNavDirectory, btnNavNearby, btnNavForm, btnNavEmergency, btnNavSerology, btnNavRequests, btnNavHistory, btnNavKhulnaApi};
        for (JButton b : all) {
            if (b == activeBtn) {
                b.setOpaque(true);
                b.setBackground(ThemeManager.RED_SOFT);
                b.setForeground(ThemeManager.RED_PRIMARY);
            } else {
                b.setOpaque(false);
                b.setForeground(ThemeManager.isDarkMode() ? Color.LIGHT_GRAY : new Color(60, 60, 60));
            }
        }
    }

    // ====================================================================
    // VIEW 1: DASHBOARD
    // ====================================================================
    private JPanel buildDashboardPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 15));
        panel.setOpaque(false);

        // Top Row: 4 Metric Cards
        JPanel statsGrid = new JPanel(new GridLayout(1, 4, 15, 0));
        statsGrid.setOpaque(false);

        cardTotalDonors = new StatCard("TOTAL DONORS", "0", "Registered in Database", IconUtils.getBloodDropIcon(20, ThemeManager.RED_PRIMARY), ThemeManager.RED_PRIMARY);
        cardEligibleDonors = new StatCard("ELIGIBLE TODAY", "0", "90+ days safe interval", IconUtils.getCheckIcon(20, ThemeManager.GREEN_SUCCESS), ThemeManager.GREEN_SUCCESS);
        cardWaitingDonors = new StatCard("IN SAFE GAP", "0", "Recently donated (<90d)", IconUtils.getBloodDropIcon(20, ThemeManager.ORANGE_WARNING), ThemeManager.ORANGE_WARNING);
        cardActiveRequests = new StatCard("URGENT REQUESTS", "0", "Hospital Pending", IconUtils.getAddIcon(20, ThemeManager.BLUE_INFO), ThemeManager.BLUE_INFO);

        statsGrid.add(cardTotalDonors);
        statsGrid.add(cardEligibleDonors);
        statsGrid.add(cardWaitingDonors);
        statsGrid.add(cardActiveRequests);

        panel.add(statsGrid, BorderLayout.NORTH);

        // Center Area: Blood Group Distribution & Quick Actions
        JPanel centerGrid = new JPanel(new GridLayout(1, 2, 15, 0));
        centerGrid.setOpaque(false);

        // Card 1: Blood Group Inventory Breakdown
        CardPanel pnlInventory = new CardPanel(16);
        pnlInventory.setLayout(new BorderLayout(0, 10));

        JPanel invHeader = new JPanel(new BorderLayout());
        invHeader.setOpaque(false);
        JLabel lblInvTitle = new JLabel("Blood Group Directory Overview");
        lblInvTitle.setFont(ThemeManager.FONT_SUBHEADER);
        ModernButton btnGoToRadar = new ModernButton("Nearby Radar (10 km)", ModernButton.Style.PRIMARY, IconUtils.getRadarIcon(14, Color.WHITE));
        btnGoToRadar.setFont(ThemeManager.FONT_SMALL);
        btnGoToRadar.addActionListener(e -> {
            cardLayout.show(mainContentArea, "NEARBY");
            highlightNavButton(btnNavNearby);
            if (nearbyRadarPanel != null) nearbyRadarPanel.refreshRadar();
        });
        invHeader.add(lblInvTitle, BorderLayout.WEST);
        invHeader.add(btnGoToRadar, BorderLayout.EAST);
        pnlInventory.add(invHeader, BorderLayout.NORTH);

        pnlBloodGrid = new JPanel(new GridLayout(2, 4, 10, 10));
        pnlBloodGrid.setOpaque(false);
        pnlInventory.add(pnlBloodGrid, BorderLayout.CENTER);

        // Card 2: Recent Donors Table
        CardPanel pnlRecent = new CardPanel(16);
        pnlRecent.setLayout(new BorderLayout(0, 10));

        JPanel recentHeader = new JPanel(new BorderLayout());
        recentHeader.setOpaque(false);
        JLabel lblRecentTitle = new JLabel("Recently Registered Donors");
        lblRecentTitle.setFont(ThemeManager.FONT_SUBHEADER);
        ModernButton btnGoToSearch = new ModernButton("View All Donors →", ModernButton.Style.OUTLINE);
        btnGoToSearch.setFont(ThemeManager.FONT_SMALL);
        btnGoToSearch.addActionListener(e -> {
            cardLayout.show(mainContentArea, "DIRECTORY");
            highlightNavButton(btnNavDirectory);
        });

        recentHeader.add(lblRecentTitle, BorderLayout.WEST);
        recentHeader.add(btnGoToSearch, BorderLayout.EAST);
        pnlRecent.add(recentHeader, BorderLayout.NORTH);

        recentTableModel = new DefaultTableModel(new String[]{"ID", "Name", "Blood", "City", "Phone", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tblRecentDonors = new JTable(recentTableModel);
        tblRecentDonors.setFillsViewportHeight(true);
        tblRecentDonors.getTableHeader().setFont(ThemeManager.FONT_BODY_BOLD);
        pnlRecent.add(new JScrollPane(tblRecentDonors), BorderLayout.CENTER);

        centerGrid.add(pnlInventory);
        centerGrid.add(pnlRecent);

        panel.add(centerGrid, BorderLayout.CENTER);
        return panel;
    }

    private void refreshDashboard() {
        new Thread(() -> {
            int total = donorDAO.getTotalDonorCount();
            int eligible = donorDAO.getEligibleDonorCount();
            int ineligible = donorDAO.getIneligibleDonorCount();
            int pendingRequests = requestDAO.getPendingCount();
            Map<String, Integer> bgMap = donorDAO.getBloodGroupDistribution();
            List<Donor> all = donorDAO.getAllDonors();

            SwingUtilities.invokeLater(() -> {
                cardTotalDonors.setValue(String.valueOf(total));
                cardEligibleDonors.setValue(String.valueOf(eligible));
                cardWaitingDonors.setValue(String.valueOf(ineligible));
                cardActiveRequests.setValue(String.valueOf(pendingRequests));

                // Rebuild Blood Group mini cards
                pnlBloodGrid.removeAll();
                for (Map.Entry<String, Integer> entry : bgMap.entrySet()) {
                    JPanel bgCard = new JPanel(new BorderLayout(5, 2));
                    bgCard.setBackground(ThemeManager.isDarkMode() ? new Color(50, 52, 55) : new Color(250, 250, 250));
                    bgCard.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(ThemeManager.isDarkMode() ? new Color(65, 68, 70) : ThemeManager.GRAY_BORDER, 1),
                            new EmptyBorder(8, 10, 8, 10)
                    ));

                    JLabel lblType = new JLabel(entry.getKey(), SwingConstants.CENTER);
                    lblType.setFont(new Font("Segoe UI", Font.BOLD, 16));
                    lblType.setForeground(ThemeManager.RED_PRIMARY);

                    JLabel lblCount = new JLabel(entry.getValue() + " Donors", SwingConstants.CENTER);
                    lblCount.setFont(ThemeManager.FONT_SMALL);
                    lblCount.setForeground(ThemeManager.GRAY_MUTED);

                    bgCard.add(lblType, BorderLayout.CENTER);
                    bgCard.add(lblCount, BorderLayout.SOUTH);

                    // Click to filter by blood group in directory
                    bgCard.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    bgCard.addMouseListener(new MouseAdapter() {
                        @Override
                        public void mouseClicked(MouseEvent e) {
                            cmbFilterBlood.setSelectedItem(entry.getKey());
                            cardLayout.show(mainContentArea, "DIRECTORY");
                            highlightNavButton(btnNavDirectory);
                            applySearchFilter();
                        }
                    });

                    pnlBloodGrid.add(bgCard);
                }
                pnlBloodGrid.revalidate();
                pnlBloodGrid.repaint();

                // Update recent donors table
                recentTableModel.setRowCount(0);
                int limit = Math.min(8, all.size());
                for (int i = 0; i < limit; i++) {
                    Donor d = all.get(i);
                    recentTableModel.addRow(new Object[]{
                            d.getDonorCode(),
                            d.getName(),
                            d.getBloodGroup(),
                            d.getCity(),
                            d.getPhone(),
                            d.isEligible() ? "Eligible" : "Safe Gap"
                    });
                }
            });
        }).start();
    }

    // ====================================================================
    // VIEW 2: DONOR DIRECTORY & SEARCH
    // ====================================================================
    private JPanel buildDirectoryPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);

        // Filter Bar Card
        CardPanel filterCard = new CardPanel(14);
        filterCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Keyword Search
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.35;
        JPanel pnlSearch = new JPanel(new BorderLayout(6, 0));
        pnlSearch.setOpaque(false);
        JLabel lblSearch = new JLabel("Search Donor:");
        lblSearch.setFont(ThemeManager.FONT_BODY_BOLD);
        txtSearchQuery = new JTextField();
        txtSearchQuery.setPreferredSize(new Dimension(200, 34));
        txtSearchQuery.putClientProperty("JTextField.placeholderText", "Name, phone, or location...");
        txtSearchQuery.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) { applySearchFilter(); }
        });
        pnlSearch.add(lblSearch, BorderLayout.NORTH);
        pnlSearch.add(txtSearchQuery, BorderLayout.CENTER);
        filterCard.add(pnlSearch, gbc);

        // Blood Group Filter
        gbc.gridx = 1; gbc.weightx = 0.15;
        JPanel pnlBg = new JPanel(new BorderLayout(6, 0));
        pnlBg.setOpaque(false);
        JLabel lblBg = new JLabel("Blood Group:");
        lblBg.setFont(ThemeManager.FONT_BODY_BOLD);
        cmbFilterBlood = new JComboBox<>(new String[]{"All", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"});
        cmbFilterBlood.setPreferredSize(new Dimension(100, 34));
        cmbFilterBlood.addActionListener(e -> applySearchFilter());
        pnlBg.add(lblBg, BorderLayout.NORTH);
        pnlBg.add(cmbFilterBlood, BorderLayout.CENTER);
        filterCard.add(pnlBg, gbc);

        // City Filter
        gbc.gridx = 2; gbc.weightx = 0.20;
        JPanel pnlCity = new JPanel(new BorderLayout(6, 0));
        pnlCity.setOpaque(false);
        JLabel lblCity = new JLabel("City / Location:");
        lblCity.setFont(ThemeManager.FONT_BODY_BOLD);
        cmbFilterCity = new JComboBox<>(new String[]{"All", "Khulna", "Dhaka", "Chittagong", "Rajshahi", "Sylhet", "Barisal", "Rangpur", "Mymensingh", "Bogra", "Comilla", "Jessore"});
        cmbFilterCity.setPreferredSize(new Dimension(140, 34));
        cmbFilterCity.addActionListener(e -> applySearchFilter());
        pnlCity.add(lblCity, BorderLayout.NORTH);
        pnlCity.add(cmbFilterCity, BorderLayout.CENTER);
        filterCard.add(pnlCity, gbc);

        // Eligibility Filter
        gbc.gridx = 3; gbc.weightx = 0.15;
        JPanel pnlEl = new JPanel(new BorderLayout(6, 0));
        pnlEl.setOpaque(false);
        JLabel lblEl = new JLabel("Eligibility:");
        lblEl.setFont(ThemeManager.FONT_BODY_BOLD);
        cmbFilterEligibility = new JComboBox<>(new String[]{"All Donors", "Eligible Now", "In Safe Gap (Waiting)"});
        cmbFilterEligibility.setPreferredSize(new Dimension(130, 34));
        cmbFilterEligibility.addActionListener(e -> applySearchFilter());
        pnlEl.add(lblEl, BorderLayout.NORTH);
        pnlEl.add(cmbFilterEligibility, BorderLayout.CENTER);
        filterCard.add(pnlEl, gbc);

        // Clear Filters & Export Buttons
        gbc.gridx = 4; gbc.weightx = 0.15;
        JPanel pnlBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pnlBtns.setOpaque(false);
        ModernButton btnReset = new ModernButton("Reset", ModernButton.Style.SECONDARY);
        btnReset.setPreferredSize(new Dimension(75, 34));
        btnReset.addActionListener(e -> {
            txtSearchQuery.setText("");
            cmbFilterBlood.setSelectedIndex(0);
            cmbFilterCity.setSelectedIndex(0);
            cmbFilterEligibility.setSelectedIndex(0);
            applySearchFilter();
        });

        ModernButton btnExport = new ModernButton("Export CSV", ModernButton.Style.SUCCESS);
        btnExport.setPreferredSize(new Dimension(105, 34));
        btnExport.addActionListener(e -> exportCurrentDonorsToCSV());

        pnlBtns.add(btnReset);
        pnlBtns.add(btnExport);
        filterCard.add(pnlBtns, gbc);

        panel.add(filterCard, BorderLayout.NORTH);

        // Table Card
        CardPanel tableCard = new CardPanel(14);
        tableCard.setLayout(new BorderLayout(0, 10));

        // Table Header summary & actions
        JPanel tableTop = new JPanel(new BorderLayout());
        tableTop.setOpaque(false);
        lblTableCount = new JLabel("Showing 0 donors");
        lblTableCount.setFont(ThemeManager.FONT_BODY_BOLD);

        JPanel quickActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        quickActions.setOpaque(false);

        ModernButton btnUploadDirect = new ModernButton("Upload File", ModernButton.Style.PRIMARY, IconUtils.getAddIcon(14, Color.WHITE));
        btnUploadDirect.setPreferredSize(new Dimension(125, 34));
        btnUploadDirect.setToolTipText("Directly upload Excel or PDF donor lists into database");
        btnUploadDirect.addActionListener(e -> openImportDialog());

        ModernButton btnViewCard = new ModernButton("Donor Pass", ModernButton.Style.OUTLINE, IconUtils.getCardIdIcon(14, ThemeManager.RED_PRIMARY));
        btnViewCard.setPreferredSize(new Dimension(120, 34));
        btnViewCard.setToolTipText("Preview and print digital donor pass");
        btnViewCard.addActionListener(e -> showDonorCardForSelected());

        ModernButton btnEditSelected = new ModernButton("Edit Donor", ModernButton.Style.SECONDARY, IconUtils.getEditIcon(14, ThemeManager.BLUE_INFO));
        btnEditSelected.setPreferredSize(new Dimension(115, 34));
        btnEditSelected.setToolTipText("Load selected donor into registration form for editing");
        btnEditSelected.addActionListener(e -> editSelectedDonorFromTable());

        ModernButton btnRecordSelected = new ModernButton("Record Donation", ModernButton.Style.SUCCESS, IconUtils.getCheckIcon(14, Color.WHITE));
        btnRecordSelected.setPreferredSize(new Dimension(150, 34));
        btnRecordSelected.setToolTipText("Record a successful blood donation today and start 90-day safe gap");
        btnRecordSelected.addActionListener(e -> recordDonationForSelectedDonor());

        ModernButton btnDeleteSelected = new ModernButton("Delete", ModernButton.Style.DANGER, IconUtils.getTrashIcon(14, Color.WHITE));
        btnDeleteSelected.setPreferredSize(new Dimension(95, 34));
        btnDeleteSelected.setToolTipText("Remove selected donor from database");
        btnDeleteSelected.addActionListener(e -> deleteSelectedDonorFromTable());

        quickActions.add(btnUploadDirect);
        quickActions.add(btnViewCard);
        quickActions.add(btnEditSelected);
        quickActions.add(btnRecordSelected);
        quickActions.add(btnDeleteSelected);

        tableTop.add(lblTableCount, BorderLayout.WEST);
        tableTop.add(quickActions, BorderLayout.EAST);
        tableCard.add(tableTop, BorderLayout.NORTH);

        // JTable setup
        String[] cols = {"ID", "Code", "Name", "Blood", "Gender", "Age", "Phone", "City", "Last Donation", "Safe Gap Status", "Available"};
        donorTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tblDonors = new JTable(donorTableModel);
        tblDonors.setFillsViewportHeight(true);
        tblDonors.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblDonors.setAutoCreateRowSorter(true);

        // Custom Cell Renderer for Eligibility Status & Blood Group
        tblDonors.getColumnModel().getColumn(3).setCellRenderer(new BloodGroupRenderer());
        tblDonors.getColumnModel().getColumn(9).setCellRenderer(new EligibilityStatusRenderer());

        // Double-click row to open in form for editing
        tblDonors.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    editSelectedDonorFromTable();
                }
            }
        });

        tableCard.add(new JScrollPane(tblDonors), BorderLayout.CENTER);
        panel.add(tableCard, BorderLayout.CENTER);

        return panel;
    }

    private void applySearchFilter() {
        String keyword = txtSearchQuery.getText().trim();
        String blood = (String) cmbFilterBlood.getSelectedItem();
        String city = (String) cmbFilterCity.getSelectedItem();
        int elIdx = cmbFilterEligibility.getSelectedIndex();
        String eligibility = elIdx == 1 ? "ELIGIBLE" : (elIdx == 2 ? "INELIGIBLE" : "ALL");

        new Thread(() -> {
            List<Donor> results = searchController.performSearch(blood, city, keyword, eligibility);
            SwingUtilities.invokeLater(() -> {
                donorTableModel.setRowCount(0);
                for (Donor d : results) {
                    donorTableModel.addRow(new Object[]{
                            d.getId(),
                            d.getDonorCode(),
                            d.getName(),
                            d.getBloodGroup(),
                            d.getGender(),
                            d.getAge(),
                            d.getPhone(),
                            d.getCity(),
                            DateUtils.formatDisplay(d.getLastDonationDate()),
                            d.getEligibilityStatusText(),
                            d.isAvailable() ? "Yes" : "No"
                    });
                }
                lblTableCount.setText("Showing " + results.size() + " donor" + (results.size() == 1 ? "" : "s") + " (matched criteria)");
            });
        }).start();
    }

    private void editSelectedDonorFromTable() {
        int selectedRow = tblDonors.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a donor from the table to edit.", "Selection Required", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int modelRow = tblDonors.convertRowIndexToModel(selectedRow);
        int donorId = (int) donorTableModel.getValueAt(modelRow, 0);

        new Thread(() -> {
            Donor donor = donorDAO.getDonorById(donorId);
            SwingUtilities.invokeLater(() -> {
                if (donor != null) {
                    populateFormWithDonor(donor);
                    cardLayout.show(mainContentArea, "FORM");
                    highlightNavButton(btnNavForm);
                }
            });
        }).start();
    }

    private void deleteSelectedDonorFromTable() {
        int selectedRow = tblDonors.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a donor from the table to delete.", "Selection Required", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int modelRow = tblDonors.convertRowIndexToModel(selectedRow);
        int donorId = (int) donorTableModel.getValueAt(modelRow, 0);
        String donorName = (String) donorTableModel.getValueAt(modelRow, 2);

        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete donor: " + donorName + " (ID: " + donorId + ")?\nThis will remove their history records.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            new Thread(() -> {
                boolean ok = donorService.deleteDonor(donorId);
                SwingUtilities.invokeLater(() -> {
                    if (ok) {
                        JOptionPane.showMessageDialog(this, "Donor removed successfully.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                        applySearchFilter();
                        refreshDashboard();
                    } else {
                        JOptionPane.showMessageDialog(this, "Failed to delete donor.", "Error", JOptionPane.ERROR_MESSAGE);
                    }
                });
            }).start();
        }
    }

    private void recordDonationForSelectedDonor() {
        int selectedRow = tblDonors.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a donor to record a donation.", "Selection Required", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int modelRow = tblDonors.convertRowIndexToModel(selectedRow);
        int donorId = (int) donorTableModel.getValueAt(modelRow, 0);
        String donorName = (String) donorTableModel.getValueAt(modelRow, 2);
        String bloodGroup = (String) donorTableModel.getValueAt(modelRow, 3);

        JTextField txtHospital = new JTextField("Khulna Medical College Hospital (KMCH)");
        JTextField txtRecipient = new JTextField();
        JSpinner spnUnits = new JSpinner(new SpinnerNumberModel(1, 1, 5, 1));
        JTextField txtRemarks = new JTextField("Emergency patient support");

        JPanel pnl = new JPanel(new GridLayout(4, 2, 8, 8));
        pnl.add(new JLabel("Hospital / Blood Bank:"));
        pnl.add(txtHospital);
        pnl.add(new JLabel("Patient / Recipient Name:"));
        pnl.add(txtRecipient);
        pnl.add(new JLabel("Units (Bags):"));
        pnl.add(spnUnits);
        pnl.add(new JLabel("Remarks:"));
        pnl.add(txtRemarks);

        int res = JOptionPane.showConfirmDialog(this, pnl, "Record Blood Donation for " + donorName + " (" + bloodGroup + ")", JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION) {
            DonationRecord rec = new DonationRecord();
            rec.setDonorId(donorId);
            rec.setDonorName(donorName);
            rec.setBloodGroup(bloodGroup);
            rec.setDonationDate(LocalDate.now());
            rec.setHospitalName(txtHospital.getText().trim());
            rec.setRecipientName(txtRecipient.getText().trim().isEmpty() ? "Anonymous Emergency Patient" : txtRecipient.getText().trim());
            rec.setUnitsDonated((int) spnUnits.getValue());
            rec.setRemarks(txtRemarks.getText().trim());

            new Thread(() -> {
                boolean ok = donationDAO.recordDonation(rec);
                SwingUtilities.invokeLater(() -> {
                    if (ok) {
                        JOptionPane.showMessageDialog(this, "Donation recorded successfully!\nDonor safe gap period has been activated for 90 days.", "Success", JOptionPane.INFORMATION_MESSAGE);
                        applySearchFilter();
                        refreshDashboard();
                    } else {
                        JOptionPane.showMessageDialog(this, "Failed to record donation.", "Error", JOptionPane.ERROR_MESSAGE);
                    }
                });
            }).start();
        }
    }

    private void exportCurrentDonorsToCSV() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("BDMS_Donors_Export_" + LocalDate.now() + ".csv"));
        int ret = chooser.showSaveDialog(this);
        if (ret == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            new Thread(() -> {
                List<Donor> currentList = donorDAO.getAllDonors();
                boolean ok = ExportService.exportDonorsToCSV(currentList, file);
                SwingUtilities.invokeLater(() -> {
                    if (ok) {
                        JOptionPane.showMessageDialog(this, "Successfully exported " + currentList.size() + " donors to:\n" + file.getAbsolutePath(), "Export Complete", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(this, "Failed to export CSV file.", "Export Error", JOptionPane.ERROR_MESSAGE);
                    }
                });
            }).start();
        }
    }

    // ====================================================================
    // VIEW 3: DONOR REGISTRATION & EDIT FORM (Per NetBeans Tutorial PDF)
    // ====================================================================
    private JPanel buildDonorFormPanel() {
        JPanel outerPanel = new JPanel(new BorderLayout());
        outerPanel.setOpaque(false);

        // Card container for form
        CardPanel card = new CardPanel(20);
        card.setLayout(new BorderLayout(0, 15));

        // Form Title / Header
        JPanel formHeader = new JPanel(new BorderLayout());
        formHeader.setOpaque(false);
        JLabel lblHeading = new JLabel("Donor Registration & Profile Editor");
        lblHeading.setFont(ThemeManager.FONT_HEADER);
        lblHeading.setForeground(ThemeManager.RED_PRIMARY);

        lblFormStatus = new JLabel("Ready. Register a new donor or select an existing one to update.");
        lblFormStatus.setFont(ThemeManager.FONT_SMALL);
        lblFormStatus.setForeground(ThemeManager.GRAY_MUTED);

        formHeader.add(lblHeading, BorderLayout.NORTH);
        formHeader.add(lblFormStatus, BorderLayout.SOUTH);
        card.add(formHeader, BorderLayout.NORTH);

        // Main Fields Container with TitledBorder per NetBeans Tutorial PDF Exercise 2
        JPanel fieldsPanel = new JPanel(new GridBagLayout());
        fieldsPanel.setOpaque(false);
        TitledBorder titledBorder = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(ThemeManager.isDarkMode() ? new Color(60, 63, 65) : ThemeManager.GRAY_BORDER, 1),
                " Donor Information & Medical Details ",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                ThemeManager.FONT_SUBHEADER,
                ThemeManager.RED_PRIMARY
        );
        fieldsPanel.setBorder(BorderFactory.createCompoundBorder(titledBorder, new EmptyBorder(15, 20, 15, 20)));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 10, 6, 10);
        g.fill = GridBagConstraints.HORIZONTAL;

        // Hidden / Read-only ID and Code
        txtDonorId = new JTextField();
        txtDonorId.setVisible(false);
        txtDonorCode = new JTextField("Auto-generated");
        txtDonorCode.setEditable(false);
        txtDonorCode.setFont(ThemeManager.FONT_BODY);

        // Row 0: Donor Code & Blood Group
        g.gridx = 0; g.gridy = 0; g.weightx = 0.15;
        fieldsPanel.add(createFormLabel("Donor Code:"), g);
        g.gridx = 1; g.gridy = 0; g.weightx = 0.35;
        fieldsPanel.add(txtDonorCode, g);

        g.gridx = 2; g.gridy = 0; g.weightx = 0.15;
        fieldsPanel.add(createFormLabel("Blood Group (*):"), g);
        g.gridx = 3; g.gridy = 0; g.weightx = 0.35;
        cmbBloodGroup = new JComboBox<>(new String[]{"O+", "A+", "B+", "AB+", "O-", "A-", "B-", "AB-"});
        cmbBloodGroup.setFont(ThemeManager.FONT_BODY_BOLD);
        cmbBloodGroup.setPreferredSize(new Dimension(150, 36));
        fieldsPanel.add(cmbBloodGroup, g);

        // Row 1: Full Name & Gender
        g.gridx = 0; g.gridy = 1; g.weightx = 0.15;
        fieldsPanel.add(createFormLabel("Full Name (*):"), g);
        g.gridx = 1; g.gridy = 1; g.weightx = 0.35;
        txtName = new JTextField();
        txtName.setFont(ThemeManager.FONT_BODY);
        txtName.setPreferredSize(new Dimension(200, 36));
        fieldsPanel.add(txtName, g);

        g.gridx = 2; g.gridy = 1; g.weightx = 0.15;
        fieldsPanel.add(createFormLabel("Gender (*):"), g);
        g.gridx = 3; g.gridy = 1; g.weightx = 0.35;
        cmbGender = new JComboBox<>(new String[]{"Male", "Female", "Other"});
        cmbGender.setPreferredSize(new Dimension(150, 36));
        fieldsPanel.add(cmbGender, g);

        // Row 2: Age & Phone
        g.gridx = 0; g.gridy = 2; g.weightx = 0.15;
        fieldsPanel.add(createFormLabel("Age (18-65):"), g);
        g.gridx = 1; g.gridy = 2; g.weightx = 0.35;
        spnAge = new JSpinner(new SpinnerNumberModel(24, 18, 65, 1));
        spnAge.setPreferredSize(new Dimension(100, 36));
        fieldsPanel.add(spnAge, g);

        g.gridx = 2; g.gridy = 2; g.weightx = 0.15;
        fieldsPanel.add(createFormLabel("Contact Phone (*):"), g);
        g.gridx = 3; g.gridy = 2; g.weightx = 0.35;
        txtPhone = new JTextField();
        txtPhone.setFont(ThemeManager.FONT_BODY);
        txtPhone.setPreferredSize(new Dimension(200, 36));
        txtPhone.putClientProperty("JTextField.placeholderText", "e.g. 01711223344");
        fieldsPanel.add(txtPhone, g);

        // Row 3: Email & City
        g.gridx = 0; g.gridy = 3; g.weightx = 0.15;
        fieldsPanel.add(createFormLabel("Email Address:"), g);
        g.gridx = 1; g.gridy = 3; g.weightx = 0.35;
        txtEmail = new JTextField();
        txtEmail.setFont(ThemeManager.FONT_BODY);
        txtEmail.setPreferredSize(new Dimension(200, 36));
        fieldsPanel.add(txtEmail, g);

        g.gridx = 2; g.gridy = 3; g.weightx = 0.15;
        fieldsPanel.add(createFormLabel("City / District (*):"), g);
        g.gridx = 3; g.gridy = 3; g.weightx = 0.35;
        txtCity = new JTextField("Khulna");
        txtCity.setFont(ThemeManager.FONT_BODY);
        txtCity.setPreferredSize(new Dimension(200, 36));
        fieldsPanel.add(txtCity, g);

        // Row 4: Address & Last Donation Date
        g.gridx = 0; g.gridy = 4; g.weightx = 0.15;
        fieldsPanel.add(createFormLabel("Street Address / Area:"), g);
        g.gridx = 1; g.gridy = 4; g.weightx = 0.35;
        txtAddress = new JTextField();
        txtAddress.setFont(ThemeManager.FONT_BODY);
        txtAddress.setPreferredSize(new Dimension(200, 36));
        fieldsPanel.add(txtAddress, g);

        g.gridx = 2; g.gridy = 4; g.weightx = 0.15;
        fieldsPanel.add(createFormLabel("Last Donation Date:"), g);
        g.gridx = 3; g.gridy = 4; g.weightx = 0.35;
        JPanel pnlDate = new JPanel(new BorderLayout(6, 0));
        pnlDate.setOpaque(false);
        txtLastDonationDate = new JTextField();
        txtLastDonationDate.setFont(ThemeManager.FONT_BODY);
        txtLastDonationDate.setPreferredSize(new Dimension(140, 36));
        txtLastDonationDate.putClientProperty("JTextField.placeholderText", "YYYY-MM-DD or leave blank");
        ModernButton btnToday = new ModernButton("Today", ModernButton.Style.SECONDARY);
        btnToday.setFont(ThemeManager.FONT_SMALL);
        btnToday.addActionListener(e -> txtLastDonationDate.setText(LocalDate.now().toString()));
        pnlDate.add(txtLastDonationDate, BorderLayout.CENTER);
        pnlDate.add(btnToday, BorderLayout.EAST);
        fieldsPanel.add(pnlDate, g);

        // Row 5: Availability & Notes
        g.gridx = 0; g.gridy = 5; g.weightx = 0.15;
        fieldsPanel.add(createFormLabel("Availability Status:"), g);
        g.gridx = 1; g.gridy = 5; g.weightx = 0.35;
        chkAvailable = new JCheckBox("Currently Available for Donation Calls", true);
        chkAvailable.setFont(ThemeManager.FONT_BODY_BOLD);
        chkAvailable.setOpaque(false);
        fieldsPanel.add(chkAvailable, g);

        g.gridx = 2; g.gridy = 5; g.weightx = 0.15;
        fieldsPanel.add(createFormLabel("Medical / General Notes:"), g);
        g.gridx = 3; g.gridy = 5; g.weightx = 0.35;
        txtMedicalNotes = new JTextArea(2, 20);
        txtMedicalNotes.setFont(ThemeManager.FONT_BODY);
        txtMedicalNotes.setLineWrap(true);
        fieldsPanel.add(new JScrollPane(txtMedicalNotes), g);

        card.add(fieldsPanel, BorderLayout.CENTER);

        // Bottom Action Buttons per PDF Exercise 3
        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        buttonBar.setOpaque(false);

        btnSaveDonor = new ModernButton("Save New Donor", ModernButton.Style.PRIMARY, IconUtils.getAddIcon(16, Color.WHITE));
        btnSaveDonor.setPreferredSize(new Dimension(160, 40));
        btnSaveDonor.addActionListener(e -> saveNewDonor());

        btnUpdateDonor = new ModernButton("Update Donor", ModernButton.Style.PRIMARY, IconUtils.getEditIcon(16, Color.WHITE));
        btnUpdateDonor.setPreferredSize(new Dimension(145, 40));
        btnUpdateDonor.setEnabled(false);
        btnUpdateDonor.addActionListener(e -> updateExistingDonor());

        btnClearForm = new ModernButton("Clear Form", ModernButton.Style.SECONDARY, IconUtils.getRefreshIcon(16, ThemeManager.isDarkMode() ? Color.WHITE : new Color(40, 40, 40)));
        btnClearForm.setPreferredSize(new Dimension(125, 40));
        btnClearForm.addActionListener(e -> clearDonorForm());

        btnDeleteDonor = new ModernButton("Delete", ModernButton.Style.DANGER, IconUtils.getTrashIcon(16, Color.WHITE));
        btnDeleteDonor.setPreferredSize(new Dimension(110, 40));
        btnDeleteDonor.setEnabled(false);
        btnDeleteDonor.addActionListener(e -> deleteCurrentDonorFromForm());

        btnRecordDonation = new ModernButton("Record Donation", ModernButton.Style.SUCCESS, IconUtils.getCheckIcon(16, Color.WHITE));
        btnRecordDonation.setPreferredSize(new Dimension(165, 40));
        btnRecordDonation.setEnabled(false);
        btnRecordDonation.addActionListener(e -> recordDonationFromForm());

        buttonBar.add(btnRecordDonation);
        buttonBar.add(btnDeleteDonor);
        buttonBar.add(btnClearForm);
        buttonBar.add(btnUpdateDonor);
        buttonBar.add(btnSaveDonor);

        card.add(buttonBar, BorderLayout.SOUTH);
        outerPanel.add(card, BorderLayout.CENTER);
        return outerPanel;
    }

    private JLabel createFormLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(ThemeManager.FONT_BODY_BOLD);
        return l;
    }

    private void clearDonorForm() {
        txtDonorId.setText("");
        txtDonorCode.setText("Auto-generated");
        txtName.setText("");
        cmbBloodGroup.setSelectedIndex(0);
        cmbGender.setSelectedIndex(0);
        spnAge.setValue(24);
        txtPhone.setText("");
        txtEmail.setText("");
        txtCity.setText("Khulna");
        txtAddress.setText("");
        txtLastDonationDate.setText("");
        chkAvailable.setSelected(true);
        txtMedicalNotes.setText("");

        btnSaveDonor.setEnabled(true);
        btnUpdateDonor.setEnabled(false);
        btnDeleteDonor.setEnabled(false);
        btnRecordDonation.setEnabled(false);

        lblFormStatus.setText("Form cleared. Ready for new donor registration.");
        lblFormStatus.setForeground(ThemeManager.GRAY_MUTED);
    }

    private void populateFormWithDonor(Donor donor) {
        txtDonorId.setText(String.valueOf(donor.getId()));
        txtDonorCode.setText(donor.getDonorCode());
        txtName.setText(donor.getName());
        cmbBloodGroup.setSelectedItem(donor.getBloodGroup());
        cmbGender.setSelectedItem(donor.getGender());
        spnAge.setValue(donor.getAge());
        txtPhone.setText(donor.getPhone());
        txtEmail.setText(donor.getEmail() != null ? donor.getEmail() : "");
        txtCity.setText(donor.getCity());
        txtAddress.setText(donor.getAddress() != null ? donor.getAddress() : "");
        txtLastDonationDate.setText(donor.getLastDonationDate() != null ? donor.getLastDonationDate().toString() : "");
        chkAvailable.setSelected(donor.isAvailable());
        txtMedicalNotes.setText(donor.getMedicalNotes() != null ? donor.getMedicalNotes() : "");

        btnSaveDonor.setEnabled(false);
        btnUpdateDonor.setEnabled(true);
        btnDeleteDonor.setEnabled(true);
        btnRecordDonation.setEnabled(true);

        lblFormStatus.setText("Editing Donor: " + donor.getName() + " (" + donor.getDonorCode() + ") - " + donor.getEligibilityStatusText());
        lblFormStatus.setForeground(ThemeManager.BLUE_INFO);
    }

    private void saveNewDonor() {
        Donor donor = extractDonorFromForm();
        if (donor == null) return;

        DonorService.ValidationResult val = donorService.validateDonor(donor);
        if (!val.valid) {
            JOptionPane.showMessageDialog(this, val.message, "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        new Thread(() -> {
            boolean ok = donorService.registerDonor(donor);
            SwingUtilities.invokeLater(() -> {
                if (ok) {
                    JOptionPane.showMessageDialog(this, "Donor " + donor.getName() + " registered successfully with Code: " + donor.getDonorCode(), "Registration Successful", JOptionPane.INFORMATION_MESSAGE);
                    clearDonorForm();
                    refreshDashboard();
                    applySearchFilter();
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to register donor. Please check MySQL database.", "Database Error", JOptionPane.ERROR_MESSAGE);
                }
            });
        }).start();
    }

    private void updateExistingDonor() {
        String idStr = txtDonorId.getText().trim();
        if (idStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No donor selected to update.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Donor donor = extractDonorFromForm();
        if (donor == null) return;
        donor.setId(Integer.parseInt(idStr));
        donor.setDonorCode(txtDonorCode.getText().trim());

        DonorService.ValidationResult val = donorService.validateDonor(donor);
        if (!val.valid) {
            JOptionPane.showMessageDialog(this, val.message, "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        new Thread(() -> {
            boolean ok = donorService.updateDonor(donor);
            SwingUtilities.invokeLater(() -> {
                if (ok) {
                    JOptionPane.showMessageDialog(this, "Donor details updated successfully!", "Updated", JOptionPane.INFORMATION_MESSAGE);
                    refreshDashboard();
                    applySearchFilter();
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to update donor details.", "Database Error", JOptionPane.ERROR_MESSAGE);
                }
            });
        }).start();
    }

    private void deleteCurrentDonorFromForm() {
        String idStr = txtDonorId.getText().trim();
        if (idStr.isEmpty()) return;
        int id = Integer.parseInt(idStr);
        String name = txtName.getText().trim();

        int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete donor " + name + " (ID: " + id + ")?", "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            new Thread(() -> {
                boolean ok = donorService.deleteDonor(id);
                SwingUtilities.invokeLater(() -> {
                    if (ok) {
                        JOptionPane.showMessageDialog(this, "Donor deleted successfully.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                        clearDonorForm();
                        refreshDashboard();
                        applySearchFilter();
                    } else {
                        JOptionPane.showMessageDialog(this, "Failed to delete donor.", "Error", JOptionPane.ERROR_MESSAGE);
                    }
                });
            }).start();
        }
    }

    private void recordDonationFromForm() {
        String idStr = txtDonorId.getText().trim();
        if (idStr.isEmpty()) return;
        int donorId = Integer.parseInt(idStr);
        String donorName = txtName.getText().trim();
        String bloodGroup = (String) cmbBloodGroup.getSelectedItem();

        JTextField txtHospital = new JTextField("Khulna Medical College Hospital (KMCH)");
        JTextField txtRecipient = new JTextField();
        JSpinner spnUnits = new JSpinner(new SpinnerNumberModel(1, 1, 5, 1));
        JTextField txtRemarks = new JTextField("Voluntary blood donation");

        JPanel pnl = new JPanel(new GridLayout(4, 2, 8, 8));
        pnl.add(new JLabel("Hospital / Center:"));
        pnl.add(txtHospital);
        pnl.add(new JLabel("Recipient / Patient:"));
        pnl.add(txtRecipient);
        pnl.add(new JLabel("Units (Bags):"));
        pnl.add(spnUnits);
        pnl.add(new JLabel("Remarks:"));
        pnl.add(txtRemarks);

        int res = JOptionPane.showConfirmDialog(this, pnl, "Record Donation for " + donorName, JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION) {
            DonationRecord rec = new DonationRecord();
            rec.setDonorId(donorId);
            rec.setDonorName(donorName);
            rec.setBloodGroup(bloodGroup);
            rec.setDonationDate(LocalDate.now());
            rec.setHospitalName(txtHospital.getText().trim());
            rec.setRecipientName(txtRecipient.getText().trim().isEmpty() ? "Anonymous" : txtRecipient.getText().trim());
            rec.setUnitsDonated((int) spnUnits.getValue());
            rec.setRemarks(txtRemarks.getText().trim());

            new Thread(() -> {
                boolean ok = donationDAO.recordDonation(rec);
                SwingUtilities.invokeLater(() -> {
                    if (ok) {
                        JOptionPane.showMessageDialog(this, "Donation recorded successfully!\nDonor marked safe-gap for 90 days.", "Recorded", JOptionPane.INFORMATION_MESSAGE);
                        txtLastDonationDate.setText(LocalDate.now().toString());
                        chkAvailable.setSelected(false);
                        refreshDashboard();
                        applySearchFilter();
                    }
                });
            }).start();
        }
    }

    private Donor extractDonorFromForm() {
        Donor donor = new Donor();
        donor.setName(txtName.getText().trim());
        donor.setBloodGroup((String) cmbBloodGroup.getSelectedItem());
        donor.setGender((String) cmbGender.getSelectedItem());
        donor.setAge((int) spnAge.getValue());
        donor.setPhone(txtPhone.getText().trim());
        donor.setEmail(txtEmail.getText().trim());
        donor.setCity(txtCity.getText().trim());
        donor.setAddress(txtAddress.getText().trim());
        donor.setAvailable(chkAvailable.isSelected());
        donor.setMedicalNotes(txtMedicalNotes.getText().trim());

        String dateStr = txtLastDonationDate.getText().trim();
        if (!dateStr.isEmpty()) {
            LocalDate d = DateUtils.parseIso(dateStr);
            if (d == null) {
                JOptionPane.showMessageDialog(this, "Invalid Date format! Expected YYYY-MM-DD (e.g. 2026-05-15).", "Date Error", JOptionPane.ERROR_MESSAGE);
                return null;
            }
            donor.setLastDonationDate(d);
        } else {
            donor.setLastDonationDate(null);
        }

        return donor;
    }

    // ====================================================================
    // VIEW 4: EMERGENCY BLOOD MATCH FINDER
    // ====================================================================
    private JPanel buildEmergencyMatcherPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 15));
        panel.setOpaque(false);

        // Header Alert Banner
        CardPanel alertCard = new CardPanel(16);
        alertCard.setLayout(new BorderLayout(15, 0));
        alertCard.setCustomBackground(ThemeManager.isDarkMode() ? new Color(55, 30, 30) : new Color(255, 240, 240));

        JLabel lblEmergIcon = new JLabel(IconUtils.getBloodDropIcon(36, ThemeManager.RED_PRIMARY));
        JPanel alertText = new JPanel(new GridLayout(2, 1, 0, 4));
        alertText.setOpaque(false);
        JLabel lblAlertTitle = new JLabel("EMERGENCY BLOOD MATCH FINDER (LIFE-SAVING PROTOCOL)");
        lblAlertTitle.setFont(ThemeManager.FONT_HEADER);
        lblAlertTitle.setForeground(ThemeManager.RED_PRIMARY);
        JLabel lblAlertSub = new JLabel("Instantly evaluates transfusion compatibility matrices (WHO guidelines) and finds currently eligible donors in proximity.");
        lblAlertSub.setFont(ThemeManager.FONT_SMALL);

        alertText.add(lblAlertTitle);
        alertText.add(lblAlertSub);
        alertCard.add(lblEmergIcon, BorderLayout.WEST);
        alertCard.add(alertText, BorderLayout.CENTER);

        panel.add(alertCard, BorderLayout.NORTH);

        // Center: Query controls + Matches Table
        JPanel centerPanel = new JPanel(new BorderLayout(0, 12));
        centerPanel.setOpaque(false);

        // Input Card
        CardPanel inputCard = new CardPanel(14);
        inputCard.setLayout(new FlowLayout(FlowLayout.LEFT, 15, 6));

        JLabel lblPatientBg = new JLabel("Patient Blood Group Needed:");
        lblPatientBg.setFont(ThemeManager.FONT_BODY_BOLD);
        cmbEmergBlood = new JComboBox<>(new String[]{"O-", "O+", "A-", "A+", "B-", "B+", "AB-", "AB+"});
        cmbEmergBlood.setPreferredSize(new Dimension(100, 36));
        cmbEmergBlood.setFont(ThemeManager.FONT_BODY_BOLD);

        JLabel lblLoc = new JLabel("Hospital City / Area:");
        lblLoc.setFont(ThemeManager.FONT_BODY_BOLD);
        txtEmergLocation = new JTextField("Khulna", 12);
        txtEmergLocation.setPreferredSize(new Dimension(140, 36));

        ModernButton btnFind = new ModernButton("FIND COMPATIBLE DONORS", ModernButton.Style.PRIMARY, IconUtils.getBloodDropIcon(16, Color.WHITE));
        btnFind.setPreferredSize(new Dimension(225, 38));
        btnFind.setToolTipText("Search compatible donors matching transfusion compatibility rules");
        btnFind.addActionListener(e -> findEmergencyMatches());

        ModernButton btnOpenRadar = new ModernButton("10 km Radar", ModernButton.Style.SECONDARY, IconUtils.getLocationPinIcon(14, ThemeManager.RED_PRIMARY));
        btnOpenRadar.setPreferredSize(new Dimension(135, 38));
        btnOpenRadar.setToolTipText("Open Nearby Donor Radar to scan donors within 10 km on GPS map");
        btnOpenRadar.addActionListener(e -> {
            cardLayout.show(mainContentArea, "NEARBY");
            highlightNavButton(btnNavNearby);
            if (nearbyRadarPanel != null) nearbyRadarPanel.refreshRadar();
        });

        inputCard.add(lblPatientBg);
        inputCard.add(cmbEmergBlood);
        inputCard.add(Box.createHorizontalStrut(8));
        inputCard.add(lblLoc);
        inputCard.add(txtEmergLocation);
        inputCard.add(Box.createHorizontalStrut(8));
        inputCard.add(btnFind);
        inputCard.add(btnOpenRadar);

        centerPanel.add(inputCard, BorderLayout.NORTH);

        // Results Card
        CardPanel resultCard = new CardPanel(14);
        resultCard.setLayout(new BorderLayout(0, 10));

        JPanel resultHeader = new JPanel(new BorderLayout());
        resultHeader.setOpaque(false);
        lblEmergCount = new JLabel("Select criteria above and click search.");
        lblEmergCount.setFont(ThemeManager.FONT_BODY_BOLD);
        resultHeader.add(lblEmergCount, BorderLayout.WEST);

        ModernButton btnCallContact = new ModernButton("Copy Contact Info", ModernButton.Style.SECONDARY, IconUtils.getPhoneIcon(14, ThemeManager.GREEN_SUCCESS));
        btnCallContact.setPreferredSize(new Dimension(155, 36));
        btnCallContact.setToolTipText("Copy phone number and details of selected donor to clipboard");
        btnCallContact.addActionListener(e -> copySelectedEmergDonorPhone());
        resultHeader.add(btnCallContact, BorderLayout.EAST);
        resultCard.add(resultHeader, BorderLayout.NORTH);

        String[] eCols = {"Priority", "Code", "Donor Name", "Blood Type", "Transfusion Compatibility", "Phone Contact", "City", "Days Since Last Donation", "Status"};
        emergTableModel = new DefaultTableModel(eCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tblEmergMatches = new JTable(emergTableModel);
        tblEmergMatches.setFillsViewportHeight(true);
        tblEmergMatches.getColumnModel().getColumn(3).setCellRenderer(new BloodGroupRenderer());
        tblEmergMatches.getColumnModel().getColumn(8).setCellRenderer(new EligibilityStatusRenderer());

        resultCard.add(new JScrollPane(tblEmergMatches), BorderLayout.CENTER);
        centerPanel.add(resultCard, BorderLayout.CENTER);

        panel.add(centerPanel, BorderLayout.CENTER);
        return panel;
    }

    private void findEmergencyMatches() {
        String recipientGroup = (String) cmbEmergBlood.getSelectedItem();
        String targetCity = txtEmergLocation.getText().trim();

        lblEmergCount.setText("Searching compatible donors for " + recipientGroup + " in " + targetCity + "...");

        new Thread(() -> {
            List<Donor> matches = donorService.findEmergencyMatches(recipientGroup, targetCity);
            List<String> compatibleGroups = BloodGroupCompatibility.getCompatibleDonorsFor(recipientGroup);

            SwingUtilities.invokeLater(() -> {
                emergTableModel.setRowCount(0);
                int rank = 1;
                for (Donor d : matches) {
                    boolean exactMatch = d.getBloodGroup().equalsIgnoreCase(recipientGroup);
                    boolean isUniversal = BloodGroupCompatibility.isUniversalDonor(d.getBloodGroup());
                    String compatLabel = exactMatch ? "★ EXACT MATCH (" + d.getBloodGroup() + ")" :
                            (isUniversal ? "★ UNIVERSAL DONOR (" + d.getBloodGroup() + ")" : "COMPATIBLE (" + d.getBloodGroup() + ")");

                    emergTableModel.addRow(new Object[]{
                            "#" + (rank++),
                            d.getDonorCode(),
                            d.getName(),
                            d.getBloodGroup(),
                            compatLabel,
                            d.getPhone(),
                            d.getCity(),
                            d.getDaysSinceLastDonation() >= 0 ? d.getDaysSinceLastDonation() + " days ago" : "First Time Donor",
                            "Eligible Now"
                    });
                }

                lblEmergCount.setText("Found " + matches.size() + " eligible & compatible donors for " + recipientGroup +
                        " (Acceptable types: " + String.join(", ", compatibleGroups) + ")");
            });
        }).start();
    }

    private void copySelectedEmergDonorPhone() {
        int row = tblEmergMatches.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a donor from the table first.", "Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String name = (String) emergTableModel.getValueAt(row, 2);
        String phone = (String) emergTableModel.getValueAt(row, 5);
        String city = (String) emergTableModel.getValueAt(row, 6);

        String info = name + " - Phone: " + phone + " (" + city + ")";
        java.awt.datatransfer.StringSelection ss = new java.awt.datatransfer.StringSelection(info);
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(ss, null);
        JOptionPane.showMessageDialog(this, "Copied to clipboard:\n" + info, "Contact Info Copied", JOptionPane.INFORMATION_MESSAGE);
    }

    // ====================================================================
    // VIEW 5: HOSPITAL BLOOD REQUESTS
    // ====================================================================
    private JPanel buildRequestsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);

        CardPanel card = new CardPanel(16);
        card.setLayout(new BorderLayout(0, 10));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        JLabel lblReqTitle = new JLabel("Emergency Hospital Blood Requests");
        lblReqTitle.setFont(ThemeManager.FONT_HEADER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        ModernButton btnNewReq = new ModernButton("New Request", ModernButton.Style.PRIMARY, IconUtils.getAddIcon(14, Color.WHITE));
        btnNewReq.setPreferredSize(new Dimension(135, 36));
        btnNewReq.setToolTipText("Add a new urgent hospital blood requirement");
        btnNewReq.addActionListener(e -> addNewBloodRequestDialog());

        ModernButton btnBroadcast = new ModernButton("Alert Message", ModernButton.Style.OUTLINE, IconUtils.getAlertIcon(14, ThemeManager.RED_PRIMARY));
        btnBroadcast.setPreferredSize(new Dimension(135, 36));
        btnBroadcast.setToolTipText("Generate copyable emergency SMS / WhatsApp message for this request");
        btnBroadcast.addActionListener(e -> generateAlertForSelectedRequest());

        ModernButton btnFulfill = new ModernButton("Mark Fulfilled", ModernButton.Style.SUCCESS, IconUtils.getCheckIcon(14, Color.WHITE));
        btnFulfill.setPreferredSize(new Dimension(135, 36));
        btnFulfill.setToolTipText("Mark request as satisfied and completed");
        btnFulfill.addActionListener(e -> markRequestFulfilled());

        actions.add(btnNewReq);
        actions.add(btnBroadcast);
        actions.add(btnFulfill);

        topBar.add(lblReqTitle, BorderLayout.WEST);
        topBar.add(actions, BorderLayout.EAST);
        card.add(topBar, BorderLayout.NORTH);

        String[] rCols = {"ID", "Patient Name", "Blood Group", "Units Needed", "Hospital", "City", "Contact Phone", "Urgency", "Status", "Request Date"};
        requestsTableModel = new DefaultTableModel(rCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tblRequests = new JTable(requestsTableModel);
        tblRequests.setFillsViewportHeight(true);
        tblRequests.getColumnModel().getColumn(2).setCellRenderer(new BloodGroupRenderer());

        card.add(new JScrollPane(tblRequests), BorderLayout.CENTER);
        panel.add(card, BorderLayout.CENTER);

        return panel;
    }

    private void loadBloodRequests() {
        new Thread(() -> {
            List<BloodRequest> list = requestDAO.getAllRequests();
            SwingUtilities.invokeLater(() -> {
                requestsTableModel.setRowCount(0);
                for (BloodRequest r : list) {
                    requestsTableModel.addRow(new Object[]{
                            r.getId(),
                            r.getPatientName(),
                            r.getBloodGroup(),
                            r.getUnitsNeeded(),
                            r.getHospital(),
                            r.getCity(),
                            r.getContactPhone(),
                            r.getUrgency(),
                            r.getStatus(),
                            r.getRequestDate() != null ? r.getRequestDate().toLocalDate().toString() : ""
                    });
                }
            });
        }).start();
    }

    private void addNewBloodRequestDialog() {
        JTextField txtPatient = new JTextField();
        JComboBox<String> cmbBg = new JComboBox<>(new String[]{"O+", "A+", "B+", "AB+", "O-", "A-", "B-", "AB-"});
        JSpinner spnUnits = new JSpinner(new SpinnerNumberModel(1, 1, 10, 1));
        JTextField txtHosp = new JTextField("Khulna Medical College Hospital (KMCH)");
        JTextField txtCity = new JTextField("Khulna");
        JTextField txtContact = new JTextField();
        JComboBox<String> cmbUrg = new JComboBox<>(new String[]{"Critical", "Urgent", "Normal"});

        JPanel p = new JPanel(new GridLayout(7, 2, 8, 8));
        p.add(new JLabel("Patient Full Name:"));
        p.add(txtPatient);
        p.add(new JLabel("Blood Group Required:"));
        p.add(cmbBg);
        p.add(new JLabel("Units (Bags):"));
        p.add(spnUnits);
        p.add(new JLabel("Hospital Name:"));
        p.add(txtHosp);
        p.add(new JLabel("City:"));
        p.add(txtCity);
        p.add(new JLabel("Attendant Phone:"));
        p.add(txtContact);
        p.add(new JLabel("Urgency Level:"));
        p.add(cmbUrg);

        int res = JOptionPane.showConfirmDialog(this, p, "Register Emergency Blood Request", JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION) {
            if (txtPatient.getText().trim().isEmpty() || txtContact.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Patient name and contact phone are required.", "Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            BloodRequest req = new BloodRequest();
            req.setPatientName(txtPatient.getText().trim());
            req.setBloodGroup((String) cmbBg.getSelectedItem());
            req.setUnitsNeeded((int) spnUnits.getValue());
            req.setHospital(txtHosp.getText().trim());
            req.setCity(txtCity.getText().trim());
            req.setContactPhone(txtContact.getText().trim());
            req.setUrgency((String) cmbUrg.getSelectedItem());
            req.setStatus("Pending");

            new Thread(() -> {
                boolean ok = requestDAO.insertRequest(req);
                SwingUtilities.invokeLater(() -> {
                    if (ok) {
                        JOptionPane.showMessageDialog(this, "Blood Request created successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                        loadBloodRequests();
                        refreshDashboard();
                    }
                });
            }).start();
        }
    }

    private void markRequestFulfilled() {
        int row = tblRequests.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a blood request from table.", "Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int reqId = (int) requestsTableModel.getValueAt(row, 0);
        new Thread(() -> {
            boolean ok = requestDAO.updateStatus(reqId, "Fulfilled");
            SwingUtilities.invokeLater(() -> {
                if (ok) {
                    JOptionPane.showMessageDialog(this, "Request #" + reqId + " marked as Fulfilled!", "Updated", JOptionPane.INFORMATION_MESSAGE);
                    loadBloodRequests();
                    refreshDashboard();
                }
            });
        }).start();
    }

    // ====================================================================
    // VIEW 6: DONATION HISTORY LOG
    // ====================================================================
    private JPanel buildHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);

        CardPanel card = new CardPanel(16);
        card.setLayout(new BorderLayout(0, 10));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        JLabel lblHistTitle = new JLabel("Blood Donation Records & Audit Trail");
        lblHistTitle.setFont(ThemeManager.FONT_HEADER);
        topBar.add(lblHistTitle, BorderLayout.WEST);

        ModernButton btnRefreshHist = new ModernButton("Refresh Log", ModernButton.Style.SECONDARY, IconUtils.getRefreshIcon(14, ThemeManager.BLUE_INFO));
        btnRefreshHist.setPreferredSize(new Dimension(130, 36));
        btnRefreshHist.setToolTipText("Reload historical transfusion audit log from database");
        btnRefreshHist.addActionListener(e -> loadDonationHistory());
        topBar.add(btnRefreshHist, BorderLayout.EAST);
        card.add(topBar, BorderLayout.NORTH);

        String[] hCols = {"ID", "Donor Name", "Blood Type", "Donation Date", "Hospital / Location", "Recipient / Patient", "Units", "Remarks", "Recorded Timestamp"};
        historyTableModel = new DefaultTableModel(hCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tblHistory = new JTable(historyTableModel);
        tblHistory.setFillsViewportHeight(true);
        tblHistory.getColumnModel().getColumn(2).setCellRenderer(new BloodGroupRenderer());

        card.add(new JScrollPane(tblHistory), BorderLayout.CENTER);
        panel.add(card, BorderLayout.CENTER);
        return panel;
    }

    private void loadDonationHistory() {
        new Thread(() -> {
            List<DonationRecord> list = donationDAO.getAllRecords();
            SwingUtilities.invokeLater(() -> {
                historyTableModel.setRowCount(0);
                for (DonationRecord r : list) {
                    historyTableModel.addRow(new Object[]{
                            r.getId(),
                            r.getDonorName(),
                            r.getBloodGroup(),
                            DateUtils.formatDisplay(r.getDonationDate()),
                            r.getHospitalName(),
                            r.getRecipientName(),
                            r.getUnitsDonated() + " Unit",
                            r.getRemarks(),
                            r.getRecordedAt() != null ? r.getRecordedAt().toLocalDate().toString() : ""
                    });
                }
            });
        }).start();
    }

    // ====================================================================
    // MENU BAR
    // ====================================================================
    private JMenuBar buildMenuBar() {
        JMenuBar mb = new JMenuBar();

        // File Menu
        JMenu menuFile = new JMenu("File");
        JMenuItem miUpload = new JMenuItem("Upload Excel / CSV / PDF to MySQL...");
        miUpload.addActionListener(e -> openImportDialog());

        JMenuItem miTemplate = new JMenuItem("Download Sample Excel Template...");
        miTemplate.addActionListener(e -> downloadSampleTemplateDirect());

        JMenuItem miExport = new JMenuItem("Export Donors to CSV");
        miExport.addActionListener(e -> exportCurrentDonorsToCSV());

        JMenuItem miTestDb = new JMenuItem("Test XAMPP MySQL Connection");
        miTestDb.addActionListener(e -> checkDatabaseConnection());

        JMenuItem miExit = new JMenuItem("Exit");
        miExit.addActionListener(e -> System.exit(0));

        menuFile.add(miUpload);
        menuFile.add(miTemplate);
        menuFile.addSeparator();
        menuFile.add(miExport);
        menuFile.addSeparator();
        menuFile.add(miTestDb);
        menuFile.addSeparator();
        menuFile.add(miExit);

        // Tools Menu
        JMenu menuTools = new JMenu("Tools");
        JMenuItem miPass = new JMenuItem("Print Selected Donor Pass");
        miPass.addActionListener(e -> showDonorCardForSelected());

        JMenuItem miAlert = new JMenuItem("Compose Emergency Broadcast Message");
        miAlert.addActionListener(e -> generateAlertForSelectedRequest());

        JMenuItem miKhulnaData = new JMenuItem("Khulna Regional Data & Weather (Live API)");
        miKhulnaData.addActionListener(e -> {
            cardLayout.show(mainContentArea, "KHULNA_API");
            highlightNavButton(btnNavKhulnaApi);
            if (khulnaApiPanel != null) khulnaApiPanel.refreshLiveData();
        });

        JMenuItem miNearbyRadar = new JMenuItem("Nearby Donor Radar (10 km Proximity)");
        miNearbyRadar.addActionListener(e -> {
            cardLayout.show(mainContentArea, "NEARBY");
            highlightNavButton(btnNavNearby);
            if (nearbyRadarPanel != null) nearbyRadarPanel.refreshRadar();
        });

        JMenuItem miSerologyTools = new JMenuItem("Serological Cross-Matching & Antigen/Antibody Engine");
        miSerologyTools.addActionListener(e -> {
            cardLayout.show(mainContentArea, "SEROLOGY");
            highlightNavButton(btnNavSerology);
            if (serologyMatchPanel != null) serologyMatchPanel.runCrossMatch();
        });

        menuTools.add(miPass);
        menuTools.add(miAlert);
        menuTools.addSeparator();
        menuTools.add(miSerologyTools);
        menuTools.add(miNearbyRadar);
        menuTools.add(miKhulnaData);

        // View Menu
        JMenu menuView = new JMenu("View");
        JMenuItem miDashboard = new JMenuItem("Dashboard");
        miDashboard.addActionListener(e -> { cardLayout.show(mainContentArea, "DASHBOARD"); highlightNavButton(btnNavDashboard); refreshDashboard(); });

        JMenuItem miDirectory = new JMenuItem("Donor Directory");
        miDirectory.addActionListener(e -> { cardLayout.show(mainContentArea, "DIRECTORY"); highlightNavButton(btnNavDirectory); applySearchFilter(); });

        JMenuItem miNearbyView = new JMenuItem("Nearby Donor Radar (10 km)");
        miNearbyView.addActionListener(e -> {
            cardLayout.show(mainContentArea, "NEARBY");
            highlightNavButton(btnNavNearby);
            if (nearbyRadarPanel != null) nearbyRadarPanel.refreshRadar();
        });

        JMenuItem miForm = new JMenuItem("Register Donor Form");
        miForm.addActionListener(e -> { cardLayout.show(mainContentArea, "FORM"); highlightNavButton(btnNavForm); });

        JMenuItem miEmergency = new JMenuItem("Emergency Matcher");
        miEmergency.addActionListener(e -> { cardLayout.show(mainContentArea, "EMERGENCY"); highlightNavButton(btnNavEmergency); });

        JMenuItem miSerologyView = new JMenuItem("Serological Cross-Matching");
        miSerologyView.addActionListener(e -> {
            cardLayout.show(mainContentArea, "SEROLOGY");
            highlightNavButton(btnNavSerology);
            if (serologyMatchPanel != null) serologyMatchPanel.runCrossMatch();
        });

        JMenuItem miRequests = new JMenuItem("Blood Requests");
        miRequests.addActionListener(e -> { cardLayout.show(mainContentArea, "REQUESTS"); highlightNavButton(btnNavRequests); loadBloodRequests(); });

        JMenuItem miHistory = new JMenuItem("Donation Log");
        miHistory.addActionListener(e -> { cardLayout.show(mainContentArea, "HISTORY"); highlightNavButton(btnNavHistory); loadDonationHistory(); });

        JMenuItem miKhulnaView = new JMenuItem("Regional API Data (Khulna)");
        miKhulnaView.addActionListener(e -> {
            cardLayout.show(mainContentArea, "KHULNA_API");
            highlightNavButton(btnNavKhulnaApi);
            if (khulnaApiPanel != null) khulnaApiPanel.refreshLiveData();
        });

        JMenuItem miRefresh = new JMenuItem("Refresh All Data");
        miRefresh.addActionListener(e -> refreshAllData());

        menuView.add(miDashboard);
        menuView.add(miDirectory);
        menuView.add(miNearbyView);
        menuView.add(miForm);
        menuView.add(miEmergency);
        menuView.add(miSerologyView);
        menuView.add(miRequests);
        menuView.add(miHistory);
        menuView.add(miKhulnaView);
        menuView.addSeparator();
        menuView.add(miRefresh);

        mb.add(menuFile);
        mb.add(menuTools);
        mb.add(menuView);

        return mb;
    }

    // ====================================================================
    // HELPERS & DATA REFRESH
    // ====================================================================
    public void openImportDialog() {
        ImportDataDialog dialog = new ImportDataDialog(this, this::refreshAllData);
        dialog.setVisible(true);
    }

    private void downloadSampleTemplateDirect() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("BDMS_Donor_Import_Template.xlsx"));
        chooser.setDialogTitle("Save Sample Donor Import Template");

        int res = chooser.showSaveDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try {
                com.bdms.service.FileImportService.generateSampleExcelTemplate(file);
                JOptionPane.showMessageDialog(this,
                        "Sample Excel Template generated successfully at:\n" + file.getAbsolutePath(),
                        "Template Ready", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Failed to create template: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showDonorCardForSelected() {
        int selectedRow = tblDonors.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a donor from the table to view/print their ID card.", "Selection Required", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int modelRow = tblDonors.convertRowIndexToModel(selectedRow);
        int donorId = (int) donorTableModel.getValueAt(modelRow, 0);

        new Thread(() -> {
            Donor donor = donorDAO.getDonorById(donorId);
            SwingUtilities.invokeLater(() -> {
                if (donor != null) {
                    new DonorCardDialog(this, donor).setVisible(true);
                }
            });
        }).start();
    }

    private void generateAlertForSelectedRequest() {
        int row = tblRequests.getSelectedRow();
        BloodRequest req = null;
        if (row >= 0) {
            int modelRow = tblRequests.convertRowIndexToModel(row);
            int id = (int) requestsTableModel.getValueAt(modelRow, 0);
            String patient = (String) requestsTableModel.getValueAt(modelRow, 1);
            String bg = (String) requestsTableModel.getValueAt(modelRow, 2);
            int units = (int) requestsTableModel.getValueAt(modelRow, 3);
            String hosp = (String) requestsTableModel.getValueAt(modelRow, 4);
            String city = (String) requestsTableModel.getValueAt(modelRow, 5);
            String phone = (String) requestsTableModel.getValueAt(modelRow, 6);
            String urgency = (String) requestsTableModel.getValueAt(modelRow, 7);
            String status = (String) requestsTableModel.getValueAt(modelRow, 8);
            req = new BloodRequest(id, patient, bg, units, hosp, city, phone, urgency, status, null);
        }
        new EmergencyAlertGeneratorDialog(this, req).setVisible(true);
    }

    public void refreshAllData() {
        checkDatabaseConnection();
        updateCityFilterDropdown();
        refreshDashboard();
        applySearchFilter();
        loadBloodRequests();
        loadDonationHistory();
        if (nearbyRadarPanel != null) nearbyRadarPanel.refreshRadar();
        updateWeatherPill();
    }

    public void updateCityFilterDropdown() {
        new Thread(() -> {
            List<String> cities = donorService.getDistinctCities();
            SwingUtilities.invokeLater(() -> {
                if (cmbFilterCity == null) return;
                String current = (String) cmbFilterCity.getSelectedItem();
                java.awt.event.ActionListener[] listeners = cmbFilterCity.getActionListeners();
                for (java.awt.event.ActionListener al : listeners) cmbFilterCity.removeActionListener(al);

                cmbFilterCity.removeAllItems();
                cmbFilterCity.addItem("All");
                if (cities != null && !cities.isEmpty()) {
                    for (String c : cities) {
                        if (c != null && !c.trim().isEmpty() && !c.equalsIgnoreCase("All")) {
                            cmbFilterCity.addItem(c.trim());
                        }
                    }
                } else {
                    for (String c : new String[]{"Khulna", "Dhaka", "Chittagong", "Rajshahi", "Sylhet", "Barisal", "Rangpur", "Mymensingh", "Bogra", "Comilla", "Jessore"}) {
                        cmbFilterCity.addItem(c);
                    }
                }

                if (current != null) {
                    cmbFilterCity.setSelectedItem(current);
                } else {
                    cmbFilterCity.setSelectedIndex(0);
                }
                for (java.awt.event.ActionListener al : listeners) cmbFilterCity.addActionListener(al);
            });
        }).start();
    }

    public void showCard(String cardName) {
        if (cardLayout != null && mainContentArea != null) {
            cardLayout.show(mainContentArea, cardName);
        }
    }

    public void onActiveLocationChanged(String city, double lat, double lon, String source) {
        updateWeatherPillForLocation(city, lat, lon);
        if (nearbyRadarPanel != null) {
            nearbyRadarPanel.syncLocationFromExternal(city, lat, lon, source);
        }
    }

    public KhulnaApiPanel getKhulnaApiPanel() {
        return khulnaApiPanel;
    }

    public void updateWeatherPill() {
        LocationService.GeoLocation loc = LocationService.getActiveLocation();
        updateWeatherPillForLocation(loc.city, loc.latitude, loc.longitude);
    }

    public void updateWeatherPillForLocation(String city, double lat, double lon) {
        new Thread(() -> {
            KhulnaApiService.KhulnaWeatherData w = KhulnaApiService.fetchLiveWeather(lat, lon, city);
            SwingUtilities.invokeLater(() -> {
                if (lblLiveWeatherPill != null) {
                    lblLiveWeatherPill.setText(city + ": " + String.format(java.util.Locale.US, "%.1f°C", w.temperature));
                }
            });
        }).start();
    }

    private void checkDatabaseConnection() {
        new Thread(() -> {
            DBConnection.ConnectionTestResult res = DBConnection.testConnection();
            SwingUtilities.invokeLater(() -> {
                if (res.success) {
                    lblDbStatus.setText("● " + res.message + " (" + res.latencyMs + "ms)");
                    lblDbStatus.setBackground(new Color(46, 125, 50));
                } else {
                    lblDbStatus.setText("Database Offline");
                    lblDbStatus.setBackground(ThemeManager.RED_PRIMARY);
                }
            });
        }).start();
    }

    // ====================================================================
    // CUSTOM TABLE CELL RENDERERS
    // ====================================================================
    private static class BloodGroupRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setFont(ThemeManager.FONT_BODY_BOLD);
            if (!isSelected) {
                lbl.setForeground(ThemeManager.RED_PRIMARY);
            }
            return lbl;
        }
    }

    private static class EligibilityStatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            String text = (value != null) ? value.toString() : "";
            if (isSelected) {
                return super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
            }

            if (text.toLowerCase().contains("eligible")) {
                return StatusBadge.eligible(text);
            } else if (text.toLowerCase().contains("wait") || text.toLowerCase().contains("safe gap")) {
                return StatusBadge.waiting(text);
            } else {
                return StatusBadge.unavailable(text);
            }
        }
    }
}
