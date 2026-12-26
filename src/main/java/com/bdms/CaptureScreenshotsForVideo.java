package com.bdms;

import com.bdms.dao.DBConnection;
import com.bdms.dao.DonorDAO;
import com.bdms.model.Donor;
import com.bdms.model.User;
import com.bdms.ui.DonorCardDialog;
import com.bdms.ui.ImportDataDialog;
import com.bdms.ui.LoginFrame;
import com.bdms.ui.MainFrame;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

/**
 * Utility to render pixel-perfect, high-resolution PNG screenshots
 * of the BDMS application for promotional video production.
 */
public class CaptureScreenshotsForVideo {

    public static void main(String[] args) {
        System.out.println("[Video Capture] Initializing FlatLaf Light Theme...");
        FlatLightLaf.setup();

        File outDir = new File("H:/BloodDonationManagementSystem/assets/screenshots");
        if (!outDir.exists()) outDir.mkdirs();

        User adminUser = new User(1, "admin", "admin123", "System Administrator", "Admin", "admin@bdms.org", java.time.LocalDateTime.now());

        try {
            // 1. Capture LoginFrame
            System.out.println("[Video Capture] Capturing 01_login_frame.png...");
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.addNotify();
            loginFrame.setSize(520, 660);
            loginFrame.doLayout();
            saveComponentImage(loginFrame.getContentPane(), 520, 660, new File(outDir, "01_login_frame.png"));
            loginFrame.dispose();

            // 2. Initialize MainFrame with realistic data
            System.out.println("[Video Capture] Initializing MainFrame...");
            MainFrame mainFrame = new MainFrame(adminUser);
            mainFrame.addNotify();
            mainFrame.setSize(1280, 820);
            mainFrame.doLayout();
            mainFrame.refreshAllData();
            Thread.sleep(1200); // allow tables and weather to populate

            // 3. Capture Dashboard
            System.out.println("[Video Capture] Capturing 02_dashboard.png...");
            mainFrame.showCard("DASHBOARD");
            Thread.sleep(500);
            saveComponentImage(mainFrame.getContentPane(), 1280, 820, new File(outDir, "02_dashboard.png"));

            // 4. Capture Nearby Radar (10 km)
            System.out.println("[Video Capture] Capturing 03_nearby_radar.png...");
            mainFrame.showCard("NEARBY");
            Thread.sleep(800);
            saveComponentImage(mainFrame.getContentPane(), 1280, 820, new File(outDir, "03_nearby_radar.png"));

            // 5. Capture Regional Live API & Needed Hospital Directory
            System.out.println("[Video Capture] Capturing 04_regional_api.png...");
            mainFrame.showCard("KHULNA_API");
            Thread.sleep(800);
            saveComponentImage(mainFrame.getContentPane(), 1280, 820, new File(outDir, "04_regional_api.png"));

            // 6. Capture Donor Directory
            System.out.println("[Video Capture] Capturing 05_donor_directory.png...");
            mainFrame.showCard("DIRECTORY");
            Thread.sleep(800);
            saveComponentImage(mainFrame.getContentPane(), 1280, 820, new File(outDir, "05_donor_directory.png"));

            // 7. Capture Emergency Matcher
            System.out.println("[Video Capture] Capturing 06_emergency_matcher.png...");
            mainFrame.showCard("EMERGENCY");
            Thread.sleep(800);
            saveComponentImage(mainFrame.getContentPane(), 1280, 820, new File(outDir, "06_emergency_matcher.png"));

            // 7b. Capture Serology Cross-Matcher
            System.out.println("[Video Capture] Capturing 09_serology_matching.png...");
            mainFrame.showCard("SEROLOGY");
            Thread.sleep(900);
            saveComponentImage(mainFrame.getContentPane(), 1280, 820, new File(outDir, "09_serology_matching.png"));

            // 8. Capture Donor Pass Dialog
            System.out.println("[Video Capture] Capturing 07_donor_card_dialog.png...");
            Donor sampleDonor = new Donor(1, "BDMS-D-1001", "Tanvir Hasan", "O+", "Male",
                    27, "01712-345678", "tanvir.hasan@gmail.com", "Dhaka", "Dhanmondi 32, Dhaka",
                    java.time.LocalDate.now().minusDays(110), true, "Regular Voluntary Blood Donor",
                    23.7500, 90.3800);
            try {
                DonorDAO dao = new DonorDAO();
                List<Donor> donors = dao.getAllDonors();
                if (donors != null && !donors.isEmpty()) {
                    sampleDonor = donors.get(0);
                }
            } catch (Exception e) {
                System.out.println("  Using default sample donor: " + e.getMessage());
            }

            DonorCardDialog cardDialog = new DonorCardDialog(mainFrame, sampleDonor);
            cardDialog.addNotify();
            cardDialog.setSize(600, 460);
            cardDialog.doLayout();
            saveComponentImage(cardDialog.getContentPane(), 600, 460, new File(outDir, "07_donor_card_dialog.png"));
            cardDialog.dispose();

            // 9. Capture Import Data Dialog
            System.out.println("[Video Capture] Capturing 08_import_dialog.png...");
            ImportDataDialog importDialog = new ImportDataDialog(mainFrame, () -> {});
            importDialog.addNotify();
            importDialog.setSize(760, 530);
            importDialog.doLayout();
            saveComponentImage(importDialog.getContentPane(), 760, 530, new File(outDir, "08_import_dialog.png"));
            importDialog.dispose();

            mainFrame.dispose();
            System.out.println("[Video Capture] ALL SCREENSHOTS CAPTURED SUCCESSFULLY!");
            System.exit(0);

        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void saveComponentImage(Component comp, int width, int height, File file) throws Exception {
        comp.setSize(width, height);
        if (comp instanceof Window) {
            ((Window) comp).addNotify();
            ((Window) comp).validate();
        } else if (comp instanceof Container) {
            ((Container) comp).validate();
        }
        comp.doLayout();

        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        
        comp.printAll(g2);
        g2.dispose();
        ImageIO.write(img, "png", file);
        System.out.println("  -> Saved: " + file.getAbsolutePath() + " (" + file.length() + " bytes)");
    }
}
