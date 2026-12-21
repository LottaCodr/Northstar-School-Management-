# Northstar Desktop (native JavaFX)

This is the primary desktop GUI. It is a native Java application built with JavaFX controls and charts; it does not render HTML or use Swing. The React/Vite application at the repository root is retained as a browser-based companion preview.

## Run

Requirements: JDK 21 and Maven 3.9+.

```bash
cd backend && mvn spring-boot:run
# In a second terminal
cd desktop && mvn javafx:run
```

The desktop client calls `http://localhost:8080/api/v1` and uses local demo records when the API is unavailable. Change the endpoint with `mvn javafx:run -Djavafx.args="-Dnorthstar.api=http://localhost:8080/api/v1"`.

Implemented native screens: overview dashboard and attendance chart, student directory with search/filter and CSV export, student enrollment dialog connected to the REST API, attendance, finance, and school module workspaces.

## Authentication

The backend now requires authentication for `/api/v1/*`. Supply demo credentials as JVM system properties so the client logs in and sends the bearer token (omit them to stay in offline demo mode):

```bash
mvn javafx:run -Dnorthstar.username=<demo-user> -Dnorthstar.password=<demo-password>
```

Use one of the seeded demo accounts documented in the root `CONTRIBUTING.md`. Never pass real credentials on a shared machine — command-line properties are visible in process listings.
