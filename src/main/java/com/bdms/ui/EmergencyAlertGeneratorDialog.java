package com.bdms.ui;

import com.bdms.model.BloodRequest;
import com.bdms.model.Donor;
import com.bdms.ui.components.CardPanel;
import com.bdms.ui.components.ModernButton;
import com.bdms.util.IconUtils;
import com.bdms.util.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;

/**
 * Emergency Blood Request SMS / WhatsApp Broadcast Message Generator.
 * Quickly creates formatted emergency text ready to share with volunteer groups and donors.
 */
public class EmergencyAlertGeneratorDialog extends JDialog {

    private final JTextArea txtMessage;

    public EmergencyAlertGeneratorDialog(JFrame parent, BloodRequest req) {
        super(parent, "Emergency Blood Broadcast Message Generator", true);

        setSize(560, 440);
        setLocationRelativeTo(parent);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeManager.isDarkMode() ? new Color(30, 31, 34) : new Color(245, 247, 250));
        root.setBorder(new EmptyBorder(16, 20, 16, 20));

        // Header
        JPanel header = new JPanel(new GridLayout(2, 1, 0, 4));
        header.setOpaque(false);
        JLabel lblTitle = new JLabel("🚨 Emergency Broadcast Message Composer");
        lblTitle.setFont(ThemeManager.FONT_HEADER);
        lblTitle.setForeground(ThemeManager.RED_PRIMARY);

        JLabel lblSub = new JLabel("Copy this formatted text to dispatch to WhatsApp groups, Facebook, or SMS to find donors.");
        lblSub.setFont(ThemeManager.FONT_SMALL);
        lblSub.setForeground(ThemeManager.GRAY_MUTED);

        header.add(lblTitle);
        header.add(lblSub);
        root.add(header, BorderLayout.NORTH);

        // Center: Editable Text Area
        CardPanel card = new CardPanel(14);
        card.setLayout(new BorderLayout());

        txtMessage = new JTextArea();
        txtMessage.setFont(new Font("Consolas", Font.PLAIN, 13));
        txtMessage.setLineWrap(true);
        txtMessage.setWrapStyleWord(true);

        // Prepopulate text
        String bg = req != null ? req.getBloodGroup() : "O+";
        String patient = req != null ? req.getPatientName() : "Emergency Patient";
        String hospital = req != null ? req.getHospital() : "Khulna Medical College Hospital (KMCH)";
        String city = req != null ? req.getCity() : "Khulna";
        int units = req != null ? req.getUnitsNeeded() : 1;
        String phone = req != null ? req.getContactPhone() : "017XXXXXXXX";
        String urgency = req != null ? req.getUrgency().toUpperCase() : "CRITICAL";

        String template = "🚨 URGENT BLOOD NEEDED (" + urgency + ") 🚨\n\n"
                + "🩸 Blood Group Required: " + bg + "\n"
                + "👤 Patient Name: " + patient + "\n"
                + "🏥 Hospital: " + hospital + " (" + city + ")\n"
                + "📦 Units Needed: " + units + " Bag(s)\n"
                + "📞 Attendant Contact: " + phone + "\n\n"
                + "⚠️ Safe Interval Reminder: Donors must not have donated within the last 90 days.\n\n"
                + "Verified via National Blood Donation Management System (BDMS).\n"
                + "Please share with any eligible " + bg + " donors in " + city + "!";

        txtMessage.setText(template);
        card.add(new JScrollPane(txtMessage), BorderLayout.CENTER);
        root.add(card, BorderLayout.CENTER);

        // Buttons
        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBar.setOpaque(false);

        ModernButton btnCopy = new ModernButton("Copy to Clipboard", ModernButton.Style.PRIMARY, IconUtils.getCheckIcon(14, Color.WHITE));
        btnCopy.setPreferredSize(new Dimension(165, 36));
        btnCopy.setToolTipText("Copy emergency text to system clipboard");
        btnCopy.addActionListener(e -> {
            String text = txtMessage.getText();
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
            JOptionPane.showMessageDialog(this, "Emergency message copied to clipboard!", "Copied", JOptionPane.INFORMATION_MESSAGE);
        });

        ModernButton btnClose = new ModernButton("Close", ModernButton.Style.SECONDARY);
        btnClose.setPreferredSize(new Dimension(85, 36));
        btnClose.addActionListener(e -> dispose());

        btnBar.add(btnCopy);
        btnBar.add(btnClose);
        root.add(btnBar, BorderLayout.SOUTH);

        setContentPane(root);
    }

    public EmergencyAlertGeneratorDialog(JFrame parent, Donor donor, String targetLocation) {
        super(parent, "Emergency Nearby Donor Alert - " + (donor != null ? donor.getName() : "Volunteer"), true);

        setSize(580, 470);
        setLocationRelativeTo(parent);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeManager.isDarkMode() ? new Color(30, 31, 34) : new Color(245, 247, 250));
        root.setBorder(new EmptyBorder(16, 20, 16, 20));

        // Header
        JPanel header = new JPanel(new GridLayout(2, 1, 0, 4));
        header.setOpaque(false);
        JLabel lblTitle = new JLabel("🚨 Emergency Proximity Donor Alert Composer");
        lblTitle.setFont(ThemeManager.FONT_HEADER);
        lblTitle.setForeground(ThemeManager.RED_PRIMARY);

        JLabel lblSub = new JLabel("Copy this formatted alert to contact volunteer donors or dispatch emergency transport.");
        lblSub.setFont(ThemeManager.FONT_SMALL);
        lblSub.setForeground(ThemeManager.GRAY_MUTED);

        header.add(lblTitle);
        header.add(lblSub);
        root.add(header, BorderLayout.NORTH);

        // Center: Editable Text Area
        CardPanel card = new CardPanel(14);
        card.setLayout(new BorderLayout());

        txtMessage = new JTextArea();
        txtMessage.setFont(new Font("Consolas", Font.PLAIN, 13));
        txtMessage.setLineWrap(true);
        txtMessage.setWrapStyleWord(true);

        String bg = donor != null ? donor.getBloodGroup() : "Any";
        String name = donor != null ? donor.getName() : "Volunteer Donor";
        String code = donor != null ? donor.getDonorCode() : "N/A";
        String phone = donor != null ? donor.getPhone() : "N/A";
        String distStr = (donor != null && donor.getDistanceKm() >= 0) ? donor.getFormattedDistance() : "Nearby (~10 km)";
        String timeStr = (donor != null && donor.getDistanceKm() >= 0) ? donor.getEstimatedTravelTime() : "~15 min";
        String city = donor != null ? donor.getCity() : "Khulna";
        String addr = donor != null ? donor.getAddress() : "";
        String eligibility = donor != null ? donor.getEligibilityStatusText() : "Verified";

        String template = "🚨 URGENT BLOOD DONOR PROXIMITY ALERT 🚨\n\n"
                + "🩸 Blood Group: " + bg + "\n"
                + "👤 Nearby Donor: " + name + " (ID: " + code + ")\n"
                + "📞 Contact Phone: " + phone + "\n"
                + "📍 Donor Location: " + addr + (addr.isEmpty() ? "" : ", ") + city + "\n"
                + "📏 Distance to Recipient: " + distStr + " (Est. Transit: " + timeStr + ")\n"
                + "🏥 Hospital / Destination: " + (targetLocation != null && !targetLocation.isEmpty() ? targetLocation : "Emergency Blood Bank") + "\n\n"
                + "📋 Eligibility Status: " + eligibility + "\n"
                + "⚠️ Safe Interval Reminder: Must maintain 90 days gap between donations.\n\n"
                + "Dispatched via BDMS Nearby Donor Radar (Bangladesh).";

        txtMessage.setText(template);
        card.add(new JScrollPane(txtMessage), BorderLayout.CENTER);
        root.add(card, BorderLayout.CENTER);

        // Buttons
        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBar.setOpaque(false);

        ModernButton btnCopy = new ModernButton("Copy to Clipboard", ModernButton.Style.PRIMARY, IconUtils.getCheckIcon(14, Color.WHITE));
        btnCopy.setPreferredSize(new Dimension(165, 36));
        btnCopy.setToolTipText("Copy emergency alert to system clipboard");
        btnCopy.addActionListener(e -> {
            String text = txtMessage.getText();
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
            JOptionPane.showMessageDialog(this, "Emergency alert copied to clipboard!", "Copied", JOptionPane.INFORMATION_MESSAGE);
        });

        ModernButton btnClose = new ModernButton("Close", ModernButton.Style.SECONDARY);
        btnClose.setPreferredSize(new Dimension(85, 36));
        btnClose.addActionListener(e -> dispose());

        btnBar.add(btnCopy);
        btnBar.add(btnClose);
        root.add(btnBar, BorderLayout.SOUTH);

        setContentPane(root);
    }
}
