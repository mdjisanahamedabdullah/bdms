package com.bdms;

import com.bdms.service.FileImportService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.File;
import java.io.FileWriter;

/**
 * Pre-generates ready-to-use sample files for immediate testing in BDMS.
 */
public class SampleFilesGenerator {

    public static void main(String[] args) {
        try {
            // 1. Excel Template
            File excel = new File("sample_donor_template.xlsx");
            FileImportService.generateSampleExcelTemplate(excel);
            System.out.println("Generated: " + excel.getName() + " (" + excel.length() + " bytes)");

            // 2. CSV Sample
            File csv = new File("sample_camp_donors.csv");
            try (FileWriter fw = new FileWriter(csv)) {
                fw.write("Full Name,Blood Group,Contact Phone,City,Age,Gender,Email,Last Donation Date,Notes\n");
                fw.write("Habibur Rahman,O+,01715998877,Khulna,25,Male,habib@gmail.com,2026-05-15,Community Blood Drive\n");
                fw.write("Rina Begum,A-,01814887766,Khulna,23,Female,rina@yahoo.com,,First time voluntary donor\n");
                fw.write("Sabbir Hossain,B+,01913776655,Jessore,27,Male,sabbir@gmail.com,2026-07-01,Regular donor\n");
                fw.write("Mehnaz Haque,AB+,01612665544,Dhaka,22,Female,mehnaz@bdms.org,2026-06-25,Voluntary Donor\n");
            }
            System.out.println("Generated: " + csv.getName() + " (" + csv.length() + " bytes)");

            // 3. PDF Sample
            File pdf = new File("sample_donor_sheet.pdf");
            try (PDDocument doc = new PDDocument()) {
                PDPage page = new PDPage();
                doc.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.beginText();
                    cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 14);
                    cs.setLeading(18f);
                    cs.newLineAtOffset(50, 720);
                    cs.showText("National Blood Donation Network - Registry Drive");
                    cs.newLine();
                    cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 10);
                    cs.showText("Official Registered Donor List (Khulna Division)");
                    cs.newLine();
                    cs.newLine();

                    cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10);
                    cs.showText("Name: Tanvir Chowdhury | Blood: O+ | Phone: 01733445566 | City: Khulna | Age: 23 | Male");
                    cs.newLine();
                    cs.showText("Name: Mahira Noor | Blood: A+ | Phone: 01844556677 | City: Khulna | Age: 22 | Female");
                    cs.newLine();
                    cs.showText("Name: Sifat Ullah | Blood: B- | Phone: 01955667788 | City: Jessore | Age: 28 | Male");
                    cs.newLine();
                    cs.showText("Name: Tasneem Fatima | Blood: O- | Phone: 01566778899 | City: Khulna | Age: 24 | Female");
                    cs.newLine();
                    cs.endText();
                }
                doc.save(pdf);
            }
            System.out.println("Generated: " + pdf.getName() + " (" + pdf.length() + " bytes)");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
