package com.bdms.service;

import com.bdms.dao.DBConnection;
import com.bdms.dao.DonorDAO;
import com.bdms.model.Donor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Advanced file import service supporting Excel (.xlsx, .xls), CSV, and PDF documents.
 * Automatically parses records, validates data, and imports directly into MySQL.
 */
public class FileImportService {

    private final DonorDAO donorDAO;
    private final DonorService donorService;

    // Regex patterns for smart extraction
    private static final Pattern BLOOD_PATTERN = Pattern.compile("(?i)\\b(A|B|AB|O)\\s*(\\+|\\-|POS|NEG|POSITIVE|NEGATIVE)(?![a-zA-Z0-9])");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(\\+?880|0)?1[3-9]\\d{8}");
    private static final Pattern AGE_PATTERN = Pattern.compile("\\b(1[89]|[2-5][0-9]|6[0-5])\\b");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern DATE_PATTERN = Pattern.compile("\\b(\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}|\\d{1,2}[-/]\\d{1,2}[-/]\\d{4})\\b");

    public FileImportService() {
        this.donorDAO = new DonorDAO();
        this.donorService = new DonorService(this.donorDAO);
    }

    public static class ImportItem {
        public Donor donor;
        public boolean valid;
        public boolean isDuplicate;
        public String statusMessage;

        public ImportItem(Donor donor, boolean valid, boolean isDuplicate, String statusMessage) {
            this.donor = donor;
            this.valid = valid;
            this.isDuplicate = isDuplicate;
            this.statusMessage = statusMessage;
        }
    }

    public static class ParseResult {
        public String fileName;
        public String fileType;
        public List<ImportItem> items = new ArrayList<>();
        public int validCount = 0;
        public int errorCount = 0;
        public int duplicateCount = 0;
        public String generalError = null;
    }

    /**
     * Parses an uploaded file based on its extension (.xlsx, .xls, .csv, .pdf).
     */
    public ParseResult parseFile(File file) {
        ParseResult result = new ParseResult();
        result.fileName = file.getName();
        String nameLower = file.getName().toLowerCase();

        try {
            if (nameLower.endsWith(".xlsx") || nameLower.endsWith(".xls")) {
                result.fileType = "Excel Spreadsheet (" + (nameLower.endsWith(".xlsx") ? "XLSX" : "XLS") + ")";
                parseExcel(file, result);
            } else if (nameLower.endsWith(".csv") || nameLower.endsWith(".txt")) {
                result.fileType = "CSV / Delimited Text";
                parseCSV(file, result);
            } else if (nameLower.endsWith(".pdf")) {
                result.fileType = "PDF Document";
                parsePDF(file, result);
            } else {
                result.generalError = "Unsupported file format. Please upload an Excel (.xlsx/.xls), CSV (.csv), or PDF (.pdf) file.";
                return result;
            }

            // Cross-check duplicates against existing MySQL database
            checkExistingDuplicates(result);

            // Compute summary counts
            for (ImportItem item : result.items) {
                if (item.valid) {
                    result.validCount++;
                    if (item.isDuplicate) result.duplicateCount++;
                } else {
                    result.errorCount++;
                }
            }

        } catch (Exception e) {
            result.generalError = "Failed to parse file: " + e.getMessage();
            e.printStackTrace();
        }

        return result;
    }

    // --------------------------------------------------------------------
    // EXCEL PARSER (.xlsx and .xls)
    // --------------------------------------------------------------------
    private void parseExcel(File file, ParseResult result) throws Exception {
        Workbook workbook;
        if (file.getName().toLowerCase().endsWith(".xlsx")) {
            workbook = new XSSFWorkbook(new FileInputStream(file));
        } else {
            workbook = new org.apache.poi.hssf.usermodel.HSSFWorkbook(new FileInputStream(file));
        }

        try (workbook) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) {
                result.generalError = "The Excel file has no readable sheets.";
                return;
            }

            // Find header row
            int headerRowNum = -1;
            Map<String, Integer> colMap = new HashMap<>();

            for (int r = sheet.getFirstRowNum(); r <= Math.min(sheet.getLastRowNum(), 10); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                Map<String, Integer> tempMap = mapHeaderRow(row);
                if (tempMap.containsKey("name") || tempMap.containsKey("blood") || tempMap.containsKey("phone")) {
                    headerRowNum = r;
                    colMap = tempMap;
                    break;
                }
            }

            int startRow = (headerRowNum >= 0) ? headerRowNum + 1 : sheet.getFirstRowNum();

            for (int r = startRow; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                Donor donor = new Donor();
                donor.setAvailable(true);

                if (!colMap.isEmpty()) {
                    donor.setName(getStringCellValue(row.getCell(colMap.getOrDefault("name", -1))));
                    donor.setBloodGroup(normalizeBloodGroup(getStringCellValue(row.getCell(colMap.getOrDefault("blood", -1)))));
                    donor.setPhone(normalizePhone(getStringCellValue(row.getCell(colMap.getOrDefault("phone", -1)))));
                    donor.setCity(getStringCellValue(row.getCell(colMap.getOrDefault("city", -1))));
                    donor.setGender(normalizeGender(getStringCellValue(row.getCell(colMap.getOrDefault("gender", -1)))));
                    donor.setAge(getIntCellValue(row.getCell(colMap.getOrDefault("age", -1)), 25));
                    donor.setEmail(getStringCellValue(row.getCell(colMap.getOrDefault("email", -1))));
                    donor.setAddress(getStringCellValue(row.getCell(colMap.getOrDefault("address", -1))));
                    donor.setLastDonationDate(getDateCellValue(row.getCell(colMap.getOrDefault("date", -1))));
                    donor.setMedicalNotes(getStringCellValue(row.getCell(colMap.getOrDefault("notes", -1))));
                } else {
                    // Positional fallback
                    donor.setName(getStringCellValue(row.getCell(0)));
                    donor.setBloodGroup(normalizeBloodGroup(getStringCellValue(row.getCell(1))));
                    donor.setPhone(normalizePhone(getStringCellValue(row.getCell(2))));
                    donor.setCity(getStringCellValue(row.getCell(3)));
                    donor.setAge(getIntCellValue(row.getCell(4), 25));
                }

                // If empty row, skip
                if ((donor.getName() == null || donor.getName().trim().isEmpty()) &&
                    (donor.getPhone() == null || donor.getPhone().trim().isEmpty())) {
                    continue;
                }

                validateAndAddItem(donor, result);
            }
        }
    }

    private Map<String, Integer> mapHeaderRow(Row row) {
        Map<String, Integer> map = new HashMap<>();
        for (int c = row.getFirstCellNum(); c < row.getLastCellNum(); c++) {
            Cell cell = row.getCell(c);
            if (cell == null) continue;
            String text = cell.toString().trim().toLowerCase();

            if (text.contains("name") || text.contains("donor")) map.put("name", c);
            else if (text.contains("blood") || text.contains("group") || text.contains("rh")) map.put("blood", c);
            else if (text.contains("phone") || text.contains("contact") || text.contains("mobile") || text.contains("cell")) map.put("phone", c);
            else if (text.contains("city") || text.contains("district") || text.contains("location")) map.put("city", c);
            else if (text.contains("gender") || text.contains("sex")) map.put("gender", c);
            else if (text.contains("age") || text.contains("years")) map.put("age", c);
            else if (text.contains("email") || text.contains("mail")) map.put("email", c);
            else if (text.contains("address") || text.contains("area") || text.contains("street")) map.put("address", c);
            else if (text.contains("last") || text.contains("date") || text.contains("donation")) map.put("date", c);
            else if (text.contains("note") || text.contains("remark") || text.contains("health")) map.put("notes", c);
        }
        return map;
    }

    private String getStringCellValue(Cell cell) {
        if (cell == null) return "";
        CellType type = cell.getCellType();
        if (type == CellType.STRING) return cell.getStringCellValue().trim();
        if (type == CellType.NUMERIC) {
            if (DateUtil.isCellDateFormatted(cell)) {
                return cell.getLocalDateTimeCellValue().toLocalDate().toString();
            }
            double val = cell.getNumericCellValue();
            if (val == (long) val) return String.valueOf((long) val);
            return String.valueOf(val);
        }
        if (type == CellType.BOOLEAN) return String.valueOf(cell.getBooleanCellValue());
        return cell.toString().trim();
    }

    private int getIntCellValue(Cell cell, int defaultVal) {
        if (cell == null) return defaultVal;
        try {
            if (cell.getCellType() == CellType.NUMERIC) return (int) cell.getNumericCellValue();
            String s = cell.getStringCellValue().replaceAll("[^0-9]", "");
            return !s.isEmpty() ? Integer.parseInt(s) : defaultVal;
        } catch (Exception ignored) {
            return defaultVal;
        }
    }

    private LocalDate getDateCellValue(Cell cell) {
        if (cell == null) return null;
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            Date d = cell.getDateCellValue();
            if (d != null) {
                return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            }
        }
        return parseFlexibleDate(getStringCellValue(cell));
    }

    // --------------------------------------------------------------------
    // CSV PARSER (.csv and .txt)
    // --------------------------------------------------------------------
    private void parseCSV(File file, ParseResult result) throws Exception {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            int lineNum = 0;
            Map<String, Integer> colMap = new HashMap<>();

            while ((line = reader.readLine()) != null) {
                lineNum++;
                line = line.trim();
                if (line.isEmpty()) continue;

                // Strip UTF-8 BOM if present
                if (lineNum == 1 && line.startsWith("\uFEFF")) {
                    line = line.substring(1);
                }

                String delimiter = line.contains("\t") ? "\t" : (line.contains(";") ? ";" : ",");
                String[] tokens = parseCsvLine(line, delimiter);

                if (lineNum == 1) {
                    for (int i = 0; i < tokens.length; i++) {
                        String h = tokens[i].trim().toLowerCase();
                        if (h.contains("name") || h.contains("donor")) colMap.put("name", i);
                        else if (h.contains("blood") || h.contains("group")) colMap.put("blood", i);
                        else if (h.contains("phone") || h.contains("contact") || h.contains("mobile")) colMap.put("phone", i);
                        else if (h.contains("city") || h.contains("district") || h.contains("location")) colMap.put("city", i);
                        else if (h.contains("gender") || h.contains("sex")) colMap.put("gender", i);
                        else if (h.contains("age")) colMap.put("age", i);
                        else if (h.contains("email")) colMap.put("email", i);
                        else if (h.contains("address")) colMap.put("address", i);
                        else if (h.contains("last") || h.contains("date")) colMap.put("date", i);
                        else if (h.contains("note") || h.contains("remark")) colMap.put("notes", i);
                    }
                    if (colMap.containsKey("name") || colMap.containsKey("blood") || colMap.containsKey("phone")) {
                        continue; // Skip header row
                    }
                }

                Donor donor = new Donor();
                donor.setAvailable(true);

                if (!colMap.isEmpty()) {
                    donor.setName(getToken(tokens, colMap.getOrDefault("name", -1)));
                    donor.setBloodGroup(normalizeBloodGroup(getToken(tokens, colMap.getOrDefault("blood", -1))));
                    donor.setPhone(normalizePhone(getToken(tokens, colMap.getOrDefault("phone", -1))));
                    donor.setCity(getToken(tokens, colMap.getOrDefault("city", -1)));
                    donor.setGender(normalizeGender(getToken(tokens, colMap.getOrDefault("gender", -1))));
                    donor.setAge(parseInt(getToken(tokens, colMap.getOrDefault("age", -1)), 25));
                    donor.setEmail(getToken(tokens, colMap.getOrDefault("email", -1)));
                    donor.setAddress(getToken(tokens, colMap.getOrDefault("address", -1)));
                    donor.setLastDonationDate(parseFlexibleDate(getToken(tokens, colMap.getOrDefault("date", -1))));
                    donor.setMedicalNotes(getToken(tokens, colMap.getOrDefault("notes", -1)));
                } else if (tokens.length >= 3) {
                    donor.setName(tokens[0].trim());
                    donor.setBloodGroup(normalizeBloodGroup(tokens[1].trim()));
                    donor.setPhone(normalizePhone(tokens[2].trim()));
                    if (tokens.length >= 4) donor.setCity(tokens[3].trim());
                    if (tokens.length >= 5) donor.setAge(parseInt(tokens[4], 25));
                }

                if ((donor.getName() == null || donor.getName().isEmpty()) && (donor.getPhone() == null || donor.getPhone().isEmpty())) {
                    continue;
                }

                validateAndAddItem(donor, result);
            }
        }
    }

    private String[] parseCsvLine(String line, String delimiter) {
        List<String> list = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\"') {
                inQuotes = !inQuotes;
            } else if (!inQuotes && line.startsWith(delimiter, i)) {
                list.add(sb.toString().trim());
                sb.setLength(0);
                i += delimiter.length() - 1;
            } else {
                sb.append(c);
            }
        }
        list.add(sb.toString().trim());
        return list.toArray(new String[0]);
    }

    private String getToken(String[] tokens, int idx) {
        if (idx >= 0 && idx < tokens.length) return tokens[idx].trim();
        return "";
    }

    // --------------------------------------------------------------------
    // PDF PARSER (.pdf)
    // --------------------------------------------------------------------
    private void parsePDF(File file, ParseResult result) throws Exception {
        try (PDDocument document = Loader.loadPDF(file)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String fullText = stripper.getText(document);

            if (fullText == null || fullText.trim().isEmpty()) {
                result.generalError = "The PDF contains no extractable text. It may be a scanned image.";
                return;
            }

            String[] lines = fullText.split("\\r?\\n");
            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.length() < 8) continue;

                // Skip header lines
                String lower = line.toLowerCase();
                if (lower.contains("blood donation") && lower.contains("management")) continue;
                if (lower.contains("donor list") || lower.contains("page ") || lower.contains("sl no")) continue;

                // Smart extraction from line
                Donor donor = extractDonorFromPdfLine(line);
                if (donor != null && donor.getName() != null && !donor.getName().isEmpty() &&
                    donor.getBloodGroup() != null && !donor.getBloodGroup().isEmpty()) {
                    validateAndAddItem(donor, result);
                }
            }
        }
    }

    private Donor extractDonorFromPdfLine(String line) {
        Donor donor = new Donor();
        donor.setAvailable(true);
        donor.setCity("Khulna"); // Default regional fallback

        // 1. Blood group
        Matcher bgMatcher = BLOOD_PATTERN.matcher(line);
        if (bgMatcher.find()) {
            donor.setBloodGroup(normalizeBloodGroup(bgMatcher.group(0)));
            line = line.substring(0, bgMatcher.start()) + " " + line.substring(bgMatcher.end());
        }

        // 2. Phone
        Matcher phoneMatcher = PHONE_PATTERN.matcher(line);
        if (phoneMatcher.find()) {
            donor.setPhone(normalizePhone(phoneMatcher.group(0)));
            line = line.substring(0, phoneMatcher.start()) + " " + line.substring(phoneMatcher.end());
        }

        // 3. Email
        Matcher emailMatcher = EMAIL_PATTERN.matcher(line);
        if (emailMatcher.find()) {
            donor.setEmail(emailMatcher.group(0));
            line = line.substring(0, emailMatcher.start()) + " " + line.substring(emailMatcher.end());
        }

        // 4. Date
        Matcher dateMatcher = DATE_PATTERN.matcher(line);
        if (dateMatcher.find()) {
            donor.setLastDonationDate(parseFlexibleDate(dateMatcher.group(0)));
            line = line.substring(0, dateMatcher.start()) + " " + line.substring(dateMatcher.end());
        }

        // 5. Age
        Matcher ageMatcher = AGE_PATTERN.matcher(line);
        if (ageMatcher.find()) {
            try {
                int age = Integer.parseInt(ageMatcher.group(0));
                donor.setAge(age);
                line = line.substring(0, ageMatcher.start()) + " " + line.substring(ageMatcher.end());
            } catch (Exception ignored) {}
        } else {
            donor.setAge(23);
        }

        // 6. Gender & City checks in remaining text
        String remaining = line.replaceAll("(?i)\\b(name|blood|group|phone|contact|mobile|city|location|age|gender|sex|notes?|remarks?|status)[\\s:]+", " ");
        remaining = remaining.replaceAll("[|,;:_]", " ").replaceAll("\\s+", " ").trim();
        String[] words = remaining.split(" ");
        StringBuilder nameBuilder = new StringBuilder();

        for (String w : words) {
            String wl = w.toLowerCase();
            if (wl.equals("male") || wl.equals("female") || wl.equals("m") || wl.equals("f")) {
                donor.setGender(normalizeGender(w));
            } else if (wl.equals("khulna") || wl.equals("dhaka") || wl.equals("jessore") || wl.equals("chittagong") || wl.equals("rajshahi")) {
                donor.setCity(capitalize(w));
            } else if (!w.matches("\\d+") && !w.isEmpty()) {
                nameBuilder.append(w).append(" ");
            }
        }

        String name = nameBuilder.toString().trim();
        // Clean leading symbols/numbers
        name = name.replaceAll("^[0-9.\\-\\s]+", "").trim();
        donor.setName(name);

        if (donor.getGender() == null || donor.getGender().isEmpty()) {
            donor.setGender("Male");
        }

        return donor;
    }

    // --------------------------------------------------------------------
    // VALIDATION & DUPLICATE CHECKING
    // --------------------------------------------------------------------
    private void validateAndAddItem(Donor donor, ParseResult result) {
        // Defaults if missing
        if (donor.getGender() == null || donor.getGender().isEmpty()) donor.setGender("Male");
        if (donor.getCity() == null || donor.getCity().isEmpty()) donor.setCity("Khulna");
        if (donor.getAge() <= 0) donor.setAge(24);

        DonorService.ValidationResult val = donorService.validateDonor(donor);
        if (val.valid) {
            result.items.add(new ImportItem(donor, true, false, "Ready to import"));
        } else {
            result.items.add(new ImportItem(donor, false, false, val.message));
        }
    }

    private void checkExistingDuplicates(ParseResult result) {
        Set<String> existingPhones = new HashSet<>();
        String sql = "SELECT phone FROM donors";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                String p = rs.getString("phone");
                if (p != null) existingPhones.add(normalizePhone(p));
            }
        } catch (SQLException ignored) {}

        for (ImportItem item : result.items) {
            if (item.valid && item.donor.getPhone() != null) {
                String norm = normalizePhone(item.donor.getPhone());
                if (existingPhones.contains(norm)) {
                    item.isDuplicate = true;
                    item.statusMessage = "Duplicate phone detected (Will update existing record)";
                }
            }
        }
    }

    // --------------------------------------------------------------------
    // BATCH DATABASE INSERTER INTO MYSQL
    // --------------------------------------------------------------------
    public interface ImportListener {
        void onProgress(int current, int total, String currentName);
    }

    public static class BatchImportResult {
        public int insertedCount = 0;
        public int updatedCount = 0;
        public int failedCount = 0;
        public List<String> errors = new ArrayList<>();
    }

    public BatchImportResult commitToDatabase(List<ImportItem> items, boolean updateDuplicates, ImportListener listener) {
        BatchImportResult bResult = new BatchImportResult();
        int total = items.size();
        int current = 0;

        for (ImportItem item : items) {
            current++;
            if (listener != null) {
                listener.onProgress(current, total, item.donor.getName());
            }

            if (!item.valid) {
                bResult.failedCount++;
                bResult.errors.add("Skipped invalid: " + item.donor.getName() + " (" + item.statusMessage + ")");
                continue;
            }

            try {
                if (item.isDuplicate && updateDuplicates) {
                    // Update existing donor by phone
                    boolean updated = updateDonorByPhone(item.donor);
                    if (updated) {
                        bResult.updatedCount++;
                    } else {
                        // Fallback to insert
                        item.donor.setDonorCode(donorDAO.generateNextDonorCode());
                        if (donorDAO.insertDonor(item.donor)) bResult.insertedCount++;
                        else bResult.failedCount++;
                    }
                } else if (!item.isDuplicate) {
                    item.donor.setDonorCode(donorDAO.generateNextDonorCode());
                    boolean inserted = donorDAO.insertDonor(item.donor);
                    if (inserted) {
                        bResult.insertedCount++;
                    } else {
                        bResult.failedCount++;
                        bResult.errors.add("Failed to insert: " + item.donor.getName());
                    }
                } else {
                    // Duplicate skipped
                    bResult.failedCount++;
                    bResult.errors.add("Skipped duplicate: " + item.donor.getName() + " (" + item.donor.getPhone() + ")");
                }
            } catch (Exception e) {
                bResult.failedCount++;
                bResult.errors.add("Error processing " + item.donor.getName() + ": " + e.getMessage());
            }
        }

        return bResult;
    }

    private boolean updateDonorByPhone(Donor donor) {
        String sql = "UPDATE donors SET name = ?, blood_group = ?, gender = ?, age = ?, email = ?, "
                   + "city = ?, address = ?, last_donation_date = ?, is_available = ?, medical_notes = ? "
                   + "WHERE phone = ? OR phone LIKE ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, donor.getName());
            pstmt.setString(2, donor.getBloodGroup());
            pstmt.setString(3, donor.getGender());
            pstmt.setInt(4, donor.getAge());
            pstmt.setString(5, donor.getEmail());
            pstmt.setString(6, donor.getCity());
            pstmt.setString(7, donor.getAddress());

            if (donor.getLastDonationDate() != null) {
                pstmt.setDate(8, java.sql.Date.valueOf(donor.getLastDonationDate()));
            } else {
                pstmt.setNull(8, java.sql.Types.DATE);
            }

            pstmt.setBoolean(9, donor.isAvailable());
            pstmt.setString(10, donor.getMedicalNotes());
            pstmt.setString(11, donor.getPhone());
            pstmt.setString(12, "%" + donor.getPhone().substring(Math.max(0, donor.getPhone().length() - 10)));

            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[FileImportService] Error updating donor by phone: " + e.getMessage());
        }
        return false;
    }

    // --------------------------------------------------------------------
    // TEMPLATE GENERATOR (Excel .xlsx and CSV)
    // --------------------------------------------------------------------
    public static void generateSampleExcelTemplate(File targetFile) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("BDMS_Donor_List");

            // Header Style
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.RED.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);

            // Columns
            String[] headers = {
                "Full Name", "Blood Group", "Contact Phone", "City", "Age", "Gender", "Email", "Address", "Last Donation Date (YYYY-MM-DD)", "Medical Notes"
            };

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // Sample Rows for Community / Blood Bank Camp
            Object[][] samples = {
                {"Farhan Ahmed", "O+", "01711998877", "Khulna", 22, "Male", "farhan@bdms.org", "Boyra Main Road, Khulna", "2026-06-15", "Regular Youth Donor Club Member"},
                {"Sumaiya Parvin", "A+", "01822887766", "Khulna", 21, "Female", "sumaiya.p@gmail.com", "Sonadanga R/A", "", "First Time Voluntary Donor"},
                {"Tariqul Islam", "B+", "01933776655", "Jessore", 26, "Male", "tariq@yahoo.com", "Chowrasta, Jessore", "2026-07-20", "Frequent Donor"},
                {"Mahir Faisal", "O-", "01555443322", "Khulna", 29, "Male", "mahir.o_neg@gmail.com", "Gollamari, Khulna", "2026-05-10", "Universal Donor"},
                {"Nafisa Tabassum", "AB+", "01666332211", "Dhaka", 24, "Female", "nafisa.t@gmail.com", "Dhanmondi, Dhaka", "", "Willing to donate in emergencies"}
            };

            for (int r = 0; r < samples.length; r++) {
                Row row = sheet.createRow(r + 1);
                for (int c = 0; c < samples[r].length; c++) {
                    Cell cell = row.createCell(c);
                    Object val = samples[r][c];
                    if (val instanceof Integer) cell.setCellValue((Integer) val);
                    else cell.setCellValue((String) val);
                }
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            try (FileOutputStream fos = new FileOutputStream(targetFile)) {
                workbook.write(fos);
            }
        }
    }

    // --------------------------------------------------------------------
    // NORMALIZATION UTILITIES
    // --------------------------------------------------------------------
    public static String normalizeBloodGroup(String raw) {
        if (raw == null) return "O+";
        String s = raw.trim().toUpperCase().replaceAll("\\s+", "");
        s = s.replace("POSITIVE", "+").replace("POS", "+");
        s = s.replace("NEGATIVE", "-").replace("NEG", "-");
        for (String bg : new String[]{"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"}) {
            if (s.equals(bg)) return bg;
        }
        return s.isEmpty() ? "O+" : s;
    }

    public static String normalizePhone(String raw) {
        if (raw == null) return "";
        String clean = raw.replaceAll("[^0-9+]", "");
        if (clean.startsWith("+88")) clean = clean.substring(3);
        if (clean.startsWith("88") && clean.length() > 11) clean = clean.substring(2);
        return clean;
    }

    public static String normalizeGender(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "Male";
        String l = raw.trim().toLowerCase();
        if (l.startsWith("f") || l.contains("female")) return "Female";
        if (l.startsWith("o") || l.contains("other")) return "Other";
        return "Male";
    }

    public static LocalDate parseFlexibleDate(String raw) {
        if (raw == null || raw.trim().isEmpty() || raw.equalsIgnoreCase("never") || raw.equalsIgnoreCase("null")) {
            return null;
        }
        raw = raw.trim();
        String[] patterns = {
            "yyyy-MM-dd", "dd-MM-yyyy", "dd/MM/yyyy", "yyyy/MM/dd", "MM/dd/yyyy", "d/M/yyyy", "d-M-yyyy"
        };
        for (String p : patterns) {
            try {
                return LocalDate.parse(raw, DateTimeFormatter.ofPattern(p));
            } catch (Exception ignored) {}
        }
        return null;
    }

    private static int parseInt(String str, int defaultVal) {
        try {
            return Integer.parseInt(str.replaceAll("[^0-9]", ""));
        } catch (Exception e) {
            return defaultVal;
        }
    }

    private static String capitalize(String text) {
        if (text == null || text.isEmpty()) return text;
        return Character.toUpperCase(text.charAt(0)) + text.substring(1).toLowerCase();
    }
}
