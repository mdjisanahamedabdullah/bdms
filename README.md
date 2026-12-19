# Blood Donation Management System (BDMS)

A comprehensive system for streamlining blood donation processes for hospitals and blood banks. Currently in active development, featuring robust database design, donor management, inventory tracking, and emergency request broadcasting.

## 🚀 Features (Planned & In Progress)

- **Donor Registration & Management**: Complete donor profiles with eligibility tracking
- **Blood Group Search & Filtering**: Advanced search by blood type, location, availability
- **Automated Compatibility Matching**: Intelligent donor-recipient matching algorithm
- **Appointment Scheduling**: Calendar-based donation appointment system
- **Inventory Management**: Real-time blood stock tracking with expiry monitoring
- **Emergency Broadcast System**: SMS/Email notifications for urgent blood requests
- **Donation History Tracking**: Complete audit trail of all donations
- **Role-Based Access**: Admin, Staff, and Donor portals

## 🛠 Tech Stack

- **Language**: Java 11+
- **GUI Framework**: Java Swing (Modern UI patterns)
- **Database**: MySQL 8.0+ (Normalized schema)
- **Connectivity**: JDBC with HikariCP Connection Pool
- **Build Tool**: Maven
- **Architecture**: Layered MVC with Service-DAO pattern

## 📋 Prerequisites

- Java JDK 11 or higher
- MySQL Server 8.0+
- Maven 3.6+
- Git

## ⚙️ Installation & Setup

### 1. Database Setup

```sql
-- Run the SQL script (in development)
mysql -u root -p < database/bdms_schema.sql
```

### 2. Configuration

Update `src/main/resources/config.properties`:

```properties
db.url=jdbc:mysql://localhost:3306/bdms_db?useSSL=false&serverTimezone=UTC
db.username=your_mysql_username
db.password=your_mysql_password
db.pool.size=10
```

### 3. Build & Run

```bash
# Build the project
mvn clean package

# Run the application
java -jar target/bdms-1.0.0.jar
```

## 📁 Project Structure

```
bdms/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/bdms/
│   │   │       ├── controller/     # UI Controllers
│   │   │       ├── service/        # Business Logic
│   │   │       ├── dao/            # Data Access Objects
│   │   │       ├── model/          # Entity Classes
│   │   │       ├── util/           # Utilities & Helpers
│   │   │       └── App.java        # Entry Point
│   │   └── resources/
│   │       ├── config.properties   # DB Configuration
│   │       └── fxml/               # UI Layouts
│   └── test/
│       └── java/
│           └── com/bdms/           # Unit Tests
├── database/
│   └── bdms_schema.sql             # Database Schema (WIP)
├── pom.xml                         # Maven Configuration
└── README.md
```

## 🗄 Database Schema Overview (Design)

```sql
-- Core Tables (Design Phase)
donors (id, full_name, blood_group, dob, gender, phone, email, address, 
        last_donation_date, eligibility_status, medical_notes, created_at)

blood_inventory (id, blood_group, component_type, quantity_ml, 
                 collection_date, expiry_date, status, donor_id)

donation_records (id, donor_id, blood_group, quantity_ml, 
                  donation_date, staff_id, screening_result)

requests (id, patient_name, blood_group, component_type, quantity_needed,
          urgency_level, hospital_name, contact_person, contact_phone,
          status, request_date, fulfilled_date)

appointments (id, donor_id, appointment_date, time_slot, 
              status, center_location, notes)

users (id, username, password_hash, role, email, full_name, created_at)
```

## 🎯 Key Modules (Development Roadmap)

| Module | Status | Description |
|--------|--------|-------------|
| **Donor Portal** | 🔄 In Progress | Registration, profile, appointment booking, history |
| **Staff Dashboard** | 📋 Planned | Inventory management, request processing, donor screening |
| **Admin Panel** | 📋 Planned | User management, system config, reports, analytics |
| **Compatibility Engine** | 🔄 In Progress | Blood group matching algorithm with Rh factor |
| **Inventory Tracker** | 📋 Planned | Real-time stock, expiry alerts, auto-reorder triggers |
| **Emergency Alerts** | 📋 Planned | SMS/Email broadcast for critical shortages |

## 🔒 Security & Compliance

- BCrypt password hashing
- HIPAA-aligned data handling for medical info
- Prepared statements (SQL injection prevention)
- Role-based access control (RBAC)
- Audit logging for all blood transactions
- Data retention policies

## 📸 Screenshots

> *Screenshots will be added as development progresses*

## 🛣 Roadmap

- [x] Database schema design
- [x] Core entity models
- [ ] DAO layer implementation
- [ ] Service layer with business logic
- [ ] Swing UI components
- [ ] Integration testing
- [ ] Deployment documentation

## 🤝 Contributing

This is an active course project. Contributions welcome after initial release.

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 👨‍💻 Author

**Md. Jisan Ahamed**
- GitHub: [@mdjisanahamedabdullah](https://github.com/mdjisanahamedabdullah)
- LinkedIn: [md-jisan-ahamed-abdullah](https://linkedin.com/in/md-jisan-ahamed-abdullah)
- Email: mdjisanahamedabdullah@gmail.com

## 🙏 Acknowledgments

- Course project at North Western University (Fall 2026 - Present)
- Team of 2 developers
- Built as part of CSE curriculum

---

⭐ **Watch this repo for updates!**