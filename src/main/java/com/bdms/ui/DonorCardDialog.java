package com.bdms.ui;

import com.bdms.model.Donor;
import com.bdms.ui.components.CardPanel;
import com.bdms.ui.components.ModernButton;
import com.bdms.ui.components.StatusBadge;
import com.bdms.util.DateUtils;
import com.bdms.util.IconUtils;
import com.bdms.util.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.print.Printable;
import java.awt.print.PrinterJob;

/**
 * Modern Blood Donor Pass / Digital ID Card Preview & Print.
 * Great for university clubs, blood donation camps, and recognition certificates.
 */
public class DonorCardDialog extends JDialog {

    private final Donor donor;
    private JPanel cardPanel;

    public DonorCardDialog(JFrame parent, Donor donor) {
        super(parent, "Donor ID Card - " + donor.getName(), true);
        this.donor = donor;

        initUI();
    }

    private void initUI() {
        setSize(600, 460);
        setResizable(false);
        setLocationRelativeTo(getParent());

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(ThemeManager.isDarkMode() ? new Color(30, 31, 34) : new Color(245, 247, 250));
        root.setBorder(new EmptyBorder(20, 25, 20, 25));

        // Center: The Printable Donor Card
        cardPanel = new JPanel(new BorderLayout(0, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Card border outline
                g2.setColor(ThemeManager.RED_PRIMARY);
                g2.setStroke(new BasicStroke(2.0f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
                g2.dispose();
            }
        };
        cardPanel.setBackground(Color.WHITE);
        cardPanel.setBorder(new EmptyBorder(16, 20, 16, 20));

        // Card Top Banner
        JPanel topBanner = new JPanel(new BorderLayout());
        topBanner.setOpaque(false);

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brand.setOpaque(false);
        JLabel lblIcon = new JLabel(IconUtils.getBloodDropIcon(30, ThemeManager.RED_PRIMARY));
        JPanel brandText = new JPanel(new GridLayout(2, 1, 0, 2));
        brandText.setOpaque(false);
        JLabel lblOrg = new JLabel("NATIONAL BLOOD DONOR NETWORK");
        lblOrg.setFont(ThemeManager.FONT_BODY_BOLD);
        lblOrg.setForeground(ThemeManager.RED_PRIMARY);
        JLabel lblCardTitle = new JLabel("VOLUNTARY BLOOD DONOR PASS");
        lblCardTitle.setFont(ThemeManager.FONT_SMALL);
        lblCardTitle.setForeground(ThemeManager.GRAY_MUTED);
        brandText.add(lblOrg);
        brandText.add(lblCardTitle);
        brand.add(lblIcon);
        brand.add(brandText);

        JLabel lblCode = new JLabel(donor.getDonorCode());
        lblCode.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblCode.setForeground(ThemeManager.GRAY_MUTED);

        topBanner.add(brand, BorderLayout.WEST);
        topBanner.add(lblCode, BorderLayout.EAST);
        cardPanel.add(topBanner, BorderLayout.NORTH);

        // Center: Donor Details + Blood Group Badge
        JPanel center = new JPanel(new BorderLayout(15, 0));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, ThemeManager.GRAY_BORDER));

        // Left info
        JPanel infoGrid = new JPanel(new GridLayout(5, 2, 6, 6));
        infoGrid.setOpaque(false);
        infoGrid.setBorder(new EmptyBorder(10, 0, 10, 0));

        addCardField(infoGrid, "Donor Name:", donor.getName());
        addCardField(infoGrid, "Phone / Mobile:", donor.getPhone());
        addCardField(infoGrid, "Age / Gender:", donor.getAge() + " yrs / " + donor.getGender());
        addCardField(infoGrid, "City / Location:", donor.getCity() + (donor.getAddress() != null && !donor.getAddress().isEmpty() ? " (" + donor.getAddress() + ")" : ""));
        addCardField(infoGrid, "Last Donated:", DateUtils.formatDisplay(donor.getLastDonationDate()));

        center.add(infoGrid, BorderLayout.CENTER);

        // Right big Blood Badge
        JPanel bgBadgePanel = new JPanel(new BorderLayout());
        bgBadgePanel.setOpaque(false);
        bgBadgePanel.setPreferredSize(new Dimension(110, 0));

        JPanel circle = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ThemeManager.RED_PRIMARY);
                g2.fillOval(5, 10, getWidth() - 10, getHeight() - 20);
                g2.dispose();
            }
        };
        circle.setOpaque(false);
        JLabel lblBg = new JLabel(donor.getBloodGroup(), SwingConstants.CENTER);
        lblBg.setFont(new Font("Segoe UI", Font.BOLD, 30));
        lblBg.setForeground(Color.WHITE);
        circle.add(lblBg, BorderLayout.CENTER);

        bgBadgePanel.add(circle, BorderLayout.CENTER);
        center.add(bgBadgePanel, BorderLayout.EAST);

        cardPanel.add(center, BorderLayout.CENTER);

        // Bottom Footer of Card
        JPanel cardFooter = new JPanel(new BorderLayout());
        cardFooter.setOpaque(false);

        StatusBadge status = donor.isEligible() ?
                StatusBadge.eligible("ELIGIBLE DONOR NOW") :
                StatusBadge.waiting("SAFE GAP: " + donor.getDaysUntilEligible() + " DAYS LEFT");

        JLabel lblMotto = new JLabel("Save a life, give blood! • Voluntary Blood Donor Program");
        lblMotto.setFont(ThemeManager.FONT_SMALL);
        lblMotto.setForeground(ThemeManager.GRAY_MUTED);

        cardFooter.add(status, BorderLayout.WEST);
        cardFooter.add(lblMotto, BorderLayout.EAST);
        cardPanel.add(cardFooter, BorderLayout.SOUTH);

        root.add(cardPanel, BorderLayout.CENTER);

        // Dialog Bottom Buttons
        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBar.setOpaque(false);

        ModernButton btnPrint = new ModernButton("Print Donor Pass", ModernButton.Style.PRIMARY, IconUtils.getCardIdIcon(14, Color.WHITE));
        btnPrint.setPreferredSize(new Dimension(150, 36));
        btnPrint.setToolTipText("Send printable donor ID pass to system printer or PDF printer");
        btnPrint.addActionListener(e -> printCard());

        ModernButton btnClose = new ModernButton("Close", ModernButton.Style.SECONDARY);
        btnClose.setPreferredSize(new Dimension(85, 36));
        btnClose.addActionListener(e -> dispose());

        btnBar.add(btnPrint);
        btnBar.add(btnClose);
        root.add(btnBar, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void addCardField(JPanel panel, String label, String value) {
        JLabel l = new JLabel(label);
        l.setFont(ThemeManager.FONT_BODY_BOLD);
        l.setForeground(ThemeManager.GRAY_MUTED);

        JLabel v = new JLabel(value != null && !value.isEmpty() ? value : "N/A");
        v.setFont(ThemeManager.FONT_BODY_BOLD);
        v.setForeground(Color.BLACK);

        panel.add(l);
        panel.add(v);
    }

    private void printCard() {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Donor ID Card - " + donor.getName());

        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) return Printable.NO_SUCH_PAGE;
            Graphics2D g2 = (Graphics2D) graphics;
            g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            cardPanel.printAll(g2);
            return Printable.PAGE_EXISTS;
        });

        if (job.printDialog()) {
            try {
                job.print();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Print error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
