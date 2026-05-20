# SportClubManager

## Project Description
SportClubManager is a JavaFX desktop application for managing a sports club.  
It provides full CRUD for members, trainers, and sections, advanced search/filtering, reports, and CSV export using a local SQLite database.

## Technologies Used
- Java 21
- Maven
- JavaFX 21 (`javafx-controls`, `javafx-fxml`)
- SQLite (`sqlite-jdbc`)
- IntelliJ IDEA project structure

## Main Features
- Modern dark-mode JavaFX UI
- Deeper dark premium theme (high contrast)
- Motion design touches (entrance, hover, refresh transitions)
- Sidebar navigation with dedicated screens:
  - Dashboard (analytics)
  - Members
  - Trainers
  - Sections
  - Reports
- Dashboard experience:
  - KPI cards
  - Members-by-section chart
  - Membership distribution chart
  - Trainer workload matrix
  - Activity feed and operational highlights
- SQLite DB initialization on startup:
  - Creates `data/` directory if missing
  - Creates `data/sportclub.db`
  - Enables `PRAGMA foreign_keys = ON`
  - Creates tables if they do not exist
  - Seeds sample data if DB is empty
- CRUD operations:
  - Members
  - Trainers
  - Sections
- Create/Edit via modal popup forms (instead of side panel forms)
- Search and filtering:
  - Members: search + section filter + membership filter
  - Trainers: search by name/email/specialization
  - Sections: search + trainer filter
- Reports (4):
  1. Members by Section
  2. Income by Section
  3. Trainers Workload
  4. Membership Type Distribution
- Report visual preview:
  - Dynamic bar/pie visualization based on report type
  - Contextual insight text
- CSV export:
  - Members
  - Trainers
  - Sections
  - Current report
- Validation and exception handling with clear user messages

## Database Structure
Database file: `data/sportclub.db`

### `trainers`
- `id INTEGER PRIMARY KEY AUTOINCREMENT`
- `first_name TEXT NOT NULL`
- `last_name TEXT NOT NULL`
- `email TEXT NOT NULL UNIQUE`
- `phone TEXT`
- `specialization TEXT NOT NULL`

### `sections`
- `id INTEGER PRIMARY KEY AUTOINCREMENT`
- `name TEXT NOT NULL`
- `sport_type TEXT NOT NULL`
- `monthly_price REAL NOT NULL CHECK(monthly_price >= 0)`
- `trainer_id INTEGER NOT NULL`
- `FOREIGN KEY trainer_id REFERENCES trainers(id) ON DELETE RESTRICT`

### `members`
- `id INTEGER PRIMARY KEY AUTOINCREMENT`
- `first_name TEXT NOT NULL`
- `last_name TEXT NOT NULL`
- `email TEXT NOT NULL UNIQUE`
- `phone TEXT`
- `age INTEGER NOT NULL CHECK(age > 0)`
- `membership_type TEXT NOT NULL`
- `section_id INTEGER NOT NULL`
- `FOREIGN KEY section_id REFERENCES sections(id) ON DELETE RESTRICT`

## OOP Concepts Used
- **Classes**: `Member`, `Trainer`, `Section`, DAO/Service/Controller classes
- **Inheritance**: `Person` (abstract) -> `Member`, `Trainer`
- **Polymorphism**: `List<Person>` in `ReportService.demonstratePolymorphism()`
- **Interface**: `Exportable` with `toCsvRow()`
- **Enum**: `MembershipType`
- **Collections**: `List`, `ObservableList`, `Map`

## Project Structure
```text
src/main/java/com/sportclub
├── MainApp.java
├── config
│   └── Database.java
├── model
│   ├── Person.java
│   ├── Member.java
│   ├── Trainer.java
│   ├── Section.java
│   ├── MembershipType.java
│   ├── ReportRow.java
│   └── Exportable.java
├── dao
│   ├── GenericDAO.java
│   ├── MemberDAO.java
│   ├── TrainerDAO.java
│   └── SectionDAO.java
├── service
│   ├── MemberService.java
│   ├── TrainerService.java
│   ├── SectionService.java
│   ├── ReportService.java
│   ├── ExportService.java
│   └── ValidationService.java
├── controller
│   ├── MainController.java
│   ├── MemberController.java
│   ├── TrainerController.java
│   ├── SectionController.java
│   └── ReportController.java
└── util
    ├── AlertUtil.java
    └── CsvUtil.java

src/main/resources/com/sportclub
├── main-view.fxml
├── members-view.fxml
├── trainers-view.fxml
├── sections-view.fxml
├── reports-view.fxml
└── style.css
```

## How To Run In IntelliJ IDEA
1. Open the project folder in IntelliJ.
2. Ensure Project SDK is **Java 21**.
3. Reload Maven dependencies.
4. Run `MainApp` (`com.sportclub.MainApp`) or run Maven goal `javafx:run`.

## How To Run From Terminal
```bash
mvn clean package
mvn javafx:run
```

## Screenshots (Placeholders)
- `docs/screenshots/members.png`
- `docs/screenshots/trainers.png`
- `docs/screenshots/sections.png`
- `docs/screenshots/reports.png`

## Evaluation Checklist (School Rubric)
- [x] JavaFX GUI
- [x] SQLite database
- [x] CRUD for 3 entities
- [x] Search and filtering
- [x] Minimum 3 reports (implemented 4)
- [x] Export to CSV
- [x] OOP: classes, inheritance, polymorphism, interface, enum, collections
- [x] Validation
- [x] Exception handling
- [x] Clean layered structure (model/dao/service/controller/util)
- [x] Modern dark-mode UI

## Notes
- Exported CSV files are saved under `data/exports/`.
- Sample data is inserted automatically on first run if the DB is empty.
