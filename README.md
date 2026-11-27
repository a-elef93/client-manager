# License Desk

A Java desktop application for managing clients and tracking license renewals. A calm blue-and-gray interface keeps upcoming deadlines visible without email services or a separate database server.

A personal portfolio rebuild inspired by a client-registration and renewal-notification application I worked on during my Java internship. This repository contains a new implementation with fictional demo data, not the original employer's code or records.

![License Desk desktop interface](docs/screenshot.png)

## Features

- Create, edit, search and delete clients: first name, last name, AFM and phone.
- Manage one current license per client: unique number, issue date and expiry date.
- Dashboard counters and in-app notifications for expired licenses, licenses due in 0–30 days and licenses due in 31–60 days.
- Renew a license by updating its dates; the dashboard immediately reflects its new status.
- Search by client name, AFM, phone or license number; combine search with status filters.
- Persistent local SQL storage, prepared statements, unique constraints and transactional writes.
- Separate in-memory demo mode with six fictional clients. Demo edits never touch the real database.
- Keyboard-friendly forms, input validation and a confirmation before deletion.

## Stack

Java 21 · Swing · [FlatLaf](https://www.formdev.com/flatlaf/) · [H2 Database](https://h2database.com/) · JDBC · Maven · JUnit 5 · GitHub Actions

## Run

Requirements: JDK 21 or newer and Maven 3.9+ to build. A Java 21+ runtime is sufficient for the packaged JAR.

```sh
mvn clean verify
java -jar target/client-license-manager.jar
```

Explore the interface without creating persistent client records:

```sh
java -jar target/client-license-manager.jar --demo
```

Or use `./run.sh` / `run.bat` after building. On macOS, `JAVA_HOME=$(/usr/libexec/java_home -v 21)` selects an installed Java 21 JDK.

Data is stored in `./data/licenses.mv.db`, relative to the working directory. `run.sh` and `run.bat` use the project directory consistently. Choose an explicit data location when launching the JAR from elsewhere:

```sh
java -Dlicense.manager.dataDir=/absolute/path/to/data -jar target/client-license-manager.jar
```

Close the application before backing up the data directory. Only one running instance should use a given database file. No database server or database password configuration is needed for this local embedded setup.

## Renewal rules

| Days until expiry | Status |
| --- | --- |
| Negative | Expired |
| 0–30 inclusive | Due in 0–30 days |
| 31–60 inclusive | Due in 31–60 days |
| 61 or more | Active |

A license expiring today is **due today**, not expired. These are calendar-day windows, not calendar months. Status is calculated using the computer's local date, refreshed after edits and every minute while the app is open. Alerts are displayed inside the application; nothing runs when it is closed.

`Renew license` requires an expiry date later than both today and the previous expiry. The issue date must precede the expiry date. The editor starts with the existing dates so the operator explicitly enters the actual renewal dates. If a renewal still expires within 60 days, it correctly remains in the attention list.

## Data model and design

```text
clients                         licenses
---------------------------     ---------------------------
id           BIGINT PK     <--- client_id    BIGINT PK / FK
first_name   VARCHAR(80)         license_number VARCHAR(80) UNIQUE
last_name    VARCHAR(80)         issued_on    DATE
afm          VARCHAR(9) UNIQUE   expires_on   DATE
phone        VARCHAR(30)
```

`licenses.client_id` is also its primary key, enforcing one current license per client. Deleting a client cascades to their license. A transaction saves the client and license together, including rolling back client changes if a license number conflicts.

- `ClientLicense`: immutable record and input validation.
- `RenewalStatus`: deterministic date rules.
- `LicenseRepository`: JDBC schema, prepared SQL and transactions.
- `LicenseDesk`: Swing dashboard, filters and modal forms.
- `Main`: theme, database selection and application lifecycle.
- `DemoData`: fictional data used only in demo mode and tests.

AFM validation checks nine digits and uniqueness, **not** the official checksum or registry. Phone validation checks format, not ownership. Dates use `LocalDate`; identifiers stay strings to preserve leading zeroes.

## Tests

```sh
mvn -Djava.awt.headless=true verify
```

Tests cover the 0/30/31/60/61-day boundaries, leap day and year changes, input validation, CRUD and renewal, uniqueness, transaction rollback, file persistence after reopening, literal SQL input, and Swing search/status filters. CI builds the runnable JAR and uploads it as a workflow artifact.

To regenerate the screenshot from the real Swing view with fixed demo dates, after building:

```sh
# macOS / Linux; use ; instead of : in the classpath on Windows
java -Djava.awt.headless=true -cp target/test-classes:target/client-license-manager.jar io.github.aelef93.licenses.Preview
```

## Scope

This is a single-user portfolio application. It has no login, encryption at rest, cloud synchronization, external notifications, multi-user access or renewal history. Renewals replace the current license details. It is intended for demos with fictional information; production use with personal data would require a separate security and operational design.

## CV description

> Built a Java desktop application with Swing and a SQL database to manage client records and license renewals, featuring in-app expiration alerts, transactional JDBC persistence and automated JUnit tests.

Describe this repository as a personal rebuild inspired by internship experience; describe the actual internship work separately.
