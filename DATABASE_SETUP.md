# PostgreSQL Database Setup Guide

## Step 1: Install PostgreSQL (if not already installed)

### Windows:
1. Download PostgreSQL from: https://www.postgresql.org/download/windows/
2. Run the installer and follow the setup wizard
3. **Important**: Remember the password you set for the `postgres` superuser account
4. Default port is `5432` (keep this unless you change it)

### macOS:
```bash
# Using Homebrew
brew install postgresql@15
brew services start postgresql@15
```

### Linux (Ubuntu/Debian):
```bash
sudo apt update
sudo apt install postgresql postgresql-contrib
sudo systemctl start postgresql
sudo systemctl enable postgresql
```

## Step 2: Create the Database

### Option A: Using pgAdmin (GUI Tool)
1. Open pgAdmin (installed with PostgreSQL)
2. Connect to your PostgreSQL server
3. Right-click on "Databases" → "Create" → "Database"
4. Name: `tms_db`
5. Click "Save"

### Option B: Using Command Line (psql)

**Windows:**
```bash
# Open Command Prompt or PowerShell
# Navigate to PostgreSQL bin directory (usually C:\Program Files\PostgreSQL\15\bin)
# Or add PostgreSQL to your PATH

psql -U postgres
```

**macOS/Linux:**
```bash
sudo -u postgres psql
```

Then in the psql prompt:
```sql
CREATE DATABASE tms_db;
\q
```

### Option C: Using SQL Command Directly
```bash
# Windows (PowerShell)
& "C:\Program Files\PostgreSQL\15\bin\psql.exe" -U postgres -c "CREATE DATABASE tms_db;"

# macOS/Linux
sudo -u postgres createdb tms_db
```

## Step 3: Configure Application Properties

Update `src/main/resources/application.properties` with your PostgreSQL credentials:

```properties
# PostgreSQL Database Configuration
spring.datasource.url=jdbc:postgresql://localhost:5432/tms_db
spring.datasource.username=postgres          # Change if you use a different user
spring.datasource.password=your_password     # Change to your actual password
spring.datasource.driver-class-name=org.postgresql.Driver
```

**Important**: Replace `your_password` with the actual password you set during PostgreSQL installation.

## Step 4: Verify Database Connection

### Test Connection Using psql:
```bash
psql -U postgres -d tms_db
```

If successful, you'll see:
```
psql (15.x)
Type "help" for help.

tms_db=#
```

Type `\q` to exit.

### Test Connection Using Spring Boot:
1. Start your Spring Boot application:
   ```bash
   mvn spring-boot:run
   ```

2. Check the console logs. You should see:
   ```
   HikariPool-1 - Starting...
   HikariPool-1 - Start completed.
   ```

3. If you see connection errors, check:
   - PostgreSQL service is running
   - Database name is correct (`tms_db`)
   - Username and password are correct
   - Port is correct (default: 5432)

## Step 5: Verify Tables Are Created

After running the application, check if tables were created:

```bash
psql -U postgres -d tms_db
```

Then run:
```sql
\dt
```

You should see tables:
- `loads`
- `transporters`
- `transporter_trucks`
- `bids`
- `bookings`

## Troubleshooting

### Error: "password authentication failed"
- **Solution**: Check your password in `application.properties`
- Reset password: `ALTER USER postgres PASSWORD 'newpassword';`

### Error: "database does not exist"
- **Solution**: Create the database using Step 2

### Error: "Connection refused"
- **Solution**: 
  - Check if PostgreSQL service is running
  - Windows: Services → PostgreSQL → Start
  - macOS: `brew services start postgresql@15`
  - Linux: `sudo systemctl start postgresql`

### Error: "port 5432 is already in use"
- **Solution**: Either stop the conflicting service or change PostgreSQL port

### Change PostgreSQL Port (if needed)
1. Edit PostgreSQL config file: `postgresql.conf`
   - Windows: `C:\Program Files\PostgreSQL\15\data\postgresql.conf`
   - macOS/Linux: `/usr/local/var/postgres/postgresql.conf` or `/etc/postgresql/15/main/postgresql.conf`
2. Change `port = 5432` to your desired port
3. Restart PostgreSQL service
4. Update `application.properties` with new port

## Quick Setup Script (Linux/macOS)

```bash
#!/bin/bash
# Create database and user (optional)
sudo -u postgres psql << EOF
CREATE DATABASE tms_db;
-- Optional: Create a dedicated user
CREATE USER tms_user WITH PASSWORD 'your_password';
GRANT ALL PRIVILEGES ON DATABASE tms_db TO tms_user;
\q
EOF
```

## Security Best Practices (For Production)

1. **Don't use `postgres` superuser** - Create a dedicated user:
   ```sql
   CREATE USER tms_user WITH PASSWORD 'strong_password';
   GRANT ALL PRIVILEGES ON DATABASE tms_db TO tms_user;
   ```

2. **Use environment variables** instead of hardcoding passwords:
   ```properties
   spring.datasource.password=${DB_PASSWORD}
   ```

3. **Use connection pooling** (already configured with HikariCP)

---

**Need Help?** Check PostgreSQL logs:
- Windows: `C:\Program Files\PostgreSQL\15\data\log\`
- macOS/Linux: Check system logs or PostgreSQL log directory



