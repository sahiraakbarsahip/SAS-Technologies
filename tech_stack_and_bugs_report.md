# Tech Stack and Bug Analysis Report

This report provides a detailed breakdown of the technology stack utilized in the **SAS Technologies Training & Placement Portal** application, analyzes the local system runtime environment, and highlights multiple bugs (functional, security, database consistency, and UX) discovered during code inspection.

---

## 🛠️ Technology Stack Used

The application is structured as a full-stack system containing both a frontend and two interchangeable/mirrored backend options:

### 1. Frontend Layer
*   **Framework:** Angular 18 (Standalone Components, Signals-based logic, Router, HttpClient)
*   **State & Event Management:** RxJS (`BehaviorSubject`, `Subject`, `Observable`, `tap`)
*   **Styling:** Tailwind CSS (v3.4.17) + Custom Vanilla CSS
*   **Language:** TypeScript (v5.5.4) & HTML5
*   **Build Engine:** ESBuild (`@angular-devkit/build-angular:browser-esbuild`)

### 2. Backend Layer Options
The codebase contains two complete implementations for the REST API and Server-Sent Events (SSE) synchronization layer:

#### **Option A: Production Java Backend (Spring Boot)**
*   **Framework:** Java 17 + Spring Boot 3.2.0 (Spring Web, Spring Data JPA, CORS Web Configuration)
*   **Build System:** Apache Maven (Checked in locally under `backend/apache-maven-3.9.6/`)
*   **Persistence:** MySQL 8.0 Database (using Hibernate ORM auto schema-updates)
*   **Real-time Sync:** Server-Sent Events (SSE) via `SseEmitter` pool + heartbeat task scheduler
*   **Entry Point:** [SasPortalApplication.java](file:///c:/Users/Admin/Downloads/SAS-Tech/backend/src/main/java/com/sas/portal/SasPortalApplication.java)

#### **Option B: Mock/Offline Node Backend (Express)**
*   **Framework:** Node.js + Express.js (v4.21.2)
*   **Persistence:** File-system based JSON database (`local_db.json`)
*   **Real-time Sync:** Server-Sent Events (SSE) using custom Express streaming response headers
*   **Entry Point:** [server.ts](file:///c:/Users/Admin/Downloads/SAS-Tech/server.ts)

---

## 🚫 Running Constraints in Current Workspace

Upon running check commands on the local machine:
1.  **Missing Runtimes:** Global commands for `java`, `mvn`, `npm`, and `mysql` are not recognized in the environment's system `PATH`.
2.  **No MySQL Service:** No active MySQL or SQL database server is listening on port `3306` or registered in Windows Services.
3.  **Portable Node Found:** A portable node runtime (`v24.11.1`) was discovered nested in AppData:
    *   [node.exe](file:///C:/Users/Admin/AppData/Local/ms-playwright-go/1.57.0/node.exe)
4.  **No node_modules:** The `node_modules` dependencies are not installed in the workspace directory. Without `npm` or a global installation, building and running the Angular application or running Node scripts is restricted.

---

## 🐛 Identified Bugs

Through static code analysis of the frontend components and both backend options, the following bugs have been identified:

### 1. Course Capacity Bypass on Student Registration (Major Logic Bug)
*   **Files:** [server.ts:L430-449](file:///c:/Users/Admin/Downloads/SAS-Tech/server.ts#L430-L449) and [AuthService.java:L94-114](file:///c:/Users/Admin/Downloads/SAS-Tech/backend/src/main/java/com/sas/portal/service/AuthService.java#L94-L114)
*   **Description:** When a student signs up via the registration form, they can select a course to automatically register. However, the registration flows in both the Express backend and Spring Boot backend directly insert the enrollment and increment the count **without checking whether the course has reached its capacity limit**. In contrast, the dedicated `/api/enroll` endpoint checks:
    ```java
    if (enrolled >= capacity) { throw new ResponseStatusException(HttpStatus.GONE, "Sorry..."); }
    ```
    This allows students to bypass capacity checks completely during registration.

### 2. Out of Sync Course Enrollment Count in Java Backend (Data Consistency Bug)
*   **File:** [AuthService.java:L94-114](file:///c:/Users/Admin/Downloads/SAS-Tech/backend/src/main/java/com/sas/portal/service/AuthService.java#L94-L114)
*   **Description:** When a student registers with a `courseId`, the Spring Boot backend saves the new `Enrollment` record, but **never increments the course's `enrolledCount`** in the `courses` table. In contrast, the Express backend correctly performs:
    ```typescript
    course.enrolledCount = (course.enrolledCount || 0) + 1;
    ```
    And the Java `/api/enroll` service performs `course.setEnrolledCount(enrolled + 1)`. Because of this omission in `AuthService.java`, auto-enrollments on registration do not update the course capacity counts in MySQL.

### 3. Immediate Dashboard Access / Admin-Approval Bypass (Security Bug)
*   **Files:** [app.component.ts:L191-200](file:///c:/Users/Admin/Downloads/SAS-Tech/src/app/app.component.ts#L191-L200) and [data.service.ts:L188-196](file:///c:/Users/Admin/Downloads/SAS-Tech/src/app/services/data.service.ts#L188-L196)
*   **Description:** The application requires newly registered accounts to be approved by an Admin before logging in (login returns `403 Forbidden` if `approvalStatus == 'pending'`). However, the frontend immediately saves the response of registration using `this.setCurrentUser(res.user)` and redirects them straight to the `/dashboard`. This allows unapproved users to bypass the pending filter and access the system immediately after registration.

### 4. Seeded Users Have No Passwords in Mock JSON DB (Security/Auth Bug)
*   **File:** [local_db.json](file:///c:/Users/Admin/Downloads/SAS-Tech/local_db.json)
*   **Description:** In `local_db.json`, all default seeded user profiles (`u-admin`, `u-trainer1`, etc.) lack a `"password"` property.
    Because the password check in `server.ts` is implemented as:
    ```typescript
    if (user.password && user.password !== password) {
      return res.status(401).json({ error: "Incorrect password. Please try again." });
    }
    ```
    If `user.password` is undefined, the validation blocks are skipped entirely, allowing **login with any password** for all seed users.

### 5. Outdated Domain & Seed Data Branding Mismatch in JSON DB (Configuration Bug)
*   **File:** [local_db.json](file:///c:/Users/Admin/Downloads/SAS-Tech/local_db.json)
*   **Description:** The mock database `local_db.json` still references a legacy domain `"tvktechs.com"` (e.g. `admin@tvktechs.com`, `trainer.java@tvktechs.com`) and references `"TVK Technologies"` inside logs and mock contact messages. The project is rebranded to `"SAS Technologies"` (`sastechs.com`), which is what is configured in `DataSeeder.java` and `README.md`. Anyone attempting to log in on the Express backend using the credentials from the README (`admin@sastechs.com`) will get a `404 Not Found` error.

### 6. Strict Contact Form Validation in Angular (UX Bug)
*   **File:** [contact.component.ts:L46-55](file:///c:/Users/Admin/Downloads/SAS-Tech/src/app/components/contact/contact.component.ts#L46-L55)
*   **Description:** The frontend contact form validation forces users to provide all fields (`name`, `email`, `phone`, `subject`, `message`):
    ```typescript
    if (!this.formData.name || !this.formData.email || !this.formData.phone || !this.formData.subject || !this.formData.message) {
      this.toastService.showError("Please fill all fields");
      return;
    }
    ```
    However, both backends treat `phone` and `subject` as optional, supplying defaults like `"Not Provided"` and `"Course Inquiry"` if omitted. The frontend is unnecessarily strict, hurting the user experience.

### 7. Resetting Progress Below 100% Retains "completed" Status (Logic Bug)
*   **Files:** [server.ts:L652](file:///c:/Users/Admin/Downloads/SAS-Tech/server.ts#L652) and [EnrollmentService.java:L130-132](file:///c:/Users/Admin/Downloads/SAS-Tech/backend/src/main/java/com/sas/portal/service/EnrollmentService.java#L130-L132)
*   **Description:** When a trainer updates a student's progress to `100%`, the enrollment status changes to `"completed"`. However, if the trainer lowers the progress below 100% later, the status stays as `"completed"` because there is no logic to revert the status back to `"active"`.

### 8. Potential Crash (`NumberFormatException`) in Course Creation/Update (Crash Vulnerability)
*   **File:** [CourseService.java:L65](file:///c:/Users/Admin/Downloads/SAS-Tech/backend/src/main/java/com/sas/portal/service/CourseService.java#L65)
*   **Description:** When parsing the course capacity parameter in `CourseService.java`:
    ```java
    course.setCapacity(Integer.parseInt(capacityObj.toString()));
    ```
    If `capacityObj` is not numeric (e.g. contains decimals, text, or symbols), this will throw a `NumberFormatException` and crash the transaction with a `500 Internal Server Error` instead of a validation warning.
