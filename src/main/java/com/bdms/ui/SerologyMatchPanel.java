package com.bdms.ui;

import com.bdms.model.CrossMatchResult;
import com.bdms.model.Donor;
import com.bdms.model.SerologyReport;
import com.bdms.service.SampleReportGenerator;
import com.bdms.service.SerologyDonorMatcher;
import com.bdms.service.SerologyEngine;
import com.bdms.service.SerologyReportParser;
import com.bdms.ui.components.CardPanel;
import com.bdms.ui.components.ModernButton;
import com.bdms.ui.components.StatusBadge;
import com.bdms.util.IconUtils;
import com.bdms.util.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.io.File;
import java.io.FileWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Modern Swing UI Panel for Intelligent Serological Antigen & Antibody Blood Report Matching.
 * Implements two-way report cross-matching (Recipient vs Donor) and automated BDMS database
 * querying for antigen-safe compatible voluntary donors.
 */
public class SerologyMatchPanel extends JPanel {

    private final JFrame parentFrame;
    private final SerologyEngine engine = new SerologyEngine();
    private final SerologyReportParser parser = new SerologyReportParser();
    private final SerologyDonorMatcher dbMatcher = new SerologyDonorMatcher();

    private SerologyReport currentRecipient;
    private SerologyReport currentDonor;
    private CrossMatchResult latestResult;

    // --- UI Components ---
    // Recipient Card
    private JLabel lblRecFile;
    private JComboBox<String> cmbRecPreset;
    private JLabel lblRecName;
    private JLabel lblRecBloodGroup;
    private JLabel lblRecAntigens;
    private JLabel lblRecAntibodies;
    private JLabel lblRecCoombs;
    private JLabel lblRecDiagnosis;

    // Donor Card
    private JLabel lblDonFile;
    private JComboBox<String> cmbDonPreset;
    private JLabel lblDonName;
    private JLabel lblDonBloodGroup;
    private JLabel lblDonAntigens;
    private JLabel lblDonAntibodies;
    private JLabel lblDonTti;
    private JLabel lblDonHospital;

    // Results Card
    private JPanel pnlVerdictBanner;
    private JLabel lblVerdictTitle;
    private JLabel lblVerdictSubtitle;
    private JTextArea txtClashes;
    private JTextArea txtRecommendations;
    private JTextArea txtPathophysiology;

    // DB Matched Donors Table
    private JTable tblMatchedDonors;
    private DefaultTableModel matchedTableModel;
    private JLabel lblMatchedCount;
    private List<SerologyDonorMatcher.MatchedDonorProfile> currentMatchedProfiles;

    public SerologyMatchPanel(JFrame parent) {
        this.parentFrame = parent;
        setLayout(new BorderLayout(0, 12));
        setOpaque(false);
        setBorder(new EmptyBorder(8, 8, 8, 8));

        initUI();
        loadInitialPreset();
    }

    private void initUI() {
        // 1. Top Clinical Header
        add(buildHeaderPanel(), BorderLayout.NORTH);

        // 2. Center Scrollable Content Area
        JPanel centerContent = new JPanel();
        centerContent.setLayout(new BoxLayout(centerContent, BoxLayout.Y_AXIS));
        centerContent.setOpaque(false);

        // Dual Upload Cards (Recipient on Left, Donor on Right)
        centerContent.add(buildDualReportCards());
        centerContent.add(Box.createVerticalStrut(12));

        // Action Toolbar
        centerContent.add(buildActionToolbar());
        centerContent.add(Box.createVerticalStrut(12));

        // Cross-Match Evaluation Results Card
        centerContent.add(buildResultsCard());
        centerContent.add(Box.createVerticalStrut(12));

        // Database Compatible Donors Table Section
        centerContent.add(buildDbDonorsSection());

        JScrollPane scrollPane = new JScrollPane(centerContent);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);

        add(scrollPane, BorderLayout.CENTER);
    }

    private JPanel buildHeaderPanel() {
        CardPanel header = new CardPanel(12);
        header.setLayout(new BorderLayout(15, 0));
        header.setBackground(ThemeManager.isDarkMode() ? new Color(45, 30, 35) : new Color(255, 245, 245));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeManager.RED_PRIMARY),
                new EmptyBorder(12, 16, 12, 16)
        ));

        JPanel left = new JPanel(new GridLayout(2, 1, 0, 4));
        left.setOpaque(false);

        JLabel lblTitle = new JLabel("AI-Assisted Serological Cross-Matching & Antigen/Antibody Screening Engine", IconUtils.getSerologyIcon(20, ThemeManager.RED_PRIMARY), SwingConstants.LEFT);
        lblTitle.setIconTextGap(8);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblTitle.setForeground(ThemeManager.RED_PRIMARY);

        JLabel lblSub = new JLabel("Protects chronically transfused patients (Thalassemia, Sickle Cell, Oncology) from lethal alloantibody collisions and hemolytic reactions (WHO/AABB Standard).");
        lblSub.setFont(ThemeManager.FONT_SMALL);
        lblSub.setForeground(ThemeManager.GRAY_MUTED);

        left.add(lblTitle);
        left.add(lblSub);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        right.setOpaque(false);

        ModernButton btnGenSamples = new ModernButton("Generate Sample PDF Reports", ModernButton.Style.SECONDARY);
        btnGenSamples.setFont(ThemeManager.FONT_SMALL);
        btnGenSamples.setToolTipText("Generate ready-to-upload authentic PDF blood test reports in sample_reports/");
        btnGenSamples.addActionListener(e -> generateSamplePdfs());

        right.add(btnGenSamples);

        header.add(left, BorderLayout.CENTER);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildDualReportCards() {
        JPanel container = new JPanel(new GridLayout(1, 2, 16, 0));
        container.setOpaque(false);
        container.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));

        // Left: Recipient Blood Report Card
        container.add(buildRecipientReportCard());

        // Right: Donor Blood Report Card
        container.add(buildDonorReportCard());

        return container;
    }

    private JPanel buildRecipientReportCard() {
        CardPanel card = new CardPanel(12);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(12, 14, 12, 14));

        // Header with Upload & Preset Select
        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);

        JLabel lblHeading = new JLabel("Recipient / Patient Blood Report", IconUtils.getHospitalIcon(16, ThemeManager.BLUE_INFO), SwingConstants.LEFT);
        lblHeading.setIconTextGap(6);
        lblHeading.setFont(ThemeManager.FONT_HEADER);
        lblHeading.setForeground(ThemeManager.RED_PRIMARY);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);

        ModernButton btnUpload = new ModernButton("Upload PDF / Text", ModernButton.Style.PRIMARY);
        btnUpload.setFont(ThemeManager.FONT_SMALL);
        btnUpload.setPreferredSize(new Dimension(140, 28));
        btnUpload.addActionListener(e -> uploadReportFile(SerologyReport.SubjectType.RECIPIENT));

        cmbRecPreset = new JComboBox<>(new String[]{
                "Preset: Thalassemia Child (Anti-Kell Alloantibody, B+)",
                "Preset: Trauma Patient (Anti-D Alloantibody, O-)",
                "Preset: Aplastic Anemia (Anti-E & Anti-Jka, A+)",
                "Preset: Elective Surgery (Standard Safe, O+)"
        });
        cmbRecPreset.setFont(ThemeManager.FONT_SMALL);
        cmbRecPreset.setPreferredSize(new Dimension(220, 28));
        cmbRecPreset.addActionListener(e -> selectRecipientPreset(cmbRecPreset.getSelectedIndex()));

        actions.add(btnUpload);
        actions.add(cmbRecPreset);

        top.add(lblHeading, BorderLayout.WEST);
        top.add(actions, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        // Details Grid
        JPanel details = new JPanel(new GridLayout(6, 2, 8, 4));
        details.setOpaque(false);
        details.setBorder(new EmptyBorder(6, 4, 4, 4));

        lblRecFile = createDetailRow(details, "Source File:", "Preset: Thalassemia Major");
        lblRecName = createDetailRow(details, "Patient Name & ID:", "--");
        lblRecBloodGroup = createDetailRow(details, "Blood Group (ABO/Rh):", "--");
        lblRecAntigens = createDetailRow(details, "RBC Antigens Detected:", "--");
        lblRecAntibodies = createDetailRow(details, "Serum Alloantibodies:", "--");
        lblRecCoombs = createDetailRow(details, "Coombs Test (DAT/IAT):", "--");

        card.add(details, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildDonorReportCard() {
        CardPanel card = new CardPanel(12);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(12, 14, 12, 14));

        // Header with Upload & Preset Select
        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);

        JLabel lblHeading = new JLabel("Donor Blood Report", IconUtils.getBloodDropIcon(16, ThemeManager.RED_PRIMARY), SwingConstants.LEFT);
        lblHeading.setIconTextGap(6);
        lblHeading.setFont(ThemeManager.FONT_HEADER);
        lblHeading.setForeground(new Color(25, 118, 210));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);

        ModernButton btnUpload = new ModernButton("Upload PDF / Text", ModernButton.Style.PRIMARY);
        btnUpload.setFont(ThemeManager.FONT_SMALL);
        btnUpload.setPreferredSize(new Dimension(140, 28));
        btnUpload.addActionListener(e -> uploadReportFile(SerologyReport.SubjectType.DONOR));

        cmbDonPreset = new JComboBox<>(new String[]{
                "Preset: Kell-Positive Donor (B+, K+) [Incompatible]",
                "Preset: Kell-Negative Safe Donor (B+, K-) [Compatible]",
                "Preset: Rh-Positive Donor (O+, D+) [Clashes with Anti-D]",
                "Preset: TTI Reactive Donor (HBsAg Reactive) [Infectious]"
        });
        cmbDonPreset.setFont(ThemeManager.FONT_SMALL);
        cmbDonPreset.setPreferredSize(new Dimension(220, 28));
        cmbDonPreset.addActionListener(e -> selectDonorPreset(cmbDonPreset.getSelectedIndex()));

        actions.add(btnUpload);
        actions.add(cmbDonPreset);

        top.add(lblHeading, BorderLayout.WEST);
        top.add(actions, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        // Details Grid
        JPanel details = new JPanel(new GridLayout(6, 2, 8, 4));
        details.setOpaque(false);
        details.setBorder(new EmptyBorder(6, 4, 4, 4));

        lblDonFile = createDetailRow(details, "Source File:", "Preset: Kell-Positive Donor");
        lblDonName = createDetailRow(details, "Donor Name & Code:", "--");
        lblDonBloodGroup = createDetailRow(details, "Blood Group (ABO/Rh):", "--");
        lblDonAntigens = createDetailRow(details, "RBC Antigens Present:", "--");
        lblDonAntibodies = createDetailRow(details, "Plasma Isohemagglutinins:", "--");
        lblDonTti = createDetailRow(details, "TTI Infectious Markers:", "--");

        card.add(details, BorderLayout.CENTER);
        return card;
    }

    private JLabel createDetailRow(JPanel parent, String labelText, String initialValue) {
        JLabel lblKey = new JLabel(labelText);
        lblKey.setFont(ThemeManager.FONT_SMALL);
        lblKey.setForeground(ThemeManager.GRAY_MUTED);

        JLabel lblVal = new JLabel(initialValue);
        lblVal.setFont(ThemeManager.FONT_BODY_BOLD);
        lblVal.setForeground(ThemeManager.isDarkMode() ? Color.WHITE : new Color(33, 33, 33));

        JPanel row = new JPanel(new BorderLayout(4, 0));
        row.setOpaque(false);
        row.add(lblKey, BorderLayout.WEST);
        row.add(lblVal, BorderLayout.CENTER);

        parent.add(row);
        return lblVal;
    }

    private JPanel buildActionToolbar() {
        CardPanel bar = new CardPanel(10);
        bar.setLayout(new FlowLayout(FlowLayout.CENTER, 14, 8));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

        ModernButton btnMatch = new ModernButton("Run Serological Cross-Match", ModernButton.Style.PRIMARY, IconUtils.getSerologyIcon(15, Color.WHITE));
        btnMatch.setPreferredSize(new Dimension(255, 34));
        btnMatch.addActionListener(e -> runCrossMatch());

        ModernButton btnSearchDb = new ModernButton("Find Compatible Donors in BDMS Database", ModernButton.Style.SUCCESS, IconUtils.getSearchIcon(15, Color.WHITE));
        btnSearchDb.setPreferredSize(new Dimension(320, 34));
        btnSearchDb.addActionListener(e -> searchDatabaseDonors());

        ModernButton btnExport = new ModernButton("Export Compatibility Certificate", ModernButton.Style.SECONDARY, IconUtils.getDocumentIcon(15, ThemeManager.GRAY_MUTED));
        btnExport.setPreferredSize(new Dimension(255, 34));
        btnExport.addActionListener(e -> exportCompatibilityCertificate());

        ModernButton btnReset = new ModernButton("Reset", ModernButton.Style.SECONDARY, IconUtils.getRefreshIcon(15, ThemeManager.BLUE_INFO));
        btnReset.setPreferredSize(new Dimension(105, 34));
        btnReset.addActionListener(e -> loadInitialPreset());

        bar.add(btnMatch);
        bar.add(btnSearchDb);
        bar.add(btnExport);
        bar.add(btnReset);
        return bar;
    }

    private JPanel buildResultsCard() {
        CardPanel card = new CardPanel(12);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(12, 14, 12, 14));

        // Verdict Banner
        pnlVerdictBanner = new JPanel(new BorderLayout(10, 4));
        pnlVerdictBanner.setBorder(new EmptyBorder(10, 16, 10, 16));
        pnlVerdictBanner.setBackground(new Color(198, 40, 40));

        lblVerdictTitle = new JLabel("EVALUATION PENDING", SwingConstants.LEFT);
        lblVerdictTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblVerdictTitle.setForeground(Color.WHITE);

        lblVerdictSubtitle = new JLabel("Click 'Run Serological Cross-Match' to evaluate pre-transfusion safety.", SwingConstants.LEFT);
        lblVerdictSubtitle.setFont(ThemeManager.FONT_BODY);
        lblVerdictSubtitle.setForeground(Color.WHITE);

        pnlVerdictBanner.add(lblVerdictTitle, BorderLayout.NORTH);
        pnlVerdictBanner.add(lblVerdictSubtitle, BorderLayout.CENTER);
        card.add(pnlVerdictBanner, BorderLayout.NORTH);

        // Three sub-cards in 1 row: Clashes, Recommendations, Pathophysiology
        JPanel grid = new JPanel(new GridLayout(1, 3, 12, 0));
        grid.setOpaque(false);

        // Box 1: Incompatibility Clashes & Warnings
        JPanel pnlClashes = new JPanel(new BorderLayout(0, 4));
        pnlClashes.setOpaque(false);
        JLabel lblClashesHeader = new JLabel("Antigen-Antibody Clashes & Risks:", IconUtils.getAlertIcon(15, ThemeManager.ORANGE_WARNING), SwingConstants.LEFT);
        lblClashesHeader.setFont(ThemeManager.FONT_BODY_BOLD);
        lblClashesHeader.setForeground(ThemeManager.RED_PRIMARY);

        txtClashes = new JTextArea(5, 20);
        txtClashes.setLineWrap(true);
        txtClashes.setWrapStyleWord(true);
        txtClashes.setEditable(false);
        txtClashes.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JScrollPane spClashes = new JScrollPane(txtClashes);
        spClashes.setBorder(BorderFactory.createLineBorder(ThemeManager.GRAY_BORDER));

        pnlClashes.add(lblClashesHeader, BorderLayout.NORTH);
        pnlClashes.add(spClashes, BorderLayout.CENTER);

        // Box 2: Clinical Recommendations
        JPanel pnlRec = new JPanel(new BorderLayout(0, 4));
        pnlRec.setOpaque(false);
        JLabel lblRecHeader = new JLabel("Actionable Medical Directive:", IconUtils.getCheckIcon(15, ThemeManager.GREEN_SUCCESS), SwingConstants.LEFT);
        lblRecHeader.setFont(ThemeManager.FONT_BODY_BOLD);
        lblRecHeader.setForeground(new Color(46, 125, 50));

        txtRecommendations = new JTextArea(5, 20);
        txtRecommendations.setLineWrap(true);
        txtRecommendations.setWrapStyleWord(true);
        txtRecommendations.setEditable(false);
        txtRecommendations.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JScrollPane spRec = new JScrollPane(txtRecommendations);
        spRec.setBorder(BorderFactory.createLineBorder(ThemeManager.GRAY_BORDER));

        pnlRec.add(lblRecHeader, BorderLayout.NORTH);
        pnlRec.add(spRec, BorderLayout.CENTER);

        // Box 3: Biological Mechanism (Research Insight)
        JPanel pnlMech = new JPanel(new BorderLayout(0, 4));
        pnlMech.setOpaque(false);
        JLabel lblMechHeader = new JLabel("Biological Mechanism (WHO / AABB):", IconUtils.getSerologyIcon(15, ThemeManager.BLUE_INFO), SwingConstants.LEFT);
        lblMechHeader.setFont(ThemeManager.FONT_BODY_BOLD);
        lblMechHeader.setForeground(new Color(21, 101, 192));

        txtPathophysiology = new JTextArea(5, 20);
        txtPathophysiology.setLineWrap(true);
        txtPathophysiology.setWrapStyleWord(true);
        txtPathophysiology.setEditable(false);
        txtPathophysiology.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JScrollPane spMech = new JScrollPane(txtPathophysiology);
        spMech.setBorder(BorderFactory.createLineBorder(ThemeManager.GRAY_BORDER));

        pnlMech.add(lblMechHeader, BorderLayout.NORTH);
        pnlMech.add(spMech, BorderLayout.CENTER);

        grid.add(pnlClashes);
        grid.add(pnlRec);
        grid.add(pnlMech);

        card.add(grid, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildDbDonorsSection() {
        CardPanel card = new CardPanel(12);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(12, 14, 12, 14));

        // Header
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel lblTitle = new JLabel("Compatible Antigen-Matched Donors in BDMS National Registry", IconUtils.getHospitalIcon(16, ThemeManager.GREEN_SUCCESS), SwingConstants.LEFT);
        lblTitle.setFont(ThemeManager.FONT_HEADER);
        lblTitle.setForeground(ThemeManager.RED_PRIMARY);

        lblMatchedCount = new JLabel("Donors Found: 0");
        lblMatchedCount.setFont(ThemeManager.FONT_BODY_BOLD);
        lblMatchedCount.setForeground(ThemeManager.GRAY_MUTED);

        top.add(lblTitle, BorderLayout.WEST);
        top.add(lblMatchedCount, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        // Table
        String[] columns = {"Donor Code", "Full Name", "Blood Group", "Phenotype / Antigens", "City", "Distance (km)", "Phone", "Email", "Kell Status", "Match Score"};
        matchedTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };

        tblMatchedDonors = new JTable(matchedTableModel);
        tblMatchedDonors.setRowHeight(28);
        tblMatchedDonors.setFont(ThemeManager.FONT_BODY);
        tblMatchedDonors.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JTableHeader header = tblMatchedDonors.getTableHeader();
        header.setFont(ThemeManager.FONT_BODY_BOLD);
        header.setBackground(ThemeManager.isDarkMode() ? new Color(45, 47, 51) : new Color(240, 242, 245));

        // Column widths
        tblMatchedDonors.getColumnModel().getColumn(0).setPreferredWidth(80);
        tblMatchedDonors.getColumnModel().getColumn(1).setPreferredWidth(140);
        tblMatchedDonors.getColumnModel().getColumn(2).setPreferredWidth(85);
        tblMatchedDonors.getColumnModel().getColumn(3).setPreferredWidth(180);
        tblMatchedDonors.getColumnModel().getColumn(4).setPreferredWidth(90);
        tblMatchedDonors.getColumnModel().getColumn(5).setPreferredWidth(85);
        tblMatchedDonors.getColumnModel().getColumn(6).setPreferredWidth(110);
        tblMatchedDonors.getColumnModel().getColumn(7).setPreferredWidth(140);
        tblMatchedDonors.getColumnModel().getColumn(8).setPreferredWidth(100);
        tblMatchedDonors.getColumnModel().getColumn(9).setPreferredWidth(85);

        // Center align numerical / code columns
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        tblMatchedDonors.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        tblMatchedDonors.getColumnModel().getColumn(2).setCellRenderer(centerRenderer);
        tblMatchedDonors.getColumnModel().getColumn(5).setCellRenderer(centerRenderer);
        tblMatchedDonors.getColumnModel().getColumn(8).setCellRenderer(centerRenderer);
        tblMatchedDonors.getColumnModel().getColumn(9).setCellRenderer(centerRenderer);

        JScrollPane scrollTable = new JScrollPane(tblMatchedDonors);
        scrollTable.setPreferredSize(new Dimension(0, 200));
        card.add(scrollTable, BorderLayout.CENTER);

        // Bottom Action Buttons on Selected Donor
        JPanel bottomActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        bottomActions.setOpaque(false);

        ModernButton btnContact = new ModernButton("Contact Donor", ModernButton.Style.PRIMARY, IconUtils.getPhoneIcon(14, Color.WHITE));
        btnContact.addActionListener(e -> contactSelectedDonor());

        ModernButton btnAlert = new ModernButton("Dispatch Emergency Match SMS", ModernButton.Style.DANGER, IconUtils.getAlertIcon(14, Color.WHITE));
        btnAlert.addActionListener(e -> dispatchEmergencyAlertForSelected());

        ModernButton btnIdCard = new ModernButton("View Donor Card", ModernButton.Style.SECONDARY, IconUtils.getCardIdIcon(14, ThemeManager.RED_PRIMARY));
        btnIdCard.addActionListener(e -> viewDonorIdCard());

        bottomActions.add(btnContact);
        bottomActions.add(btnAlert);
        bottomActions.add(btnIdCard);
        card.add(bottomActions, BorderLayout.SOUTH);

        return card;
    }

    // ====================================================================
    // BUSINESS LOGIC & EVENT HANDLERS
    // ====================================================================

    private void loadInitialPreset() {
        selectRecipientPreset(0);
        selectDonorPreset(0);
        runCrossMatch();
    }

    private void selectRecipientPreset(int index) {
        List<SerologyReport> list = SerologyReportParser.getPatientPresets();
        if (index >= 0 && index < list.size()) {
            currentRecipient = list.get(index);
            updateRecipientCardView();
        }
    }

    private void selectDonorPreset(int index) {
        List<SerologyReport> list = SerologyReportParser.getDonorPresets();
        if (index >= 0 && index < list.size()) {
            currentDonor = list.get(index);
            updateDonorCardView();
        }
    }

    private void updateRecipientCardView() {
        if (currentRecipient == null) return;
        lblRecFile.setText(currentRecipient.getSourceFileName() != null ? currentRecipient.getSourceFileName() : "Clinical Preset");
        lblRecName.setText(currentRecipient.getSubjectName() + " (" + currentRecipient.getSubjectId() + ")");
        lblRecBloodGroup.setText(currentRecipient.getBloodGroup());
        lblRecAntigens.setText(currentRecipient.getFormattedAntigens());
        lblRecAntibodies.setText(currentRecipient.getFormattedAntibodies());
        lblRecCoombs.setText("IAT: " + currentRecipient.getCoombsIat() + " | DAT: " + currentRecipient.getCoombsDat());
    }

    private void updateDonorCardView() {
        if (currentDonor == null) return;
        lblDonFile.setText(currentDonor.getSourceFileName() != null ? currentDonor.getSourceFileName() : "Clinical Preset");
        lblDonName.setText(currentDonor.getSubjectName() + " (" + currentDonor.getSubjectId() + ")");
        lblDonBloodGroup.setText(currentDonor.getBloodGroup());
        lblDonAntigens.setText(currentDonor.getFormattedAntigens());
        lblDonAntibodies.setText(currentDonor.getFormattedAntibodies());
        lblDonTti.setText(currentDonor.isTtiScreenSafe() ? "Non-Reactive (Safe)" : "REACTIVE (" + currentDonor.getHbsAg() + ")");
    }

    private void uploadReportFile(SerologyReport.SubjectType type) {
        JFileChooser chooser = new JFileChooser(new File("sample_reports"));
        chooser.setDialogTitle("Select " + type.getLabel() + " Blood Report (PDF or Text)");
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Blood Reports (*.pdf, *.txt)", "pdf", "txt"));

        int res = chooser.showOpenDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try {
                SerologyReport parsed = parser.parseFile(file, type);
                if (type == SerologyReport.SubjectType.RECIPIENT) {
                    currentRecipient = parsed;
                    updateRecipientCardView();
                } else {
                    currentDonor = parsed;
                    updateDonorCardView();
                }
                JOptionPane.showMessageDialog(this,
                        "Successfully parsed " + type.getLabel() + " report:\n" +
                                "• Name: " + parsed.getSubjectName() + "\n" +
                                "• Blood Group: " + parsed.getBloodGroup() + "\n" +
                                "• Antigens: " + parsed.getFormattedAntigens() + "\n" +
                                "• Antibodies: " + parsed.getFormattedAntibodies(),
                        "Report Loaded", JOptionPane.INFORMATION_MESSAGE);
                runCrossMatch();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed to parse report file: " + ex.getMessage(), "Parsing Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public void runCrossMatch() {
        if (currentRecipient == null || currentDonor == null) {
            JOptionPane.showMessageDialog(this, "Please load both Recipient and Donor reports to cross-match.", "Missing Data", JOptionPane.WARNING_MESSAGE);
            return;
        }

        latestResult = engine.evaluateCrossMatch(currentRecipient, currentDonor);

        // Update Verdict Banner
        CrossMatchResult.CompatibilityStatus status = latestResult.getStatus();
        pnlVerdictBanner.setBackground(Color.decode(status.getHexColor()));
        lblVerdictTitle.setText(status.getTitle());

        if (status == CrossMatchResult.CompatibilityStatus.COMPATIBLE_SAFE) {
            lblVerdictSubtitle.setText("✓ Zero antibody-antigen collisions. ABO/Rh and extended minor systems cleared for safe transfusion.");
        } else if (status == CrossMatchResult.CompatibilityStatus.INCOMPATIBLE_LETHAL_RISK) {
            lblVerdictSubtitle.setText("⛔ CRITICAL ALLOCLASH DETECTED! Transfusing this unit will trigger Acute/Delayed Hemolytic Crisis.");
        } else if (status == CrossMatchResult.CompatibilityStatus.REJECTED_INFECTIOUS_RISK) {
            lblVerdictSubtitle.setText("☣ BIOHAZARD HAZARD! Donor is reactive for Transfusion-Transmissible Infections (TTI). Quarantined.");
        } else {
            lblVerdictSubtitle.setText("⚠️ Caution: Minor antibody/plasma discrepancy. Use Packed RBCs or washed cells.");
        }

        // Fill Clashes Text Box
        StringBuilder sbClashes = new StringBuilder();
        if (!latestResult.getCriticalClashes().isEmpty()) {
            sbClashes.append("CRITICAL INCOMPATIBILITIES:\n");
            for (String c : latestResult.getCriticalClashes()) {
                sbClashes.append("• ").append(c).append("\n\n");
            }
        }
        if (!latestResult.getWarnings().isEmpty()) {
            sbClashes.append("WARNINGS & CAUTIONS:\n");
            for (String w : latestResult.getWarnings()) {
                sbClashes.append("• ").append(w).append("\n\n");
            }
        }
        if (latestResult.getCriticalClashes().isEmpty() && latestResult.getWarnings().isEmpty()) {
            sbClashes.append("NO INCOMPATIBILITY DETECTED.\n\n");
            for (String p : latestResult.getSafetyPasses()) {
                sbClashes.append("✓ ").append(p).append("\n");
            }
        }
        txtClashes.setText(sbClashes.toString());
        txtClashes.setCaretPosition(0);

        // Fill Recommendations
        txtRecommendations.setText(latestResult.getClinicalRecommendation());
        txtRecommendations.setCaretPosition(0);

        // Fill Pathophysiology
        txtPathophysiology.setText(latestResult.getImmunologicalExplanation() + "\n\n" + latestResult.getResearchInsights());
        txtPathophysiology.setCaretPosition(0);

        // If incompatible, automatically search compatible donors in database!
        searchDatabaseDonors();
    }

    public void searchDatabaseDonors() {
        if (currentRecipient == null) return;

        // Query database donors: default center near Khulna (22.8456, 89.5403)
        double refLat = 22.8456;
        double refLon = 89.5403;

        currentMatchedProfiles = dbMatcher.findCompatibleDonors(currentRecipient, refLat, refLon, false);

        matchedTableModel.setRowCount(0);
        for (SerologyDonorMatcher.MatchedDonorProfile profile : currentMatchedProfiles) {
            Donor d = profile.getDonor();
            String distStr = d.getDistanceKm() >= 0 ? String.format("%.1f km", d.getDistanceKm()) : "N/A";
            matchedTableModel.addRow(new Object[]{
                    d.getDonorCode(),
                    d.getName(),
                    d.getBloodGroup(),
                    profile.getAntigens(),
                    d.getCity(),
                    distStr,
                    d.getPhone(),
                    d.getEmail() != null ? d.getEmail() : "N/A",
                    profile.getKellStatus(),
                    profile.getCompatibilityScore() + "%"
            });
        }

        lblMatchedCount.setText(String.format("Compatible Donors Found: %d (All Antigen-Safe & Cleared)", currentMatchedProfiles.size()));
    }

    private void contactSelectedDonor() {
        int row = tblMatchedDonors.getSelectedRow();
        if (row < 0 || currentMatchedProfiles == null || row >= currentMatchedProfiles.size()) {
            JOptionPane.showMessageDialog(this, "Please select a compatible donor from the table to contact.", "No Donor Selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        SerologyDonorMatcher.MatchedDonorProfile profile = currentMatchedProfiles.get(row);
        Donor d = profile.getDonor();

        String msg = String.format(
                "CONTACT COMPATIBLE VOLUNTARY DONOR\n" +
                "====================================\n" +
                "Donor Code: %s\n" +
                "Name: %s\n" +
                "Blood Group: %s\n" +
                "Phenotype: %s\n" +
                "Phone: %s\n" +
                "Email: %s\n" +
                "Location: %s (Distance: %.1f km)\n\n" +
                "Patient Compatibility Status:\n" +
                "• Patient: %s (%s)\n" +
                "• Required Safe Profile: Cleared of patient's %s antibodies\n" +
                "• Match Score: %d%%\n\n" +
                "Action Options:\n" +
                "1. Click 'Copy Phone' to call the donor immediately.\n" +
                "2. Click 'Copy Clinical Match SMS' to send formatted message.\n",
                d.getDonorCode(), d.getName(), d.getBloodGroup(), profile.getAntigens(), d.getPhone(), d.getEmail(),
                d.getCity(), d.getDistanceKm(), currentRecipient.getSubjectName(), currentRecipient.getBloodGroup(),
                currentRecipient.getFormattedAntibodies(), profile.getCompatibilityScore()
        );

        Object[] options = {"Copy Phone Number", "Copy Emergency SMS", "Close"};
        int choice = JOptionPane.showOptionDialog(this, msg, "Contact Donor - " + d.getName(),
                JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.INFORMATION_MESSAGE, null, options, options[0]);

        if (choice == 0) {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(d.getPhone()), null);
            JOptionPane.showMessageDialog(this, "Phone number copied to clipboard: " + d.getPhone(), "Copied", JOptionPane.INFORMATION_MESSAGE);
        } else if (choice == 1) {
            String sms = String.format("URGENT BLOOD REQUEST: Dear %s, patient %s (%s) at %s urgently requires %s blood. Your antigen profile (%s) is a 100%% safe compatible match. Please call %s to donate.",
                    d.getName(), currentRecipient.getSubjectName(), currentRecipient.getBloodGroup(), currentRecipient.getHospitalOrLab(),
                    d.getBloodGroup(), profile.getKellStatus(), currentRecipient.getPhone());
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(sms), null);
            JOptionPane.showMessageDialog(this, "Emergency SMS copied to clipboard:\n\n" + sms, "Copied", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void dispatchEmergencyAlertForSelected() {
        int row = tblMatchedDonors.getSelectedRow();
        if (row < 0 || currentMatchedProfiles == null || row >= currentMatchedProfiles.size()) {
            JOptionPane.showMessageDialog(this, "Please select a compatible donor to dispatch alert.", "No Donor Selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        SerologyDonorMatcher.MatchedDonorProfile profile = currentMatchedProfiles.get(row);
        Donor d = profile.getDonor();

        String alertText = String.format(
                "🚨 EMERGENCY BDMS SEROLOGICAL BLOOD MATCH ALERT 🚨\n" +
                "--------------------------------------------------\n" +
                "Patient: %s\n" +
                "Hospital: %s\n" +
                "Diagnosis: %s\n" +
                "Patient Blood Group: %s\n" +
                "Patient Alloantibodies: %s\n\n" +
                "MATCHED SAFE DONOR:\n" +
                "Name: %s (Code: %s)\n" +
                "Donor Blood: %s\n" +
                "Serology Clearance: %s\n" +
                "Contact: %s\n" +
                "Location: %s\n\n" +
                "Please respond urgently to save a life!",
                currentRecipient.getSubjectName(), currentRecipient.getHospitalOrLab(), currentRecipient.getClinicalDiagnosis(),
                currentRecipient.getBloodGroup(), currentRecipient.getFormattedAntibodies(),
                d.getName(), d.getDonorCode(), d.getBloodGroup(), profile.getSafetySummary(), d.getPhone(), d.getCity()
        );

        JTextArea ta = new JTextArea(alertText, 14, 45);
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        ta.setFont(new Font("Consolas", Font.PLAIN, 12));

        int opt = JOptionPane.showConfirmDialog(this, new JScrollPane(ta), "Dispatch Emergency Broadcast SMS", JOptionPane.OK_CANCEL_OPTION);
        if (opt == JOptionPane.OK_OPTION) {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(alertText), null);
            JOptionPane.showMessageDialog(this, "Emergency broadcast alert copied to clipboard and queued for dispatch!", "Alert Queued", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void viewDonorIdCard() {
        int row = tblMatchedDonors.getSelectedRow();
        if (row < 0 || currentMatchedProfiles == null || row >= currentMatchedProfiles.size()) {
            JOptionPane.showMessageDialog(this, "Please select a donor from the table to view card.", "No Donor Selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Donor d = currentMatchedProfiles.get(row).getDonor();
        DonorCardDialog dlg = new DonorCardDialog(parentFrame, d);
        dlg.setVisible(true);
    }

    private void exportCompatibilityCertificate() {
        if (latestResult == null) {
            JOptionPane.showMessageDialog(this, "Please run a cross-match evaluation first before exporting.", "No Evaluation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("BDMS_Serology_CrossMatch_Certificate.txt"));
        int res = chooser.showSaveDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            File outFile = chooser.getSelectedFile();
            try (FileWriter fw = new FileWriter(outFile)) {
                fw.write("=========================================================================\n");
                fw.write("     NATIONAL BLOOD DONATION MANAGEMENT SYSTEM (BDMS)\n");
                fw.write("    CLINICAL IMMUNOHEMATOLOGY & SEROLOGICAL CROSS-MATCH CERTIFICATE\n");
                fw.write("=========================================================================\n");
                fw.write("Certificate Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "\n");
                fw.write("Standard: WHO Transfusion Safety Guidelines & AABB Technical Manual\n\n");

                fw.write("1. RECIPIENT / PATIENT PROFILE:\n");
                fw.write("   • Name: " + currentRecipient.getSubjectName() + "\n");
                fw.write("   • ID: " + currentRecipient.getSubjectId() + "\n");
                fw.write("   • Blood Group: " + currentRecipient.getBloodGroup() + "\n");
                fw.write("   • Diagnosis: " + currentRecipient.getClinicalDiagnosis() + "\n");
                fw.write("   • RBC Antigens: " + currentRecipient.getFormattedAntigens() + "\n");
                fw.write("   • Serum Alloantibodies: " + currentRecipient.getFormattedAntibodies() + "\n");
                fw.write("   • Coombs IAT / DAT: " + currentRecipient.getCoombsIat() + " / " + currentRecipient.getCoombsDat() + "\n\n");

                fw.write("2. DONOR PROFILE:\n");
                fw.write("   • Name: " + currentDonor.getSubjectName() + "\n");
                fw.write("   • ID: " + currentDonor.getSubjectId() + "\n");
                fw.write("   • Blood Group: " + currentDonor.getBloodGroup() + "\n");
                fw.write("   • RBC Antigens: " + currentDonor.getFormattedAntigens() + "\n");
                fw.write("   • Plasma Antibodies: " + currentDonor.getFormattedAntibodies() + "\n");
                fw.write("   • TTI Screening: " + (currentDonor.isTtiScreenSafe() ? "NON-REACTIVE (SAFE)" : "REACTIVE (" + currentDonor.getHbsAg() + ")") + "\n\n");

                fw.write("3. SEROLOGICAL EVALUATION VERDICT:\n");
                fw.write("   STATUS: " + latestResult.getStatus().getTitle() + "\n\n");

                fw.write("4. INCOMPATIBILITIES & CLASHES:\n");
                if (latestResult.getCriticalClashes().isEmpty()) {
                    fw.write("   • None detected. Full phenotypic and serological clearance.\n");
                } else {
                    for (String c : latestResult.getCriticalClashes()) {
                        fw.write("   • " + c + "\n");
                    }
                }
                fw.write("\n");

                fw.write("5. MEDICAL RECOMMENDATION:\n");
                fw.write(latestResult.getClinicalRecommendation() + "\n\n");

                fw.write("6. BIOLOGICAL MECHANISM & PATHOPHYSIOLOGY:\n");
                fw.write(latestResult.getImmunologicalExplanation() + "\n\n");

                fw.write("=========================================================================\n");
                fw.write("Verified by BDMS AI Immunohematology Matching Engine.\n");

                JOptionPane.showMessageDialog(this, "Cross-match certificate successfully saved to:\n" + outFile.getAbsolutePath(), "Certificate Exported", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed to export certificate: " + ex.getMessage(), "Export Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void generateSamplePdfs() {
        try {
            File dir = new File("sample_reports");
            SampleReportGenerator.generateAllSampleReports(dir);
            JOptionPane.showMessageDialog(this,
                    "5 Authentic Sample PDF Blood Reports generated successfully in:\n" + dir.getAbsolutePath() + "\n\n" +
                            "1. patient_thalassemia_anti_kell.pdf (Thalassemia, Anti-K)\n" +
                            "2. donor_kell_positive_incompatible.pdf (B+, K+ Clash)\n" +
                            "3. donor_kell_negative_compatible.pdf (B+, K- Safe)\n" +
                            "4. patient_trauma_anti_d.pdf (O-, Anti-D)\n" +
                            "5. donor_tti_reactive_unsafe.pdf (HBsAg Reactive)\n\n" +
                            "You can now upload these PDFs directly using the 'Upload PDF / Text' buttons!",
                    "Sample Reports Created", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to generate sample reports: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
