# Bookstore Management System - REST API (Java / Spring Boot)

This is a backend REST API for a Bookstore Management System developed using Java and Spring Boot. It provides capabilities for book management, user authentication (JWT-based role security), and secure order processing with automatic inventory tracking.

---

## 🛠️ Tech Stack
* **Java** (JDK 17)
* **Spring Boot** (Spring Security, Spring Data JPA, Hibernate, Spring Web)
* **Database**: MySQL
* **JWT (JSON Web Tokens)**: Secure token-based user authorization
* **API Documentation**: OpenAPI / Swagger UI
* **Testing**: JUnit 5, Spring MockMvc

---

## 🚀 Key Features
1. **Book Management (CRUD)**:
   * View all books or view a single book by ID.
   * Search books by title or author (case-insensitive).
   * Filter books by genre.
   * Paginated book listing endpoint.
   * Admin-only access to add, update (including ISBN validation), and delete books.

2. **User Authentication & Role-Based Security**:
   * Password hashing using BCrypt.
   * Custom filter for JWT validation on incoming requests.
   * Restricted endpoints based on roles (`ROLE_CUSTOMER` and `ROLE_ADMIN`).

3. **Order Processing**:
   * Customers place orders with books and quantities.
   * Automatic stock availability checks and real-time inventory deduction.
   * Dynamic total order price calculation.
   * Secure order history retrieval (Customers can only view their own orders; Admins can see all orders).
   * Admin status update pipeline (`PENDING`, `SHIPPED`, `DELIVERED`).

4. **Error Handling**:
   * Global Exception Handler mapping exceptions to clear semantic HTTP statuses:
     * `400 Bad Request` (for validation errors and insufficient stock)
     * `401 Unauthorized` (for missing/invalid JWT tokens)
     * `403 Forbidden` (for accessing restricted operations or other customers' orders)
     * `404 Not Found` (for missing books or orders)

---

## 📋 API Endpoints

### 🔐 Authentication
* `POST /api/register` - Register a new User (`Role`: `CUSTOMER` or `ADMIN`)
* `POST /api/login` - Authenticate credentials and return a Bearer JWT Token

### 📚 Books
* `GET /api/books` - Retrieve all books (authenticated)
* `GET /api/books/page` - Retrieve paginated books (e.g. `?page=0&size=5`)
* `GET /api/books/{id}` - Retrieve details of a single book by ID
* `GET /api/books/search` - Search books by title or author query (e.g. `?query=Martin`)
* `GET /api/books/genre/{genre}` - Filter books by genre
* `POST /api/books` - Add a new book (Admin Only)
* `PUT /api/books/{id}` - Update book details (Admin Only)
* `DELETE /api/books/{id}` - Delete a book (Admin Only)

### 🛒 Orders
* `POST /api/orders` - Place a new order with stock validation (Customer Only)
* `GET /api/orders/my-orders` - Retrieve personal order history with pagination (Customer Only)
* `GET /api/orders` - Retrieve list of all orders (Admin Only)
* `GET /api/orders/{id}` - Retrieve details of a single order (Admin or Owner Customer)
* `PUT /api/orders/{id}/status` - Update order status (Admin Only)

---

## ⚙️ Configuration & Setup

### 1. Database Configuration
Ensure MySQL Server is running locally on port `3306` and create the schema:
```sql
CREATE DATABASE bookstore_db;
```
Configure your database username, password, and port in `src/main/resources/application.properties`:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/bookstore_db
spring.datasource.username=YOUR_MYSQL_USERNAME
spring.datasource.password=YOUR_MYSQL_PASSWORD
server.port=8081
```

### 2. Running the Application
Run the application from the root project directory:
```bash
mvn spring-boot:run
```
The server will start on **`http://localhost:8081`**.

### 3. API Documentation (Swagger UI)
Once the server is running, you can access the interactive Swagger API documentation page to test all endpoints:
👉 **[http://localhost:8081/swagger-ui/index.html](http://localhost:8081/swagger-ui/index.html)**

*Use the **Authorize** lock button in the upper right to submit your JWT Bearer token after logging in (`POST /api/login`).*

---

## 🧪 Testing
Run the automated integration test suite:
```bash
mvn clean test
```
The tests compile, load the Spring container, register test accounts, login, test authorization filters, perform books CRUD, place orders, and verify stock deduction logic.
