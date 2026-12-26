package com.bdms.ui;

import com.bdms.service.KhulnaApiService;
import com.bdms.service.LocationService;
import com.bdms.ui.components.CardPanel;
import com.bdms.ui.components.ModernButton;
import com.bdms.util.IconUtils;
import com.bdms.util.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.List;
import java.util.Locale;

/**
 * Dynamic Location-Aware Regional API & Emergency Services Panel.
 * Integrated with:
 * 1. Open-Meteo REST API (Live Weather & Dispatch Alerts based on coordinates)
 * 2. bdapis.com (Free Bangladesh Geo & Upazila API)
 * 3. Dynamic Needed Emergency Hospital Numbers Directory (Updates automatically with user location)
 */
public class KhulnaApiPanel extends JPanel {

    private final MainFrame parentFrame;
    private final Runnable onRequestBloodCallback;

    // Current Active Location
    private LocationService.GeoLocation currentLocation;

    // UI Header & Status Labels
    private JLabel lblHeading;
    private JLabel lblApiStatus;
    private JLabel lblLocationBadge;
    private JComboBox<LocationService.LocationPreset> cmbLocationPresets;

    // Weather Card Components
    private JLabel lblWeatherHeader;
    private JLabel lblWeatherTemp;
    private JLabel lblWeatherCond;
    private JLabel lblWeatherAdvice;

    // Geo Card Components
    private JLabel lblGeoHeader;
    private JLabel lblGeoCoords;
    private JPanel pnlUpazilas;

    // Emergency Hospitals Components
    private JLabel lblHospTitle;
    private JLabel lblHospSubtitle;
    private JTable tblHospitals;
    private DefaultTableModel hospitalTableModel;

    public KhulnaApiPanel(Runnable onRequestBloodCallback) {
        this(null, onRequestBloodCallback);
    }

    public KhulnaApiPanel(MainFrame parentFrame, Runnable onRequestBloodCallback) {
        this.parentFrame = parentFrame;
        this.onRequestBloodCallback = onRequestBloodCallback;
        this.currentLocation = LocationService.getActiveLocation();
        initUI();
        refreshLiveData();
    }

    private void initUI() {
        setLayout(new BorderLayout(0, 12));
        setOpaque(false);
        setBorder(new EmptyBorder(4, 4, 4, 4));

        // 1. Top Header Card (Title + Live Sync Button)
        CardPanel headerCard = new CardPanel(14);
        headerCard.setLayout(new BorderLayout(15, 0));

        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 4));
        titleBlock.setOpaque(false);
        lblHeading = new JLabel("Live Regional API & Emergency Services Directory");
        lblHeading.setFont(ThemeManager.FONT_HEADER);
        lblHeading.setForeground(ThemeManager.RED_PRIMARY);

        lblApiStatus = new JLabel("Dynamic Location-Aware API: Real-Time Weather, Upazilas & Needed Hospital Directory");
        lblApiStatus.setFont(ThemeManager.FONT_SMALL);
        lblApiStatus.setForeground(ThemeManager.GRAY_MUTED);

        titleBlock.add(lblHeading);
        titleBlock.add(lblApiStatus);

        ModernButton btnSync = new ModernButton("Sync Live API", ModernButton.Style.PRIMARY, IconUtils.getRefreshIcon(14, Color.WHITE));
        btnSync.setFont(ThemeManager.FONT_SMALL);
        btnSync.setPreferredSize(new Dimension(145, 36));
        btnSync.setToolTipText("Fetch real-time weather and needed hospital directory for active location");
        btnSync.addActionListener(e -> refreshLiveData());

        headerCard.add(new JLabel(IconUtils.getBloodDropIcon(34, ThemeManager.RED_PRIMARY)), BorderLayout.WEST);
        headerCard.add(titleBlock, BorderLayout.CENTER);
        headerCard.add(btnSync, BorderLayout.EAST);

        // 2. Location Control Bar (Current Location Badge + Switch Preset Dropdown + Auto-Detect IP)
        CardPanel locControlCard = new CardPanel(12);
        locControlCard.setLayout(new BorderLayout(10, 0));

        JPanel pnlLocInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        pnlLocInfo.setOpaque(false);
        JLabel lblLocIcon = new JLabel(IconUtils.getLocationPinIcon(16, ThemeManager.RED_PRIMARY));
        lblLocationBadge = new JLabel("Current Location: " + currentLocation.city + " (" + currentLocation.getFormattedCoordinates() + ")");
        lblLocationBadge.setFont(ThemeManager.FONT_BODY_BOLD);
        pnlLocInfo.add(lblLocIcon);
        pnlLocInfo.add(lblLocationBadge);

        JPanel pnlLocActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        pnlLocActions.setOpaque(false);

        JLabel lblPresetPrompt = new JLabel("Switch Location Preset:");
        lblPresetPrompt.setFont(ThemeManager.FONT_SMALL);

        List<LocationService.LocationPreset> presets = LocationService.getPredefinedLocationPresets();
        cmbLocationPresets = new JComboBox<>(presets.toArray(new LocationService.LocationPreset[0]));
        cmbLocationPresets.setFont(ThemeManager.FONT_SMALL);
        cmbLocationPresets.setPreferredSize(new Dimension(240, 32));
        cmbLocationPresets.setToolTipText("Select from 47 hospital and city presets across all 8 divisions of Bangladesh");
        cmbLocationPresets.addActionListener(e -> {
            LocationService.LocationPreset sel = (LocationService.LocationPreset) cmbLocationPresets.getSelectedItem();
            if (sel != null) {
                updateLocation(sel.name + " (" + sel.city + ")", sel.city, sel.latitude, sel.longitude, "Preset Landmark");
            }
        });

        ModernButton btnAutoDetect = new ModernButton("Auto-Detect IP", ModernButton.Style.SECONDARY, IconUtils.getRefreshIcon(13, ThemeManager.BLUE_INFO));
        btnAutoDetect.setFont(ThemeManager.FONT_SMALL);
        btnAutoDetect.setPreferredSize(new Dimension(145, 32));
        btnAutoDetect.setToolTipText("Detect your real public IP and location in Bangladesh automatically");
        btnAutoDetect.addActionListener(e -> autoDetectIpAsync());

        ModernButton btnCustomGps = new ModernButton("Custom GPS...", ModernButton.Style.SECONDARY, IconUtils.getMapIcon(13, ThemeManager.GRAY_MUTED));
        btnCustomGps.setFont(ThemeManager.FONT_SMALL);
        btnCustomGps.setPreferredSize(new Dimension(125, 32));
        btnCustomGps.setToolTipText("Enter custom latitude and longitude or city name");
        btnCustomGps.addActionListener(e -> showCustomGpsDialog());

        pnlLocActions.add(lblPresetPrompt);
        pnlLocActions.add(cmbLocationPresets);
        pnlLocActions.add(btnAutoDetect);
        pnlLocActions.add(btnCustomGps);

        locControlCard.add(pnlLocInfo, BorderLayout.NORTH);
        locControlCard.add(pnlLocActions, BorderLayout.SOUTH);

        // Assemble Top Section
        JPanel topSection = new JPanel(new BorderLayout(0, 8));
        topSection.setOpaque(false);
        topSection.add(headerCard, BorderLayout.NORTH);
        topSection.add(locControlCard, BorderLayout.SOUTH);
        add(topSection, BorderLayout.NORTH);

        // 3. Center Section: 2 Top Metric Cards (Weather & Geo) + Hospitals Directory Table
        JPanel centerPanel = new JPanel(new BorderLayout(0, 10));
        centerPanel.setOpaque(false);

        // Top Row: Weather + Upazilas
        JPanel topGrid = new JPanel(new GridLayout(1, 2, 12, 0));
        topGrid.setOpaque(false);

        // Card 1: Live Weather & Logistics
        CardPanel cardWeather = new CardPanel(14);
        cardWeather.setLayout(new BorderLayout(0, 8));

        JPanel weatherTop = new JPanel(new BorderLayout());
        weatherTop.setOpaque(false);
        lblWeatherHeader = new JLabel("Live Weather & Logistics (" + currentLocation.city + ")", IconUtils.getGlobeIcon(16, ThemeManager.BLUE_INFO), SwingConstants.LEFT);
        lblWeatherHeader.setFont(ThemeManager.FONT_SUBHEADER);
        weatherTop.add(lblWeatherHeader, BorderLayout.WEST);
        cardWeather.add(weatherTop, BorderLayout.NORTH);

        JPanel weatherBody = new JPanel(new GridLayout(3, 1, 0, 4));
        weatherBody.setOpaque(false);
        lblWeatherTemp = new JLabel("-- °C", SwingConstants.LEFT);
        lblWeatherTemp.setFont(new Font("Segoe UI", Font.BOLD, 26));
        lblWeatherTemp.setForeground(ThemeManager.RED_PRIMARY);

        lblWeatherCond = new JLabel("Connecting to Open-Meteo REST API...");
        lblWeatherCond.setFont(ThemeManager.FONT_BODY_BOLD);

        lblWeatherAdvice = new JLabel("Evaluating regional weather impact on emergency blood transport...");
        lblWeatherAdvice.setFont(ThemeManager.FONT_SMALL);
        lblWeatherAdvice.setForeground(ThemeManager.GRAY_MUTED);

        weatherBody.add(lblWeatherTemp);
        weatherBody.add(lblWeatherCond);
        weatherBody.add(lblWeatherAdvice);
        cardWeather.add(weatherBody, BorderLayout.CENTER);

        // Card 2: Live Regional Geo & Upazilas
        CardPanel cardGeo = new CardPanel(14);
        cardGeo.setLayout(new BorderLayout(0, 8));

        JPanel geoTop = new JPanel(new BorderLayout());
        geoTop.setOpaque(false);
        lblGeoHeader = new JLabel("Regional Geo & Upazilas", IconUtils.getMapIcon(16, ThemeManager.BLUE_INFO), SwingConstants.LEFT);
        lblGeoHeader.setFont(ThemeManager.FONT_SUBHEADER);
        lblGeoCoords = new JLabel(currentLocation.getFormattedCoordinates());
        lblGeoCoords.setFont(ThemeManager.FONT_SMALL);
        lblGeoCoords.setForeground(ThemeManager.GRAY_MUTED);
        geoTop.add(lblGeoHeader, BorderLayout.WEST);
        geoTop.add(lblGeoCoords, BorderLayout.EAST);
        cardGeo.add(geoTop, BorderLayout.NORTH);

        pnlUpazilas = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        pnlUpazilas.setOpaque(false);
        JScrollPane upzScroll = new JScrollPane(pnlUpazilas);
        upzScroll.setBorder(null);
        upzScroll.setOpaque(false);
        upzScroll.getViewport().setOpaque(false);
        upzScroll.setPreferredSize(new Dimension(380, 80));
        cardGeo.add(upzScroll, BorderLayout.CENTER);

        topGrid.add(cardWeather);
        topGrid.add(cardGeo);
        centerPanel.add(topGrid, BorderLayout.NORTH);

        // Bottom Section: Major Emergency Hospitals Directory
        CardPanel cardHospitals = new CardPanel(14);
        cardHospitals.setLayout(new BorderLayout(0, 8));

        JPanel hospHeader = new JPanel(new BorderLayout(10, 0));
        hospHeader.setOpaque(false);

        JPanel hospTitleBlock = new JPanel(new GridLayout(2, 1, 0, 2));
        hospTitleBlock.setOpaque(false);
        lblHospTitle = new JLabel("Emergency Hospitals & Blood Centers (" + currentLocation.city + ")", IconUtils.getHospitalIcon(16, ThemeManager.RED_PRIMARY), SwingConstants.LEFT);
        lblHospTitle.setFont(ThemeManager.FONT_SUBHEADER);
        lblHospTitle.setForeground(ThemeManager.RED_PRIMARY);

        lblHospSubtitle = new JLabel("Verified telephone numbers and 24/7 emergency hotlines for " + currentLocation.city + " (updates automatically when location changes)");
        lblHospSubtitle.setFont(ThemeManager.FONT_SMALL);
        lblHospSubtitle.setForeground(ThemeManager.GRAY_MUTED);

        hospTitleBlock.add(lblHospTitle);
        hospTitleBlock.add(lblHospSubtitle);

        JPanel hospActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        hospActions.setOpaque(false);

        ModernButton btnCopyContact = new ModernButton("Copy Hotline", ModernButton.Style.SECONDARY, IconUtils.getPhoneIcon(14, ThemeManager.GREEN_SUCCESS));
        btnCopyContact.setPreferredSize(new Dimension(150, 34));
        btnCopyContact.setToolTipText("Copy selected hospital emergency hotline to clipboard");
        btnCopyContact.addActionListener(e -> copySelectedHospitalContact());

        ModernButton btnReqBlood = new ModernButton("Request Blood Here", ModernButton.Style.PRIMARY, IconUtils.getAddIcon(14, Color.WHITE));
        btnReqBlood.setPreferredSize(new Dimension(185, 34));
        btnReqBlood.setToolTipText("Open new blood requisition dialog for selected hospital");
        btnReqBlood.addActionListener(e -> {
            if (onRequestBloodCallback != null) {
                onRequestBloodCallback.run();
            }
        });

        hospActions.add(btnCopyContact);
        hospActions.add(btnReqBlood);

        hospHeader.add(hospTitleBlock, BorderLayout.WEST);
        hospHeader.add(hospActions, BorderLayout.EAST);
        cardHospitals.add(hospHeader, BorderLayout.NORTH);

        String[] cols = {"Facility Name", "Category / Type", "Location / Area", "Telephone", "Emergency Hotline"};
        hospitalTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        tblHospitals = new JTable(hospitalTableModel);
        tblHospitals.setFillsViewportHeight(true);
        tblHospitals.setRowHeight(28);
        tblHospitals.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblHospitals.setFont(ThemeManager.FONT_BODY);
        tblHospitals.getTableHeader().setFont(ThemeManager.FONT_BODY_BOLD);

        // Highlight Hotline column with distinctive color
        DefaultTableCellRenderer hotlineRenderer = new DefaultTableCellRenderer();
        hotlineRenderer.setForeground(ThemeManager.RED_PRIMARY);
        hotlineRenderer.setFont(ThemeManager.FONT_BODY_BOLD);
        tblHospitals.getColumnModel().getColumn(4).setCellRenderer(hotlineRenderer);

        cardHospitals.add(new JScrollPane(tblHospitals), BorderLayout.CENTER);
        centerPanel.add(cardHospitals, BorderLayout.CENTER);

        add(centerPanel, BorderLayout.CENTER);
    }

    /**
     * Updates the active location and re-fetches live weather, geo, and hospital directory.
     */
    public void updateLocation(String locationName, String cityName, double lat, double lon, String source) {
        String cleanCity = (cityName != null && !cityName.trim().isEmpty())
                ? cityName
                : LocationService.resolveDistrictName(locationName, lat, lon);

        currentLocation = new LocationService.GeoLocation(cleanCity, lat, lon, source);
        currentLocation.city = cleanCity;
        LocationService.setActiveLocation(currentLocation);

        lblLocationBadge.setText("Current Location: " + cleanCity + " (" + currentLocation.getFormattedCoordinates() + ") [" + source + "]");
        lblWeatherHeader.setText("🌤️ Live Weather & Logistics (" + cleanCity + ")");
        lblGeoHeader.setText("🗺️ Regional Geo & Upazilas (" + cleanCity + ")");
        lblHospTitle.setText("🏥 Needed Emergency Hospitals & Blood Transfusion Centers (" + cleanCity + ")");
        lblHospSubtitle.setText("Verified telephone numbers and 24/7 emergency hotlines for " + cleanCity + " (updates automatically when location changes)");

        refreshLiveData();

        // Notify parent frame so the top bar weather pill and nearby radar stay in sync
        if (parentFrame != null) {
            parentFrame.onActiveLocationChanged(cleanCity, lat, lon, source);
        }
    }

    /**
     * Refreshes all live API data based on current location.
     */
    public void refreshLiveData() {
        if (currentLocation == null) {
            currentLocation = LocationService.getActiveLocation();
        }

        final double lat = currentLocation.latitude;
        final double lon = currentLocation.longitude;
        final String city = currentLocation.city;

        lblApiStatus.setText("Syncing live API data for " + city + " (" + String.format(Locale.US, "%.2f, %.2f", lat, lon) + ")...");

        new Thread(() -> {
            KhulnaApiService.KhulnaWeatherData weather = KhulnaApiService.fetchLiveWeather(lat, lon, city);
            KhulnaApiService.KhulnaGeoData geo = KhulnaApiService.fetchLiveGeoData(city, lat, lon);
            List<KhulnaApiService.HospitalFacility> hospitals = KhulnaApiService.getHospitalsForLocation(city, lat, lon);

            SwingUtilities.invokeLater(() -> {
                // 1. Update Weather Card
                lblWeatherTemp.setText(weather.temperature + " °C");
                lblWeatherCond.setText(weather.condition + " • Wind: " + weather.windSpeed + " km/h");
                lblWeatherAdvice.setText(weather.dispatchAdvice);

                // 2. Update Geo & Upazilas Card
                lblGeoCoords.setText("Coords: " + geo.coordinates + " | Division: " + geo.division);
                pnlUpazilas.removeAll();
                for (String upz : geo.upazilas) {
                    JLabel badge = new JLabel(" " + upz + " ");
                    badge.setFont(ThemeManager.FONT_SMALL);
                    badge.setOpaque(true);
                    badge.setBackground(ThemeManager.isDarkMode() ? new Color(45, 55, 72) : new Color(226, 232, 240));
                    badge.setForeground(ThemeManager.isDarkMode() ? new Color(226, 232, 240) : new Color(45, 55, 72));
                    badge.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(ThemeManager.isDarkMode() ? new Color(74, 85, 104) : new Color(203, 213, 225), 1),
                            new EmptyBorder(3, 8, 3, 8)
                    ));
                    pnlUpazilas.add(badge);
                }
                pnlUpazilas.revalidate();
                pnlUpazilas.repaint();

                // 3. Update Hospitals Table (Needed hospital numbers for this location!)
                hospitalTableModel.setRowCount(0);
                for (KhulnaApiService.HospitalFacility h : hospitals) {
                    hospitalTableModel.addRow(new Object[]{
                            h.name,
                            h.type,
                            h.location,
                            h.phone,
                            h.emergencyContact
                    });
                }

                lblApiStatus.setText("Status: " + weather.status + " | " + geo.status + " | Updated: " + weather.lastUpdated);
            });
        }).start();
    }

    private void autoDetectIpAsync() {
        lblApiStatus.setText("Detecting your public IP address and coordinates across Bangladesh...");
        new Thread(() -> {
            LocationService.GeoLocation detected = LocationService.detectCurrentLocation();
            SwingUtilities.invokeLater(() -> {
                if (detected.isSuccess) {
                    updateLocation(detected.city + ", " + detected.region, detected.city, detected.latitude, detected.longitude, "Auto-IP Detection");
                    JOptionPane.showMessageDialog(this,
                            "Detected IP: " + detected.ip + "\n"
                                    + "City / Region: " + detected.city + ", " + detected.region + "\n"
                                    + "Coordinates: " + detected.getFormattedCoordinates() + "\n"
                                    + "Hospital directory & weather updated for " + detected.city + "!",
                            "Location Detected", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this,
                            "Could not auto-detect public IP (Internet offline or rate limited).\nUsing fallback reference location.",
                            "Detection Notice", JOptionPane.WARNING_MESSAGE);
                }
            });
        }).start();
    }

    private void showCustomGpsDialog() {
        JTextField txtCityOrAddress = new JTextField(currentLocation.city, 15);
        JTextField txtLat = new JTextField(String.format(Locale.US, "%.4f", currentLocation.latitude), 8);
        JTextField txtLon = new JTextField(String.format(Locale.US, "%.4f", currentLocation.longitude), 8);

        JPanel p = new JPanel(new GridLayout(3, 2, 8, 8));
        p.add(new JLabel("District / City Name:"));
        p.add(txtCityOrAddress);
        p.add(new JLabel("Latitude:"));
        p.add(txtLat);
        p.add(new JLabel("Longitude:"));
        p.add(txtLon);

        int res = JOptionPane.showConfirmDialog(this, p, "Enter Custom Location Coordinates", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                double lat = Double.parseDouble(txtLat.getText().trim());
                double lon = Double.parseDouble(txtLon.getText().trim());
                String cityName = txtCityOrAddress.getText().trim();
                updateLocation(cityName.isEmpty() ? "Custom GPS" : cityName, cityName, lat, lon, "Custom Coordinates");
            } catch (NumberFormatException ex) {
                String text = txtCityOrAddress.getText().trim();
                if (!text.isEmpty()) {
                    double[] coords = LocationService.geocodeAddress(text, text);
                    updateLocation(text, text, coords[0], coords[1], "Geocoded Address");
                } else {
                    JOptionPane.showMessageDialog(this, "Please enter valid numeric latitude and longitude.", "Invalid Input", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    private void copySelectedHospitalContact() {
        int row = tblHospitals.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a hospital facility row from the table first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String name = (String) hospitalTableModel.getValueAt(row, 0);
        String phone = (String) hospitalTableModel.getValueAt(row, 3);
        String hotline = (String) hospitalTableModel.getValueAt(row, 4);

        String textToCopy = name + "\nEmergency Hotline: " + hotline + "\nTelephone: " + phone;
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(textToCopy), null);

        JOptionPane.showMessageDialog(this,
                "Emergency hotline copied to clipboard:\n\n" + textToCopy,
                "Hotline Copied", JOptionPane.INFORMATION_MESSAGE);
    }
}
