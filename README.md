# Ride-Hailing Microservices Platform

Dự án backend mô phỏng nền tảng đặt xe theo thời gian thực, xây dựng theo kiến trúc microservices trong một Maven monorepo.

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.2.3-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-316192?logo=postgresql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-7-DC382D?logo=redis&logoColor=white)
![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3-FF6600?logo=rabbitmq&logoColor=white)

## Nội dung

- [Tính năng](#tính-năng)
- [Kiến trúc](#kiến-trúc)
- [Công nghệ](#công-nghệ)
- [Khởi chạy](#khởi-chạy)
- [Luồng kiểm thử](#luồng-kiểm-thử)
- [Danh sách API](#danh-sách-api)
- [Sự kiện RabbitMQ](#sự-kiện-rabbitmq)
- [Cấu trúc dự án](#cấu-trúc-dự-án)
- [Kiểm thử và tài liệu bổ sung](#kiểm-thử-và-tài-liệu-bổ-sung)
- [Lưu ý](#lưu-ý)

## Tính năng

- Đăng ký, đăng nhập, refresh JWT và phân quyền theo vai trò.
- Quản lý hồ sơ tài xế, trạng thái hoạt động và hồ sơ xe.
- Tính báo giá cước theo khoảng cách, loại dịch vụ và hệ số phụ thu.
- Cập nhật vị trí GPS tài xế và tìm tài xế gần khách bằng Redis GEO.
- Tạo chuyến, phát offer, chống đặt chuyến trùng bằng idempotency key và cập nhật trạng thái chuyến.
- Xử lý thanh toán, ví tài xế và bút toán thu nhập/hoa hồng.
- Giao tiếp bất đồng bộ giữa một số service qua RabbitMQ.
- Xác thực JWT tập trung tại API Gateway và chuyển thông tin người dùng đến service.

## Kiến trúc

```text
Khách hàng / Tài xế
        │
        ▼
API Gateway :8081
        │
        ├── User & Driver Service :8085 ── identity_db
        ├── Pricing Service       :8084 ── pricing_db
        ├── Location Service      :8083 ── Redis GEO
        ├── Trip Dispatch         :8086 ── trip_db
        └── Payment & Wallet      :8082 ── wallet_db
                                      └── RabbitMQ
```

### Các service

| Service | Port | Chức năng | Lưu trữ |
|---|---:|---|---|
| `api-gateway` | 8081 | Cổng vào duy nhất, routing, xác thực JWT và rate limit | Redis |
| `user-driver-service` | 8085 | Tài khoản, JWT, hồ sơ tài xế và trạng thái tài xế | PostgreSQL `identity_db` |
| `pricing-service` | 8084 | Báo giá cước và thời hạn hiệu lực của quote | PostgreSQL `pricing_db` |
| `location-service` | 8083 | Telemetry GPS, Redis GEO và WebSocket STOMP | Redis |
| `trip-dispatch-service` | 8086 | Tạo chuyến, matching, offer và vòng đời chuyến đi | PostgreSQL `trip_db` |
| `payment-wallet-service` | 8082 | Thanh toán, ví tài xế và ledger | PostgreSQL `wallet_db` |

### Vòng đời chuyến đi

```text
MATCHING
   ├── tài xế chấp nhận offer ──> ACCEPTED
   │                              ├──> PICKING_UP
   │                              │      └──> ARRIVED
   │                              │             └──> IN_TRIP
   │                              │                    └──> COMPLETED
   └── hủy chuyến ────────────────> CANCELLED
```

## Công nghệ

- Java 17
- Spring Boot 3.2.3
- Spring Cloud Gateway
- Spring Data JPA và PostgreSQL 16
- Spring Data Redis
- RabbitMQ 3
- Maven multi-module
- JUnit 5 và Testcontainers cho một số test tích hợp

## Khởi chạy

### Yêu cầu

- JDK 17
- Maven 3.9+
- Docker và Docker Compose

### 1. Khởi tạo PostgreSQL, Redis và RabbitMQ

Từ thư mục gốc:

```bash
docker compose up -d
```

Hoặc:

```bash
docker-compose up -d
```

Docker Compose khởi tạo PostgreSQL, Redis và RabbitMQ. Script `scripts/sql/init-all-databases.sql` tạo các database:

- `identity_db`
- `pricing_db`
- `trip_db`
- `wallet_db`

Kiểm tra RabbitMQ Management UI: <http://localhost:15672>  
Thông tin đăng nhập mặc định của RabbitMQ image: `guest` / `guest`.

### 2. Build toàn bộ monorepo

```bash
mvn clean install
```

Các module vẫn có thể build độc lập bằng Maven Wrapper nằm trong từng thư mục service.

### 3. Chạy service

Chạy mỗi service trong một terminal riêng, theo thứ tự gateway cuối cùng:

```bash
mvn -f apps/user-driver-service/pom.xml spring-boot:run
mvn -f apps/pricing-service/pom.xml spring-boot:run
mvn -f apps/location-service/pom.xml spring-boot:run
mvn -f apps/trip-dispatch-service/pom.xml spring-boot:run
mvn -f apps/payment-wallet-service/pom.xml spring-boot:run
mvn -f apps/api-gateway/pom.xml spring-boot:run
```

Gateway là điểm truy cập khuyến nghị:

```text
http://localhost:8081
```

Nếu RabbitMQ chưa sẵn sàng hoặc không cần test event, có thể tắt tính năng messaging bằng các property tương ứng:

```bash
-Dmessaging.rabbitmq.enabled=false
-Dtrip.messaging.rabbitmq.enabled=false
```

### 4. Nạp dữ liệu mẫu

Khởi tạo schema qua JPA khi service chạy lần đầu (`ddl-auto: update`). Các script SQL chi tiết nằm trong `scripts/sql/`.

Tài khoản mặc định:

| Vai trò | Email | Mật khẩu |
|---|---|---|
| CUSTOMER | `customer1@example.com` | `Password123!` |
| CUSTOMER | `customer2@example.com` | `Password123!` |
| DRIVER | `driver1@example.com` | `Password123!` |
| DRIVER | `driver2@example.com` | `Password123!` |
| ADMIN | `admin@example.com` | `Password123!` |

## Luồng kiểm thử

Base URL:

```text
http://localhost:8081
```

### Bước 1: Đăng nhập

```bash
curl -X POST http://localhost:8081/api/v1/auth/login ^
  -H "Content-Type: application/json" ^
  -d "{\"email\":\"customer1@example.com\",\"password\":\"Password123!\"}"
```

Đăng nhập tài xế bằng `driver1@example.com` để lấy token tài xế. Lưu `accessToken` của response và gửi dưới dạng:

```text
Authorization: Bearer <accessToken>
```

PowerShell có thể dùng `Invoke-RestMethod` thay cho cú pháp `curl ^ ...` bên trên.

### Bước 2: Bật trạng thái tài xế

```http
PUT /api/v1/drivers/me/status
Authorization: Bearer <driverToken>
Content-Type: application/json

{
  "status": "AVAILABLE"
}
```

### Bước 3: Tạo báo giá

```http
POST /api/v1/pricing/quote
Authorization: Bearer <customerToken>
Content-Type: application/json

{
  "serviceType": "BIKE",
  "pickupLatitude": 10.7769,
  "pickupLongitude": 106.7009,
  "dropoffLatitude": 10.7825,
  "dropoffLongitude": 106.6983
}
```

Lưu `id` trong response thành `quoteId`. Báo giá có hiệu lực trong 5 phút.

### Bước 4: Tạo chuyến

```http
POST /api/v1/trips
Authorization: Bearer <customerToken>
Idempotency-Key: trip-key-01
Content-Type: application/json

{
  "quoteId": "<quoteId>",
  "serviceType": "BIKE",
  "pickupLatitude": 10.7769,
  "pickupLongitude": 106.7009,
  "dropoffLatitude": 10.7825,
  "dropoffLongitude": 106.6983,
  "fareAmount": 25000,
  "paymentMethod": "CASH"
}
```

Chuyến mới có trạng thái `MATCHING`. Lưu `id` trả về thành `tripId`.

### Bước 5: Tài xế nhận offer

```http
GET /api/v1/trips/driver/offers/pending
Authorization: Bearer <driverToken>
```

Sau đó chấp nhận offer:

```http
POST /api/v1/trips/driver/offers/<offerId>/accept
Authorization: Bearer <driverToken>
```

### Bước 6: Cập nhật trạng thái chuyến

Gọi lần lượt bằng tài khoản tài xế:

```http
PUT /api/v1/trips/<tripId>/status
Authorization: Bearer <driverToken>
Content-Type: application/json

{
  "targetStatus": "PICKING_UP"
}
```

Các trạng thái tiếp theo: `ARRIVED`, `IN_TRIP`, `COMPLETED`.

### Bước 7: Thanh toán

```http
POST /api/v1/payments/process
Authorization: Bearer <customerToken>
Content-Type: application/json

{
  "tripId": "<tripId>"
}
```

Kiểm tra ví:

```http
GET /api/v1/wallets/balance
Authorization: Bearer <driverToken>

GET /api/v1/wallets/entries?tripId=<tripId>
Authorization: Bearer <driverToken>
```

Hai thư mục Postman có sẵn trong `postman/` để dùng làm collection kiểm thử.

## Danh sách API

| Nhóm | Endpoint chính |
|---|---|
| Auth | `POST /api/v1/auth/register`, `/login`, `/refresh` |
| Driver | `GET /api/v1/drivers/me`, `PUT /api/v1/drivers/me/status`, `GET /api/v1/drivers/available` |
| Pricing | `POST /api/v1/pricing/quote`, `GET /api/v1/pricing/{quoteId}` |
| Telemetry | `POST /api/v1/telemetry/location`, `GET /api/v1/telemetry/nearby`, `DELETE /api/v1/telemetry/location` |
| Trip | `POST /api/v1/trips`, `GET /api/v1/trips/{tripId}`, `PUT /api/v1/trips/{tripId}/status` |
| Offer | `GET /api/v1/trips/driver/offers/pending`, `POST /api/v1/trips/driver/offers/{offerId}/accept` |
| Payment | `POST /api/v1/payments/process`, `GET /api/v1/payments/trips/{tripId}` |
| Wallet | `GET /api/v1/wallets/balance`, `GET /api/v1/wallets/entries`, `GET /api/v1/wallets/history` |

Một số route còn được cung cấp dưới dạng endpoint alias để duy trì tương thích. API Gateway route `location-service` qua `/ws/telemetry/**` và các REST endpoint qua `/api/v1/telemetry/**`.

## Sự kiện RabbitMQ

Exchange: `ride-hailing.events`

| Routing key | Queue | Trạng thái |
|---|---|---|
| `trip.created` | `trip-created-events` | Được phát sau commit bởi trip dispatch |
| `trip.completed` | `trip-completed-events` | Sự kiện hoàn tất chuyến |
| `driver.status.changed` | `location-driver-status-events` | Cập nhật trạng thái tài xế ở location service |
| `driver.status.changed` | `trip-dispatch-driver-status-events` | Xử lý trạng thái offer ở trip dispatch |
| `driver.earning.posted` | `driver-earning-events` | Ghi notification thu nhập cho tài xế |
| `driver.telemetry.gps` | `driver-telemetry-events` | Phát telemetry vị trí |

Việc publish là bất đồng bộ và lỗi RabbitMQ không làm thất bại request hiện có. Cấu hình messaging có thể bật/tắt qua `application.yaml`.

## Cấu trúc dự án

```text
ride-hailing-monorepo/
├── apps/
│   ├── api-gateway/
│   ├── user-driver-service/
│   ├── pricing-service/
│   ├── location-service/
│   ├── trip-dispatch-service/
│   └── payment-wallet-service/
├── libs/
│   └── shared-core/
│       ├── common-contracts/
│       └── common-security/
├── scripts/
│   ├── sql/
│   └── simulation/
├── postman/
├── docker-compose.yml
├── pom.xml
├── TRACEABILITY.md
└── README.md
```

## Kiểm thử và tài liệu bổ sung

Chạy test của toàn monorepo:

```bash
mvn test
```

- `TRACEABILITY.md`: bảng đối chiếu yêu cầu và test case.
- `postman/`: collection API cho quy trình tạo chuyến và matching.
- `scripts/sql/`: script khởi tạo và migration database.
- `scripts/simulation/telemetry_sim.py`: mô phỏng gửi telemetry GPS.

## Lưu ý

- Đây là môi trường phát triển cục bộ; JWT secret, mật khẩu database và tài khoản mẫu không dùng cho production.
- Thanh toán payment adapter hiện là mock/sandbox, chưa tích hợp cổng thanh toán thật.
- Redis được dùng cho vị trí địa lý, cache và cơ chế liên quan đến gateway.
- PostgreSQL chạy ở `localhost:5432`, Redis ở `localhost:6379` và RabbitMQ ở `localhost:5672`.
- Giá trị `fareAmount` trong request tạo chuyến phải thống nhất với báo giá được sử dụng.
