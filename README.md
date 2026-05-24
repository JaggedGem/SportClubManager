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

## OOP Concepts Used
- **Classes**: `Member`, `Trainer`, `Section`, DAO/Service/Controller classes
- **Inheritance**: `Person` (abstract) -> `Member`, `Trainer`
- **Polymorphism**: `List<Person>` in `ReportService.demonstratePolymorphism()`
- **Interface**: `Exportable` with `toCsvRow()`
- **Enum**: `MembershipType`
- **Collections**: `List`, `ObservableList`, `Map`

## How To Run From Terminal
```bash
mvn clean package
mvn javafx:run
```

## Notes
- Exported CSV files are saved under `data/exports/`.
- Sample data is inserted automatically on first run if the DB is empty.
