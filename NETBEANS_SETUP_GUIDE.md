# Apache NetBeans Setup & Execution Guide
## Blood Donation Management System (BDMS)
### Voluntary Blood Donor Registry & Emergency Dispatch System

---

### 1. Opening the Project in Apache NetBeans
1. Open **Apache NetBeans 12.6** (or newer).
2. Go to the top menu: **File > Open Project...** (or press `Ctrl + Shift + O`).
3. In the file browser dialog, navigate to:
   ```
   H:\BloodDonationManagementSystem
   ```
4. NetBeans will detect the project icon (represented with a small `m` Maven coffee cup icon).
5. Click **Open Project**.

---

### 2. Project Architecture According to Lab Tutorial (2nd PDF)
The 2nd PDF (*Apache NetBeans 12.6 - Introduction to GUI Building*) outlines the core principles of Swing desktop application development:
- **`JFrame` Container**: The primary top-level window container (`com.bdms.ui.MainFrame` and `com.bdms.ui.LoginFrame`).
- **`JPanel` with `TitledBorder`**: Used in the Donor Details Form (`Donor Information & Medical Details`), exactly mirroring Exercise 2 in the tutorial.
- **Components (`JLabels`, `JTextFields`, `JButtons`, `JComboBox`, `JTable`)**:
  - `txtName`, `txtPhone`, `txtEmail`, `txtCity`, `txtAddress`, `txtLastDonationDate`
  - `cmbBloodGroup`, `cmbGender`, `spnAge`, `chkAvailable`
- **Event Handling & ActionListeners**:
  - `btnSaveDonor`: Action event triggers input validation and database insert via `DonorService`.
  - `btnClearForm`: Action event clears all form fields (`setText("")`), exactly as demonstrated in Exercise 3 (*Making the Clear Button Work*).
  - `btnUpdateDonor` & `btnDeleteDonor`: Event handlers for CRUD manipulation.
  - `btnRecordDonation`: Action event logs donation and recalculates safe gap.
  - `System.exit(0)`: Linked to the Exit menu and window close event (*Making the Exit Button Work*).

---

### 3. How to Run Inside NetBeans (Exercise 4 in PDF)
- **Direct Run**:
  - Press **`F6`** or click the green **Run Project** button on the NetBeans toolbar.
  - Alternatively: Right-click `blood-donation-system` in the Projects pane and click **Run**.
- **NetBeans Actions configuration**:
  - The project includes pre-configured `nbactions.xml` which maps `exec:exec` directly to `com.bdms.MainApp`.

---

### 4. How to Clean and Build (Generating Executable JAR)
1. In NetBeans, press **`Shift + F11`** or click **Run > Clean and Build Project**.
2. NetBeans compiles all source files and produces a self-contained, runnable Fat JAR in:
   ```
   H:\BloodDonationManagementSystem\target\blood-donation-system-1.0.0-jar-with-dependencies.jar
   ```
3. You can double-click this JAR or launch it from any command prompt:
   ```cmd
   java -jar blood-donation-system-1.0.0-jar-with-dependencies.jar
   ```

---

### 5. Running Outside NetBeans (1-Click Launchers)
We have also provided two 1-click startup scripts:
1. **`run.bat`**: Double-click `run.bat` in Windows Explorer. It automatically detects the NetBeans JDK and launches the application.
2. **`run.ps1`**: Right-click and choose *Run with PowerShell*.
