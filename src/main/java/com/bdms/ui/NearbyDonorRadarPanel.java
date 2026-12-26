package com.bdms.ui;

import com.bdms.dao.DonorDAO;
import com.bdms.model.Donor;
import com.bdms.service.LocationService;
import com.bdms.ui.components.CardPanel;
import com.bdms.ui.components.ModernButton;
import com.bdms.ui.components.StatCard;
import com.bdms.ui.components.StatusBadge;
import com.bdms.util.IconUtils;
import com.bdms.util.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Nearby Donor Radar Panel.
 * Allows users to locate compatible and eligible blood donors within a specified radius (default 10 km)
 * around their current location or any selected hospital/city in Bangladesh.
 * Supports live IP auto-detection, preset hospital selection, custom GPS/address search,
 * real-time Haversine distance and transit time calculations, and direct Google Maps routing.
 */
public class NearbyDonorRadarPanel extends JPanel {

    private final JFrame parentFrame;
    private final DonorDAO donorDAO = new DonorDAO();

    // Active Reference Location
    private LocationService.GeoLocation currentLocation;

    // UI Header & Status Labels
    private JLabel lblLocationName;
    private JLabel lblLocationSource;
    private JLabel lblCoordinates;
    private JComboBox<LocationService.LocationPreset> cmbHospitalPresets;

    // Filter Controls
    private JComboBox<String> cmbBloodGroup;
    private JCheckBox chkIncludeCompatible;
    private JComboBox<String> cmbRadius;
    private JCheckBox chkEligibleOnly;

    // KPI Stat Cards
    private StatCard cardTotalInRange;
    private StatCard cardClosestDist;
    private StatCard cardEligibleCount;
    private StatCard cardUniversalCount;

    // Table & Results
    private JTable tblNearby;
    private DefaultTableModel tableModel;
    private final List<Donor> currentResults = new ArrayList<>();
    private JLabel lblResultCount;

    // Action Buttons
    private ModernButton btnCallCopy;
    private ModernButton btnDispatchAlert;
    private ModernButton btnGoogleMaps;
    private ModernButton btnDonorCard;

    public NearbyDonorRadarPanel(JFrame parentFrame) {
        this.parentFrame = parentFrame;
        // Default initial location: Khulna City Center
        this.currentLocation = new LocationService.GeoLocation(
                LocationService.DEFAULT_CITY,
                LocationService.DEFAULT_LAT,
                LocationService.DEFAULT_LON,
                "Default Preset"
        );

        initUI();

        // Perform auto IP detection in background on initial panel launch
        autoDetectIpLocationAsync();
    }

    private void initUI() {
        setLayout(new BorderLayout(0, 12));
        setOpaque(false);
        setBorder(new EmptyBorder(6, 6, 6, 6));

        // 1. Top Location Header Card
        add(buildLocationHeaderCard(), BorderLayout.NORTH);

        // 2. Center Content: Filter Bar + Stat Cards + Nearby Donors Table
        JPanel centerContainer = new JPanel(new BorderLayout(0, 10));
        centerContainer.setOpaque(false);

        JPanel topControlsContainer = new JPanel();
        topControlsContainer.setLayout(new BoxLayout(topControlsContainer, BoxLayout.Y_AXIS));
        topControlsContainer.setOpaque(false);

        topControlsContainer.add(buildFilterToolbarCard());
        topControlsContainer.add(Box.createVerticalStrut(10));
        topControlsContainer.add(buildStatCardsGrid());

        centerContainer.add(topControlsContainer, BorderLayout.NORTH);
        centerContainer.add(buildTableCard(), BorderLayout.CENTER);

        add(centerContainer, BorderLayout.CENTER);

        // 3. Bottom Action Bar
        add(buildBottomActionBar(), BorderLayout.SOUTH);
    }

    // ====================================================================
    // TOP LOCATION HEADER CARD
    // ====================================================================
    private JPanel buildLocationHeaderCard() {
        CardPanel card = new CardPanel(14);
        card.setLayout(new BorderLayout(15, 0));

        // Left: Vector Pin Icon & Current Location Details
        JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftPanel.setOpaque(false);

        JLabel lblRadarIcon = new JLabel(IconUtils.getLocationPinIcon(36, ThemeManager.RED_PRIMARY));

        JPanel textBlock = new JPanel(new GridLayout(2, 1, 0, 2));
        textBlock.setOpaque(false);

        JPanel locRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        locRow.setOpaque(false);

        lblLocationName = new JLabel(currentLocation.getDisplayName());
        lblLocationName.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblLocationName.setForeground(ThemeManager.RED_PRIMARY);

        lblCoordinates = new JLabel("[" + currentLocation.getFormattedCoordinates() + "]");
        lblCoordinates.setFont(ThemeManager.FONT_SMALL);
        lblCoordinates.setForeground(ThemeManager.GRAY_MUTED);

        locRow.add(lblLocationName);
        locRow.add(lblCoordinates);

        lblLocationSource = new JLabel("Source: " + currentLocation.source + " • Auto-updating for dynamic relocation in Bangladesh");
        lblLocationSource.setFont(ThemeManager.FONT_SMALL);
        lblLocationSource.setForeground(ThemeManager.isDarkMode() ? new Color(180, 180, 180) : new Color(80, 80, 80));

        textBlock.add(locRow);
        textBlock.add(lblLocationSource);

        leftPanel.add(lblRadarIcon);
        leftPanel.add(textBlock);

        // Right: Location Switching Actions
        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightPanel.setOpaque(false);

        // 1. Hospital / Landmark Presets Dropdown
        List<LocationService.LocationPreset> presets = LocationService.getPredefinedLocationPresets();
        LocationService.LocationPreset[] presetArray = presets.toArray(new LocationService.LocationPreset[0]);
        cmbHospitalPresets = new JComboBox<>(presetArray);
        cmbHospitalPresets.setFont(ThemeManager.FONT_SMALL);
        cmbHospitalPresets.setPreferredSize(new Dimension(210, 34));
        cmbHospitalPresets.setToolTipText("Switch to major hospitals and landmark hubs across Khulna, Dhaka, and Bangladesh");
        cmbHospitalPresets.addActionListener(e -> {
            LocationService.LocationPreset selected = (LocationService.LocationPreset) cmbHospitalPresets.getSelectedItem();
            if (selected != null) {
                updateCurrentLocation(selected.name + " (" + selected.city + ")", selected.latitude, selected.longitude, "Hospital Landmark Preset");
            }
        });

        // 2. Auto-Detect via IP Button
        ModernButton btnAutoDetect = new ModernButton("Auto-Detect IP", ModernButton.Style.SECONDARY, IconUtils.getRefreshIcon(14, ThemeManager.BLUE_INFO));
        btnAutoDetect.setFont(ThemeManager.FONT_SMALL);
        btnAutoDetect.setPreferredSize(new Dimension(140, 34));
        btnAutoDetect.setToolTipText("Automatically detect your real-time public IP address and coordinates anywhere in Bangladesh");
        btnAutoDetect.addActionListener(e -> autoDetectIpLocationAsync());

        // 3. Custom Address / GPS Button
        ModernButton btnCustomLoc = new ModernButton("Custom GPS", ModernButton.Style.SECONDARY, IconUtils.getEditIcon(14, ThemeManager.BLUE_INFO));
        btnCustomLoc.setFont(ThemeManager.FONT_SMALL);
        btnCustomLoc.setPreferredSize(new Dimension(125, 34));
        btnCustomLoc.setToolTipText("Enter custom GPS coordinates or type any city/area name in Bangladesh");
        btnCustomLoc.addActionListener(e -> openCustomLocationDialog());

        // 4. View Point on Map
        ModernButton btnMapPoint = new ModernButton("View Map", ModernButton.Style.SECONDARY, IconUtils.getMapIcon(14, ThemeManager.BLUE_INFO));
        btnMapPoint.setFont(ThemeManager.FONT_SMALL);
        btnMapPoint.setPreferredSize(new Dimension(118, 34));
        btnMapPoint.setToolTipText("Open current reference location in Google Maps");
        btnMapPoint.addActionListener(e -> openLocationInBrowser(currentLocation.latitude, currentLocation.longitude, currentLocation.city));

        JLabel lblPresetLabel = new JLabel("Hospital / Hub:");
        lblPresetLabel.setFont(ThemeManager.FONT_SMALL);
        rightPanel.add(lblPresetLabel);
        rightPanel.add(cmbHospitalPresets);
        rightPanel.add(btnAutoDetect);
        rightPanel.add(btnCustomLoc);
        rightPanel.add(btnMapPoint);

        card.add(leftPanel, BorderLayout.NORTH);
        card.add(rightPanel, BorderLayout.SOUTH);
        return card;
    }

    // ====================================================================
    // FILTER CONTROLS TOOLBAR
    // ====================================================================
    private JPanel buildFilterToolbarCard() {
        CardPanel card = new CardPanel(12);
        card.setLayout(new BorderLayout(10, 0));

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        filterPanel.setOpaque(false);

        // 1. Blood Group Target
        JLabel lblBg = new JLabel("Blood Needed:");
        lblBg.setFont(ThemeManager.FONT_BODY_BOLD);
        cmbBloodGroup = new JComboBox<>(new String[]{"All Groups", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"});
        cmbBloodGroup.setFont(ThemeManager.FONT_BODY);
        cmbBloodGroup.setPreferredSize(new Dimension(110, 32));

        // 2. Compatible Types Checkbox
        chkIncludeCompatible = new JCheckBox("Include Compatible (e.g. O- / Universal)", true);
        chkIncludeCompatible.setFont(ThemeManager.FONT_SMALL);
        chkIncludeCompatible.setOpaque(false);
        chkIncludeCompatible.setToolTipText("When checked, finds all medically safe donor types for the selected patient blood group");

        // 3. Radius Dropdown (Default 10 km as requested by lecturer)
        JLabel lblRad = new JLabel("Radar Radius:");
        lblRad.setFont(ThemeManager.FONT_BODY_BOLD);
        cmbRadius = new JComboBox<>(new String[]{
                "Within 5 km (Immediate Area)",
                "Within 10 km (Recommended ~15 min)",
                "Within 15 km (City Metro Area)",
                "Within 25 km (Greater District)",
                "Within 50 km (Inter-District / Jessore)",
                "Within 100 km (Regional Division)",
                "Unlimited Distance (Closest First)"
        });
        cmbRadius.setFont(ThemeManager.FONT_BODY);
        cmbRadius.setSelectedIndex(1); // 10 km default!
        cmbRadius.setPreferredSize(new Dimension(225, 32));

        // 4. Eligible Only Checkbox
        chkEligibleOnly = new JCheckBox("Eligible Today Only (>=90d Safe Gap)", true);
        chkEligibleOnly.setFont(ThemeManager.FONT_SMALL);
        chkEligibleOnly.setOpaque(false);
        chkEligibleOnly.setToolTipText("Filter out donors who donated blood less than 90 days ago");

        filterPanel.add(lblBg);
        filterPanel.add(cmbBloodGroup);
        filterPanel.add(chkIncludeCompatible);
        filterPanel.add(new JSeparator(SwingConstants.VERTICAL));
        filterPanel.add(lblRad);
        filterPanel.add(cmbRadius);
        filterPanel.add(chkEligibleOnly);

        // Right: Scan Radar Action Button
        JPanel scanPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 4));
        scanPanel.setOpaque(false);

        ModernButton btnScan = new ModernButton("Scan Radar (10 km)", ModernButton.Style.PRIMARY, IconUtils.getRadarIcon(15, Color.WHITE));
        btnScan.setFont(ThemeManager.FONT_BODY_BOLD);
        btnScan.setPreferredSize(new Dimension(195, 34));
        btnScan.addActionListener(e -> refreshRadar());

        // Update button text when radius changes
        cmbRadius.addActionListener(e -> {
            double rad = getSelectedRadiusKm();
            if (rad > 0) {
                btnScan.setText(String.format(Locale.US, "Scan Radar (%.0f km)", rad));
            } else {
                btnScan.setText("Scan Radar (All)");
            }
            refreshRadar();
        });

        cmbBloodGroup.addActionListener(e -> refreshRadar());
        chkIncludeCompatible.addActionListener(e -> refreshRadar());
        chkEligibleOnly.addActionListener(e -> refreshRadar());

        scanPanel.add(btnScan);

        card.add(filterPanel, BorderLayout.CENTER);
        card.add(scanPanel, BorderLayout.EAST);
        return card;
    }

    // ====================================================================
    // STAT METRIC CARDS ROW
    // ====================================================================
    private JPanel buildStatCardsGrid() {
        JPanel grid = new JPanel(new GridLayout(1, 4, 12, 0));
        grid.setOpaque(false);

        cardTotalInRange = new StatCard(
                "Donors In Range",
                "0",
                "Within 10 km radius",
                IconUtils.getBloodDropIcon(20, ThemeManager.RED_PRIMARY),
                ThemeManager.RED_PRIMARY
        );

        cardClosestDist = new StatCard(
                "Closest Proximity",
                "--",
                "Nearest available donor",
                IconUtils.getCheckIcon(20, ThemeManager.GREEN_SUCCESS),
                new Color(46, 125, 50)
        );

        cardEligibleCount = new StatCard(
                "Eligible Today",
                "0",
                "90-day safe gap verified",
                IconUtils.getCheckIcon(20, new Color(2, 136, 209)),
                new Color(2, 136, 209)
        );

        cardUniversalCount = new StatCard(
                "Universal O- Ready",
                "0",
                "Universal red cell donors",
                IconUtils.getAlertIcon(20, new Color(230, 81, 0)),
                new Color(230, 81, 0)
        );

        grid.add(cardTotalInRange);
        grid.add(cardClosestDist);
        grid.add(cardEligibleCount);
        grid.add(cardUniversalCount);

        return grid;
    }

    // ====================================================================
    // NEARBY DONORS TABLE CARD
    // ====================================================================
    private JPanel buildTableCard() {
        CardPanel card = new CardPanel(14);
        card.setLayout(new BorderLayout(0, 8));

        // Table Header Label
        JPanel tblHeader = new JPanel(new BorderLayout());
        tblHeader.setOpaque(false);

        JLabel lblTitle = new JLabel("Nearby Donors (Ranked by Proximity to Current Location)", IconUtils.getRadarIcon(16, ThemeManager.BLUE_INFO), SwingConstants.LEFT);
        lblTitle.setFont(ThemeManager.FONT_HEADER);
        lblTitle.setForeground(ThemeManager.RED_PRIMARY);

        lblResultCount = new JLabel("0 Donors Found");
        lblResultCount.setFont(ThemeManager.FONT_BODY_BOLD);
        lblResultCount.setForeground(ThemeManager.GRAY_MUTED);

        tblHeader.add(lblTitle, BorderLayout.WEST);
        tblHeader.add(lblResultCount, BorderLayout.EAST);

        // Table Model & JTable
        String[] columns = {
                "Distance", "Est. Transit", "Code", "Donor Name", "Blood",
                "Eligibility", "Phone", "City / Area", "Full Address", "Coordinates"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        tblNearby = new JTable(tableModel);
        tblNearby.setRowHeight(34);
        tblNearby.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblNearby.getTableHeader().setFont(ThemeManager.FONT_BODY_BOLD);
        tblNearby.setFont(ThemeManager.FONT_BODY);

        // Column widths
        tblNearby.getColumnModel().getColumn(0).setPreferredWidth(100); // Distance
        tblNearby.getColumnModel().getColumn(1).setPreferredWidth(95);  // Transit Time
        tblNearby.getColumnModel().getColumn(2).setPreferredWidth(85);  // Code
        tblNearby.getColumnModel().getColumn(3).setPreferredWidth(150); // Name
        tblNearby.getColumnModel().getColumn(4).setPreferredWidth(65);  // Blood
        tblNearby.getColumnModel().getColumn(5).setPreferredWidth(160); // Eligibility
        tblNearby.getColumnModel().getColumn(6).setPreferredWidth(115); // Phone
        tblNearby.getColumnModel().getColumn(7).setPreferredWidth(110); // City
        tblNearby.getColumnModel().getColumn(8).setPreferredWidth(190); // Address
        tblNearby.getColumnModel().getColumn(9).setPreferredWidth(140); // Coords

        // Custom Renderers
        tblNearby.getColumnModel().getColumn(0).setCellRenderer(new ProximityBadgeRenderer());
        tblNearby.getColumnModel().getColumn(1).setCellRenderer(new CenterTextRenderer());
        tblNearby.getColumnModel().getColumn(4).setCellRenderer(new BloodGroupRenderer());
        tblNearby.getColumnModel().getColumn(5).setCellRenderer(new EligibilityStatusRenderer());

        tblNearby.getSelectionModel().addListSelectionListener(e -> updateButtonStates());

        JScrollPane scrollPane = new JScrollPane(tblNearby);
        scrollPane.setBorder(BorderFactory.createLineBorder(
                ThemeManager.isDarkMode() ? new Color(60, 60, 60) : ThemeManager.GRAY_BORDER
        ));

        card.add(tblHeader, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);

        return card;
    }

    // ====================================================================
    // BOTTOM ACTION BAR
    // ====================================================================
    private JPanel buildBottomActionBar() {
        JPanel bar = new JPanel(new BorderLayout(0, 6));
        bar.setOpaque(false);

        JLabel lblTip = new JLabel("Tip: Select any donor to copy contact info, dispatch emergency alert, or view driving route on Google Maps.", IconUtils.getCheckIcon(14, ThemeManager.BLUE_INFO), SwingConstants.LEFT);
        lblTip.setFont(ThemeManager.FONT_SMALL);
        lblTip.setForeground(ThemeManager.GRAY_MUTED);

        JPanel btnGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnGroup.setOpaque(false);

        btnCallCopy = new ModernButton("Copy Contact", ModernButton.Style.SECONDARY, IconUtils.getPhoneIcon(15, ThemeManager.GREEN_SUCCESS));
        btnCallCopy.setFont(ThemeManager.FONT_BODY);
        btnCallCopy.setPreferredSize(new Dimension(155, 36));
        btnCallCopy.setEnabled(false);
        btnCallCopy.setToolTipText("Copy selected donor phone and address to clipboard");
        btnCallCopy.addActionListener(e -> copySelectedDonorContact());

        btnDispatchAlert = new ModernButton("Emergency Alert", ModernButton.Style.DANGER, IconUtils.getAlertIcon(15, Color.WHITE));
        btnDispatchAlert.setFont(ThemeManager.FONT_BODY_BOLD);
        btnDispatchAlert.setPreferredSize(new Dimension(175, 36));
        btnDispatchAlert.setEnabled(false);
        btnDispatchAlert.setToolTipText("Compose and copy emergency alert message for this donor");
        btnDispatchAlert.addActionListener(e -> dispatchEmergencyAlertForSelected());

        btnGoogleMaps = new ModernButton("Route on Google Maps", ModernButton.Style.PRIMARY, IconUtils.getMapIcon(15, Color.WHITE));
        btnGoogleMaps.setFont(ThemeManager.FONT_BODY_BOLD);
        btnGoogleMaps.setPreferredSize(new Dimension(210, 36));
        btnGoogleMaps.setEnabled(false);
        btnGoogleMaps.setToolTipText("Open live turn-by-turn driving directions in your web browser");
        btnGoogleMaps.addActionListener(e -> openDirectionsOnGoogleMaps());

        btnDonorCard = new ModernButton("Print Pass", ModernButton.Style.SECONDARY, IconUtils.getCardIdIcon(16, ThemeManager.RED_PRIMARY));
        btnDonorCard.setFont(ThemeManager.FONT_BODY);
        btnDonorCard.setPreferredSize(new Dimension(125, 38));
        btnDonorCard.setEnabled(false);
        btnDonorCard.setToolTipText("Preview and print digital donor ID card pass");
        btnDonorCard.addActionListener(e -> openDonorCardForSelected());

        ModernButton btnExportCsv = new ModernButton("Export CSV", ModernButton.Style.SECONDARY, IconUtils.getDownloadIcon(16, ThemeManager.isDarkMode() ? Color.WHITE : new Color(40, 40, 40)));
        btnExportCsv.setFont(ThemeManager.FONT_BODY);
        btnExportCsv.setPreferredSize(new Dimension(125, 38));
        btnExportCsv.setToolTipText("Export current nearby donor radar list to CSV spreadsheet");
        btnExportCsv.addActionListener(e -> exportNearbyDonorsToCsv());

        btnGroup.add(btnCallCopy);
        btnGroup.add(btnDispatchAlert);
        btnGroup.add(btnGoogleMaps);
        btnGroup.add(btnDonorCard);
        btnGroup.add(btnExportCsv);

        bar.add(lblTip, BorderLayout.NORTH);
        bar.add(btnGroup, BorderLayout.CENTER);
        return bar;
    }

    // ====================================================================
    // BUSINESS LOGIC & DATA OPERATIONS
    // ====================================================================

    /**
     * Refreshes the radar using current location and filter criteria.
     */
    public void refreshRadar() {
        if (currentLocation == null) return;

        double userLat = currentLocation.latitude;
        double userLon = currentLocation.longitude;
        double radiusKm = getSelectedRadiusKm();

        String rawBg = (String) cmbBloodGroup.getSelectedItem();
        String targetBg = (rawBg == null || rawBg.startsWith("All")) ? "" : rawBg;
        boolean includeCompatible = chkIncludeCompatible.isSelected();
        boolean eligibleOnly = chkEligibleOnly.isSelected();

        // Query database via DonorDAO
        List<Donor> nearby = donorDAO.findNearbyDonors(
                userLat, userLon, radiusKm, targetBg, includeCompatible, eligibleOnly
        );

        currentResults.clear();
        currentResults.addAll(nearby);

        // Update Table
        tableModel.setRowCount(0);
        int eligibleCount = 0;
        int universalCount = 0;
        double minDistance = Double.MAX_VALUE;

        for (Donor d : nearby) {
            if (d.isEligible()) eligibleCount++;
            if ("O-".equalsIgnoreCase(d.getBloodGroup())) universalCount++;
            if (d.getDistanceKm() >= 0 && d.getDistanceKm() < minDistance) {
                minDistance = d.getDistanceKm();
            }

            tableModel.addRow(new Object[]{
                    d.getFormattedDistance(),
                    d.getEstimatedTravelTime(),
                    d.getDonorCode(),
                    d.getName(),
                    d.getBloodGroup(),
                    d.getEligibilityStatusText(),
                    d.getPhone(),
                    d.getCity(),
                    d.getAddress(),
                    String.format(Locale.US, "%.4f, %.4f", d.getLatitude(), d.getLongitude())
            });
        }

        // Update Stat Cards
        cardTotalInRange.setValue(String.valueOf(nearby.size()));
        String radiusDesc = (radiusKm > 0) ? String.format(Locale.US, "Within %.0f km radius", radiusKm) : "All registered donors";
        cardTotalInRange.setSubtitle(radiusDesc);

        if (nearby.isEmpty() || minDistance == Double.MAX_VALUE) {
            cardClosestDist.setValue("--");
            cardClosestDist.setSubtitle("No donor in range");
        } else {
            String distStr = (minDistance < 1.0) ? String.format(Locale.US, "%d m", Math.round(minDistance * 1000))
                    : String.format(Locale.US, "%.1f km", minDistance);
            cardClosestDist.setValue(distStr);
            cardClosestDist.setSubtitle(nearby.get(0).getName() + " (" + nearby.get(0).getBloodGroup() + ")");
        }

        cardEligibleCount.setValue(String.valueOf(eligibleCount));
        cardUniversalCount.setValue(String.valueOf(universalCount));

        lblResultCount.setText(nearby.size() + " Donor" + (nearby.size() == 1 ? "" : "s") + " Found");
        updateButtonStates();
    }

    /**
     * Triggers asynchronous IP geolocation to detect real-world location in Bangladesh.
     */
    public void autoDetectIpLocationAsync() {
        lblLocationSource.setText("⏳ Detecting live IP geolocation via Bangladesh IP API...");
        SwingWorker<LocationService.GeoLocation, Void> worker = new SwingWorker<>() {
            @Override
            protected LocationService.GeoLocation doInBackground() {
                return LocationService.fetchCurrentIpLocation();
            }

            @Override
            protected void done() {
                try {
                    LocationService.GeoLocation loc = get();
                    if (loc != null) {
                        currentLocation = loc;
                        lblLocationName.setText(loc.getDisplayName());
                        lblCoordinates.setText("[" + loc.getFormattedCoordinates() + "]");
                        lblLocationSource.setText("Source: " + loc.source + " (IP: " + loc.ip + ")");
                        refreshRadar();
                    }
                } catch (Exception e) {
                    lblLocationSource.setText("⚠ IP detection error, using regional default.");
                }
            }
        };
        worker.execute();
    }

    /**
     * Switches the active reference location to a preset or custom point.
     */
    public void updateCurrentLocation(String name, double lat, double lon, String source) {
        String cleanCity = LocationService.resolveDistrictName(name, lat, lon);
        currentLocation = new LocationService.GeoLocation(cleanCity, lat, lon, source);
        currentLocation.city = cleanCity;
        LocationService.setActiveLocation(currentLocation);

        lblLocationName.setText(name);
        lblCoordinates.setText("[" + currentLocation.getFormattedCoordinates() + "]");
        lblLocationSource.setText("Source: " + source);
        refreshRadar();

        // Keep active location in sync across panels
        if (parentFrame instanceof MainFrame) {
            MainFrame mf = (MainFrame) parentFrame;
            mf.updateWeatherPillForLocation(cleanCity, lat, lon);
            if (mf.getKhulnaApiPanel() != null) {
                mf.getKhulnaApiPanel().updateLocation(name, cleanCity, lat, lon, source);
            }
        }
    }

    public void syncLocationFromExternal(String city, double lat, double lon, String source) {
        if (currentLocation != null && Math.abs(currentLocation.latitude - lat) < 0.0001 && Math.abs(currentLocation.longitude - lon) < 0.0001) {
            return;
        }
        currentLocation = new LocationService.GeoLocation(city, lat, lon, source);
        lblLocationName.setText(city);
        lblCoordinates.setText("[" + currentLocation.getFormattedCoordinates() + "]");
        lblLocationSource.setText("Source: " + source);
        refreshRadar();
    }

    private double getSelectedRadiusKm() {
        int idx = cmbRadius.getSelectedIndex();
        switch (idx) {
            case 0: return 5.0;
            case 1: return 10.0;
            case 2: return 15.0;
            case 3: return 25.0;
            case 4: return 50.0;
            case 5: return 100.0;
            default: return 0.0; // Unlimited
        }
    }

    private void updateButtonStates() {
        boolean hasSel = tblNearby.getSelectedRow() != -1;
        btnCallCopy.setEnabled(hasSel);
        btnDispatchAlert.setEnabled(hasSel);
        btnGoogleMaps.setEnabled(hasSel);
        btnDonorCard.setEnabled(hasSel);
    }

    private Donor getSelectedDonor() {
        int row = tblNearby.getSelectedRow();
        if (row >= 0 && row < currentResults.size()) {
            return currentResults.get(row);
        }
        return null;
    }

    private void copySelectedDonorContact() {
        Donor d = getSelectedDonor();
        if (d != null) {
            String text = d.getName() + " (" + d.getBloodGroup() + ") - Phone: " + d.getPhone() + " [" + d.getAddress() + ", " + d.getCity() + "]";
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
            JOptionPane.showMessageDialog(this,
                    "Donor contact copied to clipboard:\n\n" + text,
                    "Contact Copied",
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void dispatchEmergencyAlertForSelected() {
        Donor d = getSelectedDonor();
        if (d != null) {
            new EmergencyAlertGeneratorDialog(parentFrame, d, currentLocation.getDisplayName()).setVisible(true);
        }
    }

    private void openDirectionsOnGoogleMaps() {
        Donor d = getSelectedDonor();
        if (d == null) return;

        if (!d.hasValidCoordinates()) {
            JOptionPane.showMessageDialog(this, "Donor does not have verified GPS coordinates.", "Coordinates Missing", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            // Google Maps Directions API URL format:
            // https://www.google.com/maps/dir/?api=1&origin=LAT,LON&destination=LAT,LON
            String url = String.format(Locale.US,
                    "https://www.google.com/maps/dir/?api=1&origin=%.5f,%.5f&destination=%.5f,%.5f",
                    currentLocation.latitude, currentLocation.longitude,
                    d.getLatitude(), d.getLongitude());

            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            } else {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(url), null);
                JOptionPane.showMessageDialog(this, "Maps URL copied to clipboard:\n" + url, "Google Maps Link", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Unable to launch browser: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openLocationInBrowser(double lat, double lon, String title) {
        try {
            String query = URLEncoder.encode(title != null ? title : "Blood Search Center", StandardCharsets.UTF_8);
            String url = String.format(Locale.US, "https://www.google.com/maps/search/?api=1&query=%.5f,%.5f", lat, lon);
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (Exception ignored) {}
    }

    private void openDonorCardForSelected() {
        Donor d = getSelectedDonor();
        if (d != null) {
            new DonorCardDialog(parentFrame, d).setVisible(true);
        }
    }

    private void openCustomLocationDialog() {
        JPanel pnl = new JPanel(new GridLayout(3, 2, 8, 8));
        JTextField txtCityOrAddress = new JTextField(currentLocation.city);
        JTextField txtLat = new JTextField(String.format(Locale.US, "%.5f", currentLocation.latitude));
        JTextField txtLon = new JTextField(String.format(Locale.US, "%.5f", currentLocation.longitude));

        pnl.add(new JLabel("City or Neighborhood:"));
        pnl.add(txtCityOrAddress);
        pnl.add(new JLabel("Latitude (°N):"));
        pnl.add(txtLat);
        pnl.add(new JLabel("Longitude (°E):"));
        pnl.add(txtLon);

        int res = JOptionPane.showConfirmDialog(this, pnl, "Set Custom Location / Address in Bangladesh", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                String cityName = txtCityOrAddress.getText().trim();
                double lat = Double.parseDouble(txtLat.getText().trim());
                double lon = Double.parseDouble(txtLon.getText().trim());

                if (Math.abs(lat) < 0.0001 && Math.abs(lon) < 0.0001 && !cityName.isEmpty()) {
                    // Geocode city string
                    double[] coords = LocationService.geocodeAddress(cityName, cityName);
                    lat = coords[0];
                    lon = coords[1];
                }

                updateCurrentLocation(cityName.isEmpty() ? "Custom GPS" : cityName, lat, lon, "Custom Coordinates");
            } catch (NumberFormatException ex) {
                // If coordinates weren't numbers, attempt pure geocoding
                String text = txtCityOrAddress.getText().trim();
                if (!text.isEmpty()) {
                    double[] coords = LocationService.geocodeAddress(text, text);
                    updateCurrentLocation(text, coords[0], coords[1], "Geocoded Address");
                } else {
                    JOptionPane.showMessageDialog(this, "Please enter valid numeric latitude and longitude.", "Invalid Input", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    private void exportNearbyDonorsToCsv() {
        if (currentResults.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No donors to export. Adjust radar filters and scan again.", "Export Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("Nearby_Donors_10km_" + System.currentTimeMillis() + ".csv"));
        int userChoice = fc.showSaveDialog(this);
        if (userChoice == JFileChooser.APPROVE_OPTION) {
            File f = fc.getSelectedFile();
            try (PrintWriter out = new PrintWriter(new FileWriter(f, StandardCharsets.UTF_8))) {
                out.println("Distance_km,Est_Transit,Donor_Code,Name,Blood_Group,Eligibility,Phone,Email,City,Address,Latitude,Longitude");
                for (Donor d : currentResults) {
                    out.printf(Locale.US, "%.2f,%s,%s,\"%s\",%s,\"%s\",%s,%s,\"%s\",\"%s\",%.6f,%.6f%n",
                            d.getDistanceKm(),
                            d.getEstimatedTravelTime(),
                            d.getDonorCode(),
                            d.getName(),
                            d.getBloodGroup(),
                            d.getEligibilityStatusText(),
                            d.getPhone(),
                            d.getEmail(),
                            d.getCity(),
                            d.getAddress(),
                            d.getLatitude(),
                            d.getLongitude()
                    );
                }
                JOptionPane.showMessageDialog(this, "Successfully exported " + currentResults.size() + " nearby donors to:\n" + f.getAbsolutePath(), "Export Successful", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // ====================================================================
    // CUSTOM TABLE CELL RENDERERS
    // ====================================================================

    private static class ProximityBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setFont(ThemeManager.FONT_BODY_BOLD);

            String text = (value != null) ? value.toString() : "--";
            double dist = -1.0;
            try {
                if (text.endsWith("m")) {
                    dist = Double.parseDouble(text.replace("m", "").trim()) / 1000.0;
                } else if (text.endsWith("km")) {
                    dist = Double.parseDouble(text.replace("km", "").trim());
                }
            } catch (Exception ignored) {}

            if (!isSelected) {
                if (dist >= 0 && dist <= 5.0) {
                    lbl.setText("● " + text);
                    lbl.setForeground(new Color(46, 125, 50)); // Emerald Green (<5km)
                } else if (dist > 5.0 && dist <= 10.0) {
                    lbl.setText("● " + text);
                    lbl.setForeground(new Color(2, 136, 209)); // Blue (5-10km recommended)
                } else if (dist > 10.0 && dist <= 25.0) {
                    lbl.setText("● " + text);
                    lbl.setForeground(new Color(230, 81, 0)); // Amber (10-25km)
                } else if (dist > 25.0) {
                    lbl.setText("● " + text);
                    lbl.setForeground(new Color(198, 40, 40)); // Red/Orange (>25km)
                } else {
                    lbl.setForeground(ThemeManager.GRAY_MUTED);
                }
            }
            return lbl;
        }
    }

    private static class CenterTextRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setFont(ThemeManager.FONT_SMALL);
            return lbl;
        }
    }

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
