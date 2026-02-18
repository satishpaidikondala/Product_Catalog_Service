# 🛒 Product Catalog Service

A robust, production-ready backend microservice for e-commerce product catalog management, built with **Java 17** and **Spring Boot 3**. Features the **Repository Pattern**, **Unit of Work** for transactional integrity, and **Advanced Search** with database indexing.

---

## 📋 Table of Contents

- [Architecture](#-architecture)
- [Tech Stack](#-tech-stack)
- [Getting Started](#-getting-started)
- [API Endpoints](#-api-endpoints)
- [Advanced Search](#-advanced-search)
- [Testing](#-testing)
- [Project Structure](#-project-structure)
- [Architectural Decisions](#-architectural-decisions)
- [Database Schema](#-database-schema)

---

## 🏗 Architecture

```
┌─────────────────────────────────────────────────────┐
│                   REST Controllers                   │
│        (ProductController, CategoryController)       │
├─────────────────────────────────────────────────────┤
│                    Service Layer                     │
│          (ProductService, CategoryService)           │
├─────────────────────────────────────────────────────┤
│                   Unit of Work                       │
│     (IUnitOfWork → JpaUnitOfWork + Factory)          │
├─────────────────────────────────────────────────────┤
│                  Repository Layer                    │
│  (IProductRepository → ProductRepositoryImpl)        │
│  (ICategoryRepository → CategoryRepositoryImpl)      │
├─────────────────────────────────────────────────────┤
│              JPA / EntityManager                     │
├─────────────────────────────────────────────────────┤
│                 PostgreSQL Database                   │
└─────────────────────────────────────────────────────┘
```

---

## 🛠 Tech Stack

| Component        | Technology                       |
|-----------------|----------------------------------|
| Language         | Java 17                          |
| Framework        | Spring Boot 3.2.5                |
| ORM              | JPA / Hibernate                  |
| Database         | PostgreSQL 14                    |
| API Docs         | SpringDoc OpenAPI (Swagger UI)   |
| Testing          | JUnit 5, Mockito, MockMvc, H2   |
| Build Tool       | Maven                            |
| Containerization | Docker, Docker Compose           |

---

## 🚀 Getting Started

### Prerequisites

- **Docker** and **Docker Compose** installed

### One-Command Setup

```bash
docker-compose up --build -d
```

This will:
1. Start a PostgreSQL 14 database
2. Build and start the Spring Boot application
3. Automatically seed the database with **3 categories** and **12 products**

### Access Points

| Service          | URL                                        |
|-----------------|--------------------------------------------|
| API Base         | `http://localhost:8080`                     |
| Swagger UI       | `http://localhost:8080/swagger-ui.html`     |
| OpenAPI JSON     | `http://localhost:8080/api-docs`            |
| Health Check     | `http://localhost:8080/health`              |

### Local Development (without Docker)

```bash
# Requires Java 17+ and Maven
# Set environment variables (see .env.example)
mvn spring-boot:run
```

---

## 📡 API Endpoints

### Products

| Method   | Endpoint             | Description                    | Status Codes     |
|----------|---------------------|--------------------------------|------------------|
| `POST`   | `/products`          | Create a new product           | 201, 400         |
| `GET`    | `/products/{id}`     | Get product by ID              | 200, 404         |
| `GET`    | `/products`          | List all products (paginated)  | 200              |
| `PUT`    | `/products/{id}`     | Update a product               | 200, 404         |
| `DELETE` | `/products/{id}`     | Delete a product               | 204, 404         |
| `GET`    | `/products/search`   | Advanced product search        | 200              |

### Categories

| Method   | Endpoint             | Description                    | Status Codes     |
|----------|---------------------|--------------------------------|------------------|
| `POST`   | `/categories`        | Create a new category          | 201, 400, 409    |
| `GET`    | `/categories/{id}`   | Get category by ID             | 200, 404         |
| `GET`    | `/categories`        | List all categories (paginated)| 200              |
| `PUT`    | `/categories/{id}`   | Update a category              | 200, 404         |
| `DELETE` | `/categories/{id}`   | Delete a category              | 204, 404         |

### Health

| Method   | Endpoint   | Description      |
|----------|-----------|------------------|
| `GET`    | `/health`  | Health check     |

### Example Requests

**Create a Product:**
```bash
curl -X POST http://localhost:8080/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Wireless Mouse",
    "description": "Ergonomic wireless mouse with USB receiver",
    "price": 29.99,
    "sku": "ELEC-WM-100",
    "categoryIds": ["<category-uuid>"]
  }'
```

**Response (201 Created):**
```json
{
  "id": "a1b2c3d4-...",
  "name": "Wireless Mouse",
  "description": "Ergonomic wireless mouse with USB receiver",
  "price": 29.99,
  "sku": "ELEC-WM-100",
  "categories": [
    { "id": "...", "name": "Electronics", "description": "..." }
  ],
  "createdAt": "2026-02-17T13:00:00",
  "updatedAt": "2026-02-17T13:00:00"
}
```

**Search Products:**
```bash
curl "http://localhost:8080/products/search?q=wireless&min_price=10&max_price=100&skip=0&limit=10"
```

**Response:**
```json
{
  "items": [ { "id": "...", "name": "Wireless Mouse", ... } ],
  "total": 1,
  "skip": 0,
  "limit": 10
}
```

---

## 🔍 Advanced Search

The `GET /products/search` endpoint supports combining multiple filters:

| Parameter     | Type       | Description                          |
|--------------|------------|--------------------------------------|
| `q`          | String     | Keyword search (name & description)  |
| `category_id`| UUID[]     | Filter by one or more category IDs   |
| `min_price`  | BigDecimal | Minimum price filter                 |
| `max_price`  | BigDecimal | Maximum price filter                 |
| `skip`       | int        | Pagination offset (default: 0)       |
| `limit`      | int        | Page size (default: 10)              |

### Search Optimization

- **B-tree indexes** on `name`, `price`, `sku` columns for fast filtering
- **GIN index** with `tsvector` for PostgreSQL full-text search
- **JPA Criteria API** for dynamic query construction — only active filters generate SQL predicates
- **Junction table indexes** on `product_id` and `category_id` for efficient joins

---

## 🧪 Testing

### Run All Tests

```bash
mvn test
```

### Test Structure

| Test Class                            | Type        | Description                              |
|---------------------------------------|-------------|------------------------------------------|
| `ProductRepositoryTest`               | Unit        | Repository with mocked EntityManager     |
| `CategoryRepositoryTest`              | Unit        | Category repository isolation tests      |
| `ProductServiceTest`                  | Unit        | Service logic with mocked UoW            |
| `ProductControllerIntegrationTest`    | Integration | Full product API lifecycle (H2 DB)       |
| `CategoryControllerIntegrationTest`   | Integration | Full category API lifecycle (H2 DB)      |

---

## 📁 Project Structure

```
Product_Catalog_Service/
├── src/
│   ├── main/java/com/productcatalog/
│   │   ├── ProductCatalogApplication.java     # Entry point
│   │   ├── config/
│   │   │   ├── OpenApiConfig.java             # Swagger configuration
│   │   │   └── DataSeeder.java                # Database seeding (12 products, 3 categories)
│   │   ├── controller/
│   │   │   ├── ProductController.java         # Product REST endpoints
│   │   │   ├── CategoryController.java        # Category REST endpoints
│   │   │   └── HealthController.java          # Health check
│   │   ├── dto/
│   │   │   ├── ProductDTO.java                # Product request DTO (with validation)
│   │   │   ├── ProductResponseDTO.java        # Product response DTO
│   │   │   ├── CategoryDTO.java               # Category request DTO
│   │   │   ├── CategoryResponseDTO.java       # Category response DTO
│   │   │   ├── SearchResultDTO.java           # Paginated search result
│   │   │   └── ErrorResponse.java             # Consistent error response
│   │   ├── exception/
│   │   │   ├── GlobalExceptionHandler.java    # @ControllerAdvice error handling
│   │   │   ├── ResourceNotFoundException.java # 404 exception
│   │   │   └── DuplicateResourceException.java# 409 exception
│   │   ├── model/
│   │   │   ├── Product.java                   # Product JPA entity
│   │   │   └── Category.java                  # Category JPA entity
│   │   ├── repository/
│   │   │   ├── IRepository.java               # Generic repository interface
│   │   │   ├── IProductRepository.java        # Product repository interface
│   │   │   ├── ICategoryRepository.java       # Category repository interface
│   │   │   └── impl/
│   │   │       ├── ProductRepositoryImpl.java # Product repository (Criteria API)
│   │   │       └── CategoryRepositoryImpl.java# Category repository
│   │   ├── service/
│   │   │   ├── ProductService.java            # Product business logic
│   │   │   └── CategoryService.java           # Category business logic
│   │   └── unitofwork/
│   │       ├── IUnitOfWork.java               # UoW interface
│   │       ├── JpaUnitOfWork.java             # JPA UoW implementation
│   │       └── UnitOfWorkFactory.java         # UoW factory (Spring bean)
│   ├── main/resources/
│   │   └── application.properties             # App configuration
│   └── test/
│       ├── java/com/productcatalog/
│       │   ├── repository/                    # Repository unit tests
│       │   ├── service/                       # Service unit tests
│       │   └── controller/                    # Integration tests
│       └── resources/
│           └── application-test.properties    # H2 test configuration
├── schema.sql                                 # PostgreSQL DDL + indexes
├── Dockerfile                                 # Multi-stage Docker build
├── docker-compose.yml                         # App + PostgreSQL orchestration
├── .env.example                               # Environment variable template
├── pom.xml                                    # Maven dependencies
└── README.md                                  # This file
```

---

## 🧱 Architectural Decisions

### Repository Pattern
All data access is abstracted behind interfaces (`IProductRepository`, `ICategoryRepository`) extending a generic `IRepository<T, ID>`. Concrete implementations use JPA `EntityManager` directly (not Spring Data repositories), fully encapsulating SQL/JPQL within the repository layer. The service and controller layers have **zero knowledge** of the underlying database.

### Unit of Work Pattern
`JpaUnitOfWork` manages `EntityManager` lifecycle and transaction boundaries (`begin`, `commit`, `rollback`, `close`). A `UnitOfWorkFactory` (Spring bean) creates a fresh UoW per operation, ensuring:
- **Atomicity**: Creating a product and linking it to categories happens in a single transaction
- **Isolation**: Each request operates on its own `EntityManager`
- **Cleanup**: `try-with-resources` ensures proper resource disposal

### Advanced Search Strategy
The `ProductRepositoryImpl.search()` method uses the **JPA Criteria API** to dynamically build queries. Only non-null filters generate SQL predicates, avoiding unnecessary `WHERE` clauses. PostgreSQL indexes (B-tree + GIN for full-text) ensure query performance scales with data growth.

### Error Handling
A `@RestControllerAdvice` (`GlobalExceptionHandler`) catches all exceptions and maps them to consistent `ErrorResponse` bodies with proper HTTP status codes (400, 404, 409, 500).

---

## 🗄 Database Schema

```
┌─────────────┐       ┌──────────────────────┐       ┌─────────────┐
│  categories  │       │  product_categories  │       │   products   │
├─────────────┤       ├──────────────────────┤       ├─────────────┤
│ id (PK,UUID)│◄──────│ category_id (FK,PK)  │       │ id (PK,UUID)│
│ name (UQ)   │       │ product_id (FK,PK)   │──────►│ name        │
│ description  │       └──────────────────────┘       │ description │
└─────────────┘                                       │ price       │
                                                      │ sku (UQ)    │
                                                      │ created_at  │
                                                      │ updated_at  │
                                                      └─────────────┘
```

---

## 📄 License

MIT License