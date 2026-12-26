package com.bdms.ui;

import com.bdms.model.Donor;
import com.bdms.service.FileImportService;
import com.bdms.ui.components.CardPanel;
import com.bdms.ui.components.ModernButton;
import com.bdms.ui.components.StatusBadge;
import com.bdms.util.DateUtils;
import com.bdms.util.IconUtils;
import com.bdms.util.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.*;
import java.io.File;
import java.util.List;

/**
 * Modern File Upload & Direct Database Import Dialog.
 * Allows university administrators, clubs, and blood banks to upload Excel (.xlsx, .xls),
 * CSV, and PDF documents and commit the data directly to MySQL without manual typing.
 */
public class ImportDataDialog extends JDialog {

    private final FileImportService importService = new FileImportService();
    private final Runnable onImportSuccessCallback;

    private JLabel lblSelectedFile;
    private JLabel lblFileStats;
    private JCheckBox chkUpdateDuplicates;
    private JTable tblPreview;
    private DefaultTableModel previewModel;
    private ModernButton btnImportToDb;
    private ModernButton btnDownloadTemplate;
    private JProgressBar progressBar;
    private JLabel lblProgressStatus;

    private File currentSelectedFile = null;
    private FileImportService.ParseResult currentParseResult = null;

    public ImportDataDialog(JFrame parent, Runnable onImportSuccessCallback) {
        super(parent, "Bulk Donor Upload & Direct Database Import (Excel / CSV / PDF)", true);
        this.onImportSuccessCallback = onImportSuccessCallback;

        initUI();
    }

    private void initUI() {
        setSize(1020, 680);
        setMinimumSize(new Dimension(850, 580));
        setLocationRelativeTo(getParent());

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(ThemeManager.isDarkMode() ? new Color(32, 33, 36) : new Color(248, 249, 250));
        root.setBorder(new EmptyBorder(16, 20, 16, 20));

        // 1. Top Banner
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);

        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 4));
        titleBlock.setOpaque(false);
        JLabel lblTitle = new JLabel("Direct File Upload to MySQL Database");
        lblTitle.setFont(ThemeManager.FONT_HEADER);
        lblTitle.setForeground(ThemeManager.RED_PRIMARY);

        JLabel lblSub = new JLabel("Upload Excel (.xlsx, .xls), CSV, or PDF donor lists from campus drives or hospitals to batch-register donors instantly.");
        lblSub.setFont(ThemeManager.FONT_SMALL);
        lblSub.setForeground(ThemeManager.GRAY_MUTED);

        titleBlock.add(lblTitle);
        titleBlock.add(lblSub);

        btnDownloadTemplate = new ModernButton("Download Excel Template", ModernButton.Style.OUTLINE, IconUtils.getDownloadIcon(14, ThemeManager.RED_PRIMARY));
        btnDownloadTemplate.setPreferredSize(new Dimension(210, 36));
        btnDownloadTemplate.setToolTipText("Download clean Excel spreadsheet template formatted for donor imports");
        btnDownloadTemplate.addActionListener(e -> downloadSampleTemplate());

        headerPanel.add(titleBlock, BorderLayout.WEST);
        headerPanel.add(btnDownloadTemplate, BorderLayout.EAST);
        root.add(headerPanel, BorderLayout.NORTH);

        // 2. Center: Dropzone Card + Table Preview Card
        JPanel centerPanel = new JPanel(new BorderLayout(0, 12));
        centerPanel.setOpaque(false);

        // Dropzone & File Selector
        CardPanel dropzone = new CardPanel(14);
        dropzone.setLayout(new BorderLayout(15, 0));
        dropzone.setCustomBackground(ThemeManager.isDarkMode() ? new Color(42, 44, 48) : Color.WHITE);

        JPanel fileInfo = new JPanel(new GridLayout(2, 1, 0, 4));
        fileInfo.setOpaque(false);
        lblSelectedFile = new JLabel("No file selected. Click 'Browse File' or drag and drop an Excel (.xlsx/.xls), CSV, or PDF file here.");
        lblSelectedFile.setFont(ThemeManager.FONT_BODY_BOLD);

        lblFileStats = new JLabel("Supported: Microsoft Excel (.xlsx, .xls), Delimited CSV (.csv), Document (.pdf)");
        lblFileStats.setFont(ThemeManager.FONT_SMALL);
        lblFileStats.setForeground(ThemeManager.GRAY_MUTED);

        fileInfo.add(lblSelectedFile);
        fileInfo.add(lblFileStats);

        JPanel dropActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        dropActions.setOpaque(false);

        ModernButton btnBrowse = new ModernButton("Browse File...", ModernButton.Style.PRIMARY, IconUtils.getAddIcon(16, Color.WHITE));
        btnBrowse.addActionListener(e -> chooseFile());

        dropActions.add(btnBrowse);
        dropzone.add(new JLabel(IconUtils.getBloodDropIcon(36, ThemeManager.RED_PRIMARY)), BorderLayout.WEST);
        dropzone.add(fileInfo, BorderLayout.CENTER);
        dropzone.add(dropActions, BorderLayout.EAST);

        // Setup Drag & Drop support
        setupDragAndDrop(dropzone);

        centerPanel.add(dropzone, BorderLayout.NORTH);

        // Preview Table Card
        CardPanel previewCard = new CardPanel(14);
        previewCard.setLayout(new BorderLayout(0, 8));

        JLabel lblPreviewTitle = new JLabel("Data Preview & Validation Check (Ready to commit to MySQL)");
        lblPreviewTitle.setFont(ThemeManager.FONT_BODY_BOLD);
        previewCard.add(lblPreviewTitle, BorderLayout.NORTH);

        String[] cols = {"Status", "Name", "Blood", "Phone", "City", "Age", "Gender", "Last Donation", "Notes / Error"};
        previewModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        tblPreview = new JTable(previewModel);
        tblPreview.setFillsViewportHeight(true);
        tblPreview.getColumnModel().getColumn(0).setCellRenderer(new ImportStatusRenderer());
        tblPreview.getColumnModel().getColumn(2).setCellRenderer(new ImportBloodRenderer());

        previewCard.add(new JScrollPane(tblPreview), BorderLayout.CENTER);
        centerPanel.add(previewCard, BorderLayout.CENTER);

        root.add(centerPanel, BorderLayout.CENTER);

        // 3. Bottom Controls & Progress
        JPanel bottomBar = new JPanel(new BorderLayout(0, 8));
        bottomBar.setOpaque(false);

        JPanel optionsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        optionsPanel.setOpaque(false);
        chkUpdateDuplicates = new JCheckBox("Update existing donor if phone number already exists in MySQL", true);
        chkUpdateDuplicates.setFont(ThemeManager.FONT_BODY_BOLD);
        chkUpdateDuplicates.setOpaque(false);
        optionsPanel.add(chkUpdateDuplicates);

        JPanel progressPanel = new JPanel(new BorderLayout(8, 2));
        progressPanel.setOpaque(false);
        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setVisible(false);
        lblProgressStatus = new JLabel(" ");
        lblProgressStatus.setFont(ThemeManager.FONT_SMALL);
        progressPanel.add(progressBar, BorderLayout.NORTH);
        progressPanel.add(lblProgressStatus, BorderLayout.SOUTH);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonPanel.setOpaque(false);

        ModernButton btnCancel = new ModernButton("Close", ModernButton.Style.SECONDARY);
        btnCancel.setPreferredSize(new Dimension(90, 40));
        btnCancel.addActionListener(e -> dispose());

        btnImportToDb = new ModernButton("Commit to MySQL Database", ModernButton.Style.SUCCESS, IconUtils.getCheckIcon(16, Color.WHITE));
        btnImportToDb.setFont(ThemeManager.FONT_BODY_BOLD);
        btnImportToDb.setPreferredSize(new Dimension(250, 40));
        btnImportToDb.setEnabled(false);
        btnImportToDb.setToolTipText("Save and update all valid previewed donors directly in MySQL database");
        btnImportToDb.addActionListener(e -> commitImportToDatabase());

        buttonPanel.add(btnCancel);
        buttonPanel.add(btnImportToDb);

        bottomBar.add(optionsPanel, BorderLayout.NORTH);
        bottomBar.add(progressPanel, BorderLayout.CENTER);
        bottomBar.add(buttonPanel, BorderLayout.SOUTH);

        root.add(bottomBar, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void chooseFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Excel (.xlsx, .xls), CSV, or PDF Donor File");
        chooser.setFileFilter(new FileNameExtensionFilter("Excel, CSV, and PDF Files (*.xlsx, *.xls, *.csv, *.pdf)", "xlsx", "xls", "csv", "pdf", "txt"));

        int res = chooser.showOpenDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            loadFile(chooser.getSelectedFile());
        }
    }

    private void setupDragAndDrop(JPanel panel) {
        new DropTarget(panel, new DropTargetListener() {
            @Override public void dragEnter(DropTargetDragEvent dtde) { dtde.acceptDrag(DnDConstants.ACTION_COPY); }
            @Override public void dragOver(DropTargetDragEvent dtde) {}
            @Override public void dropActionChanged(DropTargetDragEvent dtde) {}
            @Override public void dragExit(DropTargetEvent dte) {}
            @Override
            public void drop(DropTargetDropEvent dtde) {
                try {
                    dtde.acceptDrop(DnDConstants.ACTION_COPY);
                    Object data = dtde.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
                    if (data instanceof List) {
                        List<?> files = (List<?>) data;
                        if (!files.isEmpty() && files.get(0) instanceof File) {
                            loadFile((File) files.get(0));
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    private void loadFile(File file) {
        this.currentSelectedFile = file;
        lblSelectedFile.setText("Selected: " + file.getName() + " (" + (file.length() / 1024) + " KB)");
        lblFileStats.setText("Parsing file and verifying records against MySQL...");
        btnImportToDb.setEnabled(false);

        new Thread(() -> {
            FileImportService.ParseResult result = importService.parseFile(file);
            this.currentParseResult = result;

            SwingUtilities.invokeLater(() -> {
                if (result.generalError != null) {
                    JOptionPane.showMessageDialog(this, result.generalError, "Parsing Error", JOptionPane.ERROR_MESSAGE);
                    lblFileStats.setText("Error: " + result.generalError);
                    return;
                }

                previewModel.setRowCount(0);
                for (FileImportService.ImportItem item : result.items) {
                    Donor d = item.donor;
                    previewModel.addRow(new Object[]{
                            item.valid ? (item.isDuplicate ? "Duplicate" : "Valid") : "Invalid",
                            d.getName(),
                            d.getBloodGroup(),
                            d.getPhone(),
                            d.getCity(),
                            d.getAge(),
                            d.getGender(),
                            DateUtils.formatDisplay(d.getLastDonationDate()),
                            item.statusMessage
                    });
                }

                lblFileStats.setText(result.fileType + " • Total Detected: " + result.items.size() +
                        " | Valid: " + result.validCount +
                        " | Duplicates: " + result.duplicateCount +
                        " | Issues: " + result.errorCount);

                btnImportToDb.setEnabled(result.validCount > 0);
            });
        }).start();
    }

    private void commitImportToDatabase() {
        if (currentParseResult == null || currentParseResult.items.isEmpty()) return;

        boolean updateDupes = chkUpdateDuplicates.isSelected();
        int validTotal = currentParseResult.validCount;

        int confirm = JOptionPane.showConfirmDialog(this,
                "Ready to commit " + validTotal + " donors directly into the MySQL database.\n" +
                (updateDupes ? "Existing records with matching phone numbers will be updated.\n" : "") +
                "Proceed with database import?",
                "Confirm MySQL Import", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

        if (confirm != JOptionPane.YES_OPTION) return;

        btnImportToDb.setEnabled(false);
        progressBar.setVisible(true);
        progressBar.setValue(0);
        lblProgressStatus.setText("Importing donors to MySQL...");

        new Thread(() -> {
            FileImportService.BatchImportResult bRes = importService.commitToDatabase(
                    currentParseResult.items,
                    updateDupes,
                    (current, total, name) -> SwingUtilities.invokeLater(() -> {
                        int pct = (int) ((current / (double) total) * 100);
                        progressBar.setValue(pct);
                        lblProgressStatus.setText("Processing (" + current + "/" + total + "): " + name);
                    })
            );

            SwingUtilities.invokeLater(() -> {
                progressBar.setValue(100);
                lblProgressStatus.setText("Import complete!");

                String msg = "Successfully imported data into MySQL!\n\n" +
                             "✔ New Donors Inserted: " + bRes.insertedCount + "\n" +
                             "✔ Existing Donors Updated: " + bRes.updatedCount + "\n" +
                             "✖ Skipped / Failed: " + bRes.failedCount;

                JOptionPane.showMessageDialog(this, msg, "MySQL Database Updated", JOptionPane.INFORMATION_MESSAGE);

                if (onImportSuccessCallback != null) {
                    onImportSuccessCallback.run();
                }

                dispose();
            });
        }).start();
    }

    private void downloadSampleTemplate() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("BDMS_Donor_Import_Template.xlsx"));
        chooser.setDialogTitle("Save Sample Donor Import Template");

        int res = chooser.showSaveDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try {
                FileImportService.generateSampleExcelTemplate(file);
                JOptionPane.showMessageDialog(this,
                        "Sample Excel Template generated successfully at:\n" + file.getAbsolutePath() +
                        "\n\nYou can fill this template and upload it directly into the system!",
                        "Template Ready", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Failed to create template: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // --------------------------------------------------------------------
    // TABLE CELL RENDERERS
    // --------------------------------------------------------------------
    private static class ImportStatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            String text = (value != null) ? value.toString() : "";
            if (isSelected) {
                return super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
            }
            if ("Valid".equalsIgnoreCase(text)) {
                return StatusBadge.eligible("VALID");
            } else if ("Duplicate".equalsIgnoreCase(text)) {
                return StatusBadge.waiting("UPDATE");
            } else {
                return StatusBadge.unavailable("INVALID");
            }
        }
    }

    private static class ImportBloodRenderer extends DefaultTableCellRenderer {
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
}
