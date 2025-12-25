# HRMS Microservices Backend

Hệ thống quản lý nhân sự (HRMS) sử dụng kiến trúc microservices với Spring Boot.

## 📋 Mục lục

- [Yêu cầu hệ thống](#yêu-cầu-hệ-thống)
- [Cài đặt](#cài-đặt)
- [Khôi phục dữ liệu từ backup](#khôi-phục-dữ-liệu-từ-backup)
- [Chạy dự án](#chạy-dự-án)
- [Cấu trúc dự án](#cấu-trúc-dự-án)
- [Các service và ports](#các-service-và-ports)
- [Backup và Restore](#backup-và-restore)
- [Troubleshooting](#troubleshooting)

## 🔧 Yêu cầu hệ thống

- **Java**: JDK 17 hoặc cao hơn
- **Maven**: 3.8+ 
- **Docker Desktop**: Đã cài đặt và đang chạy
- **Docker Compose**: Version 3.8+
- **PowerShell**: 5.0+ (Windows)
- **RAM**: Tối thiểu 8GB (khuyến nghị 16GB)
- **Disk**: Tối thiểu 10GB trống

## 📦 Cài đặt

### 1. Clone repository

```bash
git clone <repository-url>
cd hrms-microservices
```

### 2. Cài đặt Docker containers

```powershell
# Khởi động tất cả Docker containers (PostgreSQL, Redis, RabbitMQ)
docker-compose up -d

# Kiểm tra containers đang chạy
docker ps
```

### 3. Build dự án

```powershell
# Build tất cả services
mvn clean install -DskipTests

# Hoặc build từng service
mvn clean install -pl <service-name> -am
```

## 🔄 Khôi phục dữ liệu từ backup

Nếu bạn có file backup, thực hiện các bước sau:

### Bước 1: Đảm bảo Docker containers đang chạy

```powershell
docker-compose up -d
```

### Bước 2: Restore từ backup

```powershell
# Restore từ thư mục backup
.\restore-backup.ps1 -BackupPath "D:\backups\hrms\2025-01-15_10-30-00"

# Hoặc restore từ file ZIP
.\restore-backup.ps1 -BackupPath "D:\backups\hrms\2025-01-15_10-30-00.zip"

# Restore với Force (ghi đè dữ liệu hiện có)
.\restore-backup.ps1 -BackupPath "D:\backups\hrms\2025-01-15_10-30-00" -Force
```

### Bước 3: Kiểm tra dữ liệu đã được restore

```powershell
# Kiểm tra kết nối database
docker exec hrms-postgres-auth psql -U hrms_user -d hrms_auth_db -c "SELECT COUNT(*) FROM users;"
```

## 🚀 Chạy dự án

### Cách 1: Chạy tự động (Khuyến nghị)

```powershell
# Chạy tất cả services trong các cửa sổ PowerShell riêng biệt
.\start-all-services.ps1

# Hoặc chạy tuần tự trong cùng một terminal
.\start-all-services.ps1 -Sequential
```

### Cách 2: Chạy thủ công từng service

Thứ tự khởi động (quan trọng):

1. **Service Discovery** (Eureka Server)
2. **Config Server** (nếu sử dụng)
3. **API Gateway**
4. **Các Microservices** (có thể chạy song song):
   - Auth Service
   - Employee Service
   - Department Service
   - Attendance Service
   - Leave Service
   - Payroll Service
   - Notification Service
   - Audit Service

```powershell
# Terminal 1: Service Discovery
cd service-discovery
mvn spring-boot:run

# Terminal 2: API Gateway
cd api-gateway
mvn spring-boot:run

# Terminal 3: Auth Service
cd services/auth-service
mvn spring-boot:run

# Terminal 4: Employee Service
cd services/employee-service
mvn spring-boot:run

# ... tiếp tục với các service khác
```

### Cách 3: Chạy bằng Maven từ root

```powershell
# Chạy tất cả services (sẽ mở nhiều terminal)
mvn spring-boot:run -pl service-discovery
mvn spring-boot:run -pl api-gateway
mvn spring-boot:run -pl services/auth-service
# ... các service khác
```

## 📁 Cấu trúc dự án

```
hrms-microservices/
├── api-gateway/              # API Gateway (Zuul/Spring Cloud Gateway)
├── service-discovery/        # Eureka Server
├── config-server/            # Config Server (optional)
├── services/
│   ├── auth-service/        # Xác thực và phân quyền
│   ├── employee-service/    # Quản lý nhân viên
│   ├── department-service/  # Quản lý phòng ban
│   ├── attendance-service/   # Chấm công
│   ├── leave-service/       # Nghỉ phép
│   ├── payroll-service/     # Tính lương
│   ├── notification-service/# Thông báo và email
│   └── audit-service/       # Audit log
├── docker-compose.yml       # Docker containers config
├── start-all-services.ps1   # Script khởi động services
├── backup-all.ps1          # Script backup dữ liệu
├── restore-backup.ps1       # Script restore dữ liệu
└── BACKUP_RESTORE.md       # Hướng dẫn backup/restore
```

## 🔌 Các service và ports

| Service | Port | Description |
|---------|------|-------------|
| Service Discovery (Eureka) | 8761 | Service registry |
| API Gateway | 8080 | API Gateway |
| Auth Service | 8081 | Authentication & Authorization |
| Employee Service | 8082 | Employee Management |
| Department Service | 8083 | Department Management |
| Attendance Service | 8084 | Attendance Management |
| Leave Service | 8085 | Leave Management |
| Payroll Service | 8086 | Payroll Management |
| Notification Service | 8087 | Notifications & Email |
| Audit Service | 8088 | Audit Logging |

### Database Ports

| Database | Port | Container Name |
|----------|------|----------------|
| Auth DB | 5441 | hrms-postgres-auth |
| Employee DB | 5433 | hrms-postgres-employee |
| Department DB | 5442 | hrms-postgres-department |
| Attendance DB | 5434 | hrms-postgres-attendance |
| Leave DB | 5435 | hrms-postgres-leave |
| Payroll DB | 5436 | hrms-postgres-payroll |
| Notification DB | 5439 | hrms-postgres-notification |
| Audit DB | 5440 | hrms-postgres-audit |

### Infrastructure

| Service | Port | Description |
|---------|------|-------------|
| Redis | 6379 | Cache layer |
| RabbitMQ | 5672 | Message queue (AMQP) |
| RabbitMQ Management | 15672 | RabbitMQ Web UI |

## 💾 Backup và Restore

### Backup dữ liệu

```powershell
# Backup cơ bản
.\backup-all.ps1

# Backup với custom thư mục
.\backup-all.ps1 -BackupBaseDir "E:\my-backups"

# Backup kèm Docker volumes
.\backup-all.ps1 -IncludeVolumes
```

Xem chi tiết trong [BACKUP_RESTORE.md](./BACKUP_RESTORE.md)

### Restore dữ liệu

```powershell
# Restore từ backup
.\restore-backup.ps1 -BackupPath "D:\backups\hrms\2025-01-15_10-30-00"
```

## 🔍 Kiểm tra hệ thống

### 1. Kiểm tra Docker containers

```powershell
# Xem tất cả containers
docker ps -a

# Xem logs của container
docker logs hrms-postgres-auth
docker logs hrms-redis
docker logs hrms-rabbitmq
```

### 2. Kiểm tra Service Discovery

Mở browser: http://localhost:8761

Bạn sẽ thấy danh sách các services đã đăng ký.

### 3. Kiểm tra API Gateway

```powershell
# Test API Gateway
curl http://localhost:8080/actuator/health
```

### 4. Kiểm tra Database

```powershell
# Kết nối vào database
docker exec -it hrms-postgres-auth psql -U hrms_user -d hrms_auth_db

# Hoặc từ host
psql -h localhost -p 5441 -U hrms_user -d hrms_auth_db
```

## 🐛 Troubleshooting

### Lỗi: Port already in use

**Giải pháp:**
```powershell
# Tìm process đang dùng port
netstat -ano | findstr :8080

# Kill process
taskkill /PID <pid> /F

# Hoặc đổi port trong application.yml
```

### Lỗi: Cannot connect to database

**Giải pháp:**
```powershell
# Kiểm tra container đang chạy
docker ps | findstr postgres

# Restart container
docker restart hrms-postgres-auth

# Kiểm tra logs
docker logs hrms-postgres-auth
```

### Lỗi: Service không đăng ký vào Eureka

**Giải pháp:**
1. Đảm bảo Service Discovery đang chạy trước
2. Kiểm tra `eureka.client.service-url.defaultZone` trong `application.yml`
3. Kiểm tra network connectivity giữa services

### Lỗi: Maven build failed

**Giải pháp:**
```powershell
# Clean và rebuild
mvn clean install -U

# Skip tests nếu test fail
mvn clean install -DskipTests
```

### Lỗi: Docker containers không start

**Giải pháp:**
```powershell
# Xem logs
docker-compose logs

# Restart tất cả
docker-compose down
docker-compose up -d

# Kiểm tra disk space
docker system df
```

## 📝 Environment Variables

Tạo file `.env` trong thư mục root (optional):

```env
DB_USERNAME=hrms_user
DB_PASSWORD=hrms_password
REDIS_PASSWORD=
RABBITMQ_USERNAME=guest
RABBITMQ_PASSWORD=guest
```

## 🔐 Default Credentials

- **PostgreSQL**: 
  - User: `hrms_user`
  - Password: `hrms_password`
  
- **RabbitMQ**:
  - User: `guest`
  - Password: `guest`
  - Management UI: http://localhost:15672

- **Redis**:
  - Password: (none by default)

## 📚 Tài liệu tham khảo

- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [Spring Cloud Documentation](https://spring.io/projects/spring-cloud)
- [Docker Documentation](https://docs.docker.com/)
- [PostgreSQL Documentation](https://www.postgresql.org/docs/)

## 📞 Hỗ trợ

Nếu gặp vấn đề, vui lòng:
1. Kiểm tra logs của service
2. Kiểm tra [Troubleshooting](#troubleshooting)
3. Xem [BACKUP_RESTORE.md](./BACKUP_RESTORE.md) cho vấn đề về backup/restore

## 📄 License

[Thêm thông tin license nếu có]

