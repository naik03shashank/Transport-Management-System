# Transport Management System (TMS) - Backend

A comprehensive backend system for managing transportation loads, transporters, bids, and bookings built with Spring Boot 3.2+ and PostgreSQL.

## 🚀 Tech Stack

- **Java**: 17+
- **Spring Boot**: 3.2.0
- **Database**: PostgreSQL
- **ORM**: Spring Data JPA / Hibernate
- **Build Tool**: Maven

## 📋 Prerequisites

- Java 17 or higher
- Maven 3.6+
- PostgreSQL 12+
- IDE (IntelliJ IDEA / Eclipse / VS Code)

## 🛠️ Setup Instructions

### 1. Database Setup

Create a PostgreSQL database:

```sql
CREATE DATABASE tms_db;
```

### 2. Configuration

Update `src/main/resources/application.properties` with your PostgreSQL credentials:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/tms_db
spring.datasource.username=your_username
spring.datasource.password=your_password
```

### 3. Build and Run

```bash
# Build the project
mvn clean install

# Run the application
mvn spring-boot:run
```

The application will start on `http://localhost:8080`

## 📊 Database Schema

### Entity Relationship Diagram

```
┌─────────────┐         ┌─────────────┐         ┌─────────────┐
│    Load     │◄────────┤     Bid     │────────►│ Transporter │
│             │         │             │         │             │
│ - loadId    │         │ - bidId     │         │ - transporterId
│ - shipperId │         │ - loadId    │         │ - companyName
│ - status    │         │ - transporterId       │ - rating
│ - noOfTrucks│         │ - proposedRate       │ - availableTrucks
│ - version   │         │ - status    │         │             │
└──────┬──────┘         └──────┬──────┘         └──────┬──────┘
       │                       │                       │
       │                       │                       │
       │         ┌─────────────▼──────┐                │
       └────────►│     Booking        │◄──────────────┘
                 │                    │
                 │ - bookingId        │
                 │ - loadId           │
                 │ - bidId            │
                 │ - transporterId    │
                 │ - allocatedTrucks  │
                 │ - finalRate        │
                 │ - status           │
                 └────────────────────┘
```

### Tables

1. **loads** - Stores load information
   - Primary Key: `loadId` (UUID)
   - Indexes: `shipperId`, `status`
   - Optimistic Locking: `version` column

2. **transporters** - Stores transporter information
   - Primary Key: `transporterId` (UUID)
   - Unique: `companyName`

3. **transporter_trucks** - Stores available trucks by type (ElementCollection)
   - Foreign Key: `transporter_id`
   - Columns: `truck_type`, `count`

4. **bids** - Stores bid information
   - Primary Key: `bidId` (UUID)
   - Foreign Keys: `loadId`, `transporterId`
   - Indexes: `loadId`, `transporterId`, `status`

5. **bookings** - Stores booking information
   - Primary Key: `bookingId` (UUID)
   - Foreign Keys: `loadId`, `bidId`, `transporterId`
   - Indexes: `loadId`, `transporterId`, `status`

## 🔥 Business Rules Implementation

### Rule 1: Capacity Validation
- ✅ Transporter can only bid if `trucksOffered ≤ availableTrucks` for that truck type
- ✅ When booking is confirmed, `allocatedTrucks` are deducted from transporter's `availableTrucks`
- ✅ When booking is cancelled, trucks are restored to available pool

### Rule 2: Load Status Transitions
- ✅ `POSTED → OPEN_FOR_BIDS` (when first bid received)
- ✅ `OPEN_FOR_BIDS → BOOKED` (when fully allocated)
- ✅ `BOOKED → CANCELLED` (not allowed)
- ✅ Cannot bid on `CANCELLED` or `BOOKED` loads
- ✅ Cannot cancel load that's already `BOOKED`

### Rule 3: Multi-Truck Allocation
- ✅ If `noOfTrucks > 1`, allow multiple bookings until fully allocated
- ✅ Track: `remainingTrucks = noOfTrucks - SUM(allocatedTrucks)`
- ✅ Load becomes `BOOKED` only when `remainingTrucks == 0`

### Rule 4: Concurrent Booking Prevention
- ✅ Uses optimistic locking (`@Version`) to prevent double-booking
- ✅ If two transporters accept simultaneously, first transaction wins
- ✅ Second transaction fails with `ConflictException` (HTTP 409)

### Rule 5: Best Bid Calculation
- ✅ Score formula: `(1 / proposedRate) * 0.7 + (rating / 5) * 0.3`
- ✅ Higher score = better bid
- ✅ Returns sorted list by score (descending)

## 📡 API Documentation

### Base URL
```
http://localhost:8080
```

### Load APIs

#### 1. Create Load
```http
POST /load
Content-Type: application/json

{
  "shipperId": "SHIPPER001",
  "loadingCity": "Mumbai",
  "unloadingCity": "Delhi",
  "loadingDate": "2024-02-15T10:00:00",
  "productType": "Electronics",
  "weight": 5000.0,
  "weightUnit": "KG",
  "truckType": "Container",
  "noOfTrucks": 3
}
```

**Response:** `201 Created`
```json
{
  "loadId": "uuid",
  "status": "POSTED",
  "datePosted": "2024-01-15T10:00:00",
  ...
}
```

#### 2. List Loads (with pagination)
```http
GET /load?shipperId=SHIPPER001&status=OPEN_FOR_BIDS&page=0&size=10
```

**Response:** `200 OK`
```json
{
  "content": [...],
  "totalElements": 50,
  "totalPages": 5,
  "number": 0,
  "size": 10
}
```

#### 3. Get Load by ID
```http
GET /load/{loadId}
```

**Response:** `200 OK`
```json
{
  "loadId": "uuid",
  "shipperId": "SHIPPER001",
  "status": "OPEN_FOR_BIDS",
  "remainingTrucks": 2,
  "activeBids": [...]
}
```

#### 4. Cancel Load
```http
PATCH /load/{loadId}/cancel
```

**Response:** `200 OK`

#### 5. Get Best Bids
```http
GET /load/{loadId}/best-bids
```

**Response:** `200 OK`
```json
[
  {
    "bidId": "uuid",
    "proposedRate": 50000.0,
    "transporterRating": 4.5,
    "score": 0.000014,
    ...
  },
  ...
]
```

### Transporter APIs

#### 1. Register Transporter
```http
POST /transporter
Content-Type: application/json

{
  "companyName": "ABC Transport",
  "rating": 4.5,
  "availableTrucks": {
    "Container": 10,
    "Flatbed": 5
  }
}
```

**Response:** `201 Created`

#### 2. Get Transporter Details
```http
GET /transporter/{transporterId}
```

**Response:** `200 OK`

#### 3. Update Available Trucks
```http
PUT /transporter/{transporterId}/trucks
Content-Type: application/json

{
  "availableTrucks": {
    "Container": 15,
    "Flatbed": 8
  }
}
```

**Response:** `200 OK`

### Bid APIs

#### 1. Submit Bid
```http
POST /bid
Content-Type: application/json

{
  "loadId": "uuid",
  "transporterId": "uuid",
  "proposedRate": 50000.0,
  "trucksOffered": 2
}
```

**Response:** `201 Created`

#### 2. Filter Bids
```http
GET /bid?loadId=uuid&transporterId=uuid&status=PENDING&page=0&size=10
```

**Response:** `200 OK`

#### 3. Get Bid Details
```http
GET /bid/{bidId}
```

**Response:** `200 OK`

#### 4. Reject Bid
```http
PATCH /bid/{bidId}/reject
```

**Response:** `200 OK`

### Booking APIs

#### 1. Accept Bid & Create Booking
```http
POST /booking
Content-Type: application/json

{
  "bidId": "uuid"
}
```

**Response:** `201 Created`
```json
{
  "bookingId": "uuid",
  "loadId": "uuid",
  "bidId": "uuid",
  "transporterId": "uuid",
  "allocatedTrucks": 2,
  "finalRate": 50000.0,
  "status": "CONFIRMED",
  "bookedAt": "2024-01-15T10:00:00"
}
```

#### 2. Get Booking Details
```http
GET /booking/{bookingId}
```

**Response:** `200 OK`

#### 3. Cancel Booking
```http
PATCH /booking/{bookingId}/cancel
```

**Response:** `200 OK`

## ⚠️ Error Handling

All exceptions are handled globally with appropriate HTTP status codes:

- `400 Bad Request`: Validation errors, invalid status transitions, insufficient capacity
- `404 Not Found`: Resource not found
- `409 Conflict`: Concurrent modification (optimistic locking failure), load already booked
- `500 Internal Server Error`: Unexpected errors

**Error Response Format:**
```json
{
  "status": 400,
  "message": "Error message",
  "timestamp": "2024-01-15T10:00:00"
}
```

## 🧪 Testing the APIs

### Example Flow

1. **Register a Transporter:**
```bash
curl -X POST http://localhost:8080/transporter \
  -H "Content-Type: application/json" \
  -d '{
    "companyName": "ABC Transport",
    "rating": 4.5,
    "availableTrucks": {"Container": 10}
  }'
```

2. **Create a Load:**
```bash
curl -X POST http://localhost:8080/load \
  -H "Content-Type: application/json" \
  -d '{
    "shipperId": "SHIPPER001",
    "loadingCity": "Mumbai",
    "unloadingCity": "Delhi",
    "loadingDate": "2024-02-15T10:00:00",
    "productType": "Electronics",
    "weight": 5000.0,
    "weightUnit": "KG",
    "truckType": "Container",
    "noOfTrucks": 3
  }'
```

3. **Submit a Bid:**
```bash
curl -X POST http://localhost:8080/bid \
  -H "Content-Type: application/json" \
  -d '{
    "loadId": "<loadId-from-step-2>",
    "transporterId": "<transporterId-from-step-1>",
    "proposedRate": 50000.0,
    "trucksOffered": 2
  }'
```

4. **Accept Bid (Create Booking):**
```bash
curl -X POST http://localhost:8080/booking \
  -H "Content-Type: application/json" \
  -d '{
    "bidId": "<bidId-from-step-3>"
  }'
```

## 📁 Project Structure

```
src/
├── main/
│   ├── java/com/cargopro/tms/
│   │   ├── controller/      # REST Controllers
│   │   ├── service/         # Business Logic
│   │   ├── repository/      # Data Access Layer
│   │   ├── entity/          # JPA Entities
│   │   ├── dto/             # Data Transfer Objects
│   │   ├── exception/       # Custom Exceptions & Handler
│   │   └── TmsApplication.java
│   └── resources/
│       └── application.properties
└── test/                    # Test files
```

## 🔒 Key Features

- ✅ Optimistic Locking for concurrent booking prevention
- ✅ Multi-truck allocation support
- ✅ Best bid scoring algorithm
- ✅ Comprehensive validation
- ✅ Global exception handling
- ✅ Pagination support
- ✅ Foreign key constraints with proper cascading
- ✅ Database indexes for performance

## 📝 Notes

- The application uses `spring.jpa.hibernate.ddl-auto=update` for automatic schema creation
- All timestamps are in `LocalDateTime` format
- UUIDs are used for all entity IDs
- The best bid score calculation prioritizes lower rates (70%) and higher ratings (30%)

## 🤝 Contributing

This is an assignment project. For production use, consider:
- Adding comprehensive unit and integration tests
- Implementing authentication and authorization
- Adding API rate limiting
- Setting up proper logging and monitoring
- Using environment-specific configurations

---

**Built with ❤️ using Spring Boot**



