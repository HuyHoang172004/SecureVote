# API_SPEC — Foundation (DEV/DEMO)

Nguồn: Roadmap V2.1, mục 3.2.B–C. Bridge và Backend là hai dịch vụ riêng, base URL cấu hình độc lập.

## A. Card Bridge

Java Card Applet vẫn viết bằng Java Card API và thực thi trong Simulator (đề xuất jCardSim). Hoàn triển khai một tiến trình Java chạy cùng Simulator, giữ các instance thẻ ảo và chuyển APDU tới `transmitCommand`; Bridge không tự tạo dữ liệu echo hoặc chữ ký. Android dùng `CardTransport` → `SimulatorTransport`, không dùng `IsoDep` hay Reader Mode. Backend nghiệp vụ vẫn là FastAPI riêng.

| Method | Endpoint Bridge (đề xuất port 8081) | Xử lý |
|---|---|---|
| GET | `/health` | Kiểm tra Bridge đang chạy, Simulator sẵn sàng |
| POST | `/card-sessions` | Chọn `card_ref` demo, mở phiên mô phỏng; trả `card_session_id` |
| POST | `/card-sessions/{id}/apdu` | Nhận `command_hex`, chuyển byte lệnh tới Simulator và trả nguyên `response_hex` gồm SW |
| DELETE | `/card-sessions/{id}` | Kết thúc/reset phiên xác thực; không tự cấp lại PIN hoặc sinh lại khóa |

Ví dụ mở phiên: `{"card_ref":"demo-card-01"}` → `{"card_session_id":"<uuid>"}`. Gửi APDU GET_VERSION:

```json
{"command_hex":"8010000000"}
```

```json
{"response_hex":"0100009000"}
```

- GĐ1 chỉ cần một thẻ ảo, một phiên hoạt động tại một thời điểm. Giữ nguyên instance Applet giữa các APDU; không install lại mỗi request. SELECT được chuyển vào Simulator (hoặc API SELECT tương đương của Simulator, ghi rõ cách xử lý).
- Bridge validate hex/độ dài APDU; mã HTTP thể hiện lỗi transport (404 phiên không tồn tại, 409 phiên bận, 422 dữ liệu sai), SW thể hiện kết quả Applet. Android xử lý riêng hai loại lỗi.
- Base URL Bridge và Backend cấu hình độc lập. Android Emulator có thể dùng `10.0.2.2` để gọi máy host (Bridge `:8081`, Backend `:8000`); điện thoại thật dùng IP LAN của host. GĐ1 HTTP chỉ dùng debug/lab với dữ liệu giả, không công khai cổng; GĐ2+ bảo vệ Bridge bằng TLS, xác thực/phân quyền, phiên cô lập và không log APDU nhạy cảm. Máy chạy Simulator thuộc vùng tin cậy của demo; không tuyên bố khả năng bảo vệ khóa như thẻ vật lý.
- Tham khảo API Simulator: https://jcardsim.org/docs/quick-start-guide-simulator-api . Phiên bản và khả năng thuật toán cần test trước khi chốt.

## B. REST API Backend

Base URL: IP LAN của máy chạy Backend + port (ví dụ `http://192.168.x.x:8000`); không hard-code IP thật vào repository. HTTP chỉ cho debug build trong mạng lab tin cậy, không đưa endpoint DEV ra Internet. Bản phát hành bắt buộc HTTPS/TLS và không cho cleartext.

Tất cả trường hex viết liền, viết hoa, không khoảng trắng; validate độ dài và ký tự. `session_id` là UUID do Backend sinh. Các giá trị dưới đây chỉ minh họa.

| Method | Endpoint | Mục đích |
|---|---|---|
| GET | `/health` | Kiểm tra API sống |
| POST | `/api/v1/dev/transport/start` | Nhận ID/version, tạo session và challenge 32 byte |
| POST | `/api/v1/dev/transport/complete` | So sánh echo, lưu kết quả; không cấp auth session |
| GET (tùy chọn) | `/api/v1/dev/elections` | Danh sách election/candidate mẫu, không có dữ liệu cá nhân |

`POST /api/v1/dev/transport/start`:

```json
{"card_id_hex":"0102030405060708","applet_version":"1.0.0"}
```

Response HTTP 201:

```json
{"session_id":"550e8400-e29b-41d4-a716-446655440000","challenge_hex":"000102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F","status":"PENDING"}
```

Backend thực tế sinh ngẫu nhiên 32 byte cho mỗi session; vector cố định chỉ dùng test. `POST /api/v1/dev/transport/complete`:

```json
{"session_id":"550e8400-e29b-41d4-a716-446655440000","echo_hex":"000102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F","sw":"9000"}
```

Response HTTP 200:

```json
{"session_id":"550e8400-e29b-41d4-a716-446655440000","status":"TRANSPORT_OK"}
```

Lỗi: `404` session không tồn tại, `409` đã hoàn thành, `422` sai schema/hex/echo hoặc SW khác `9000`. Các mã lỗi trên là hợp đồng GĐ1. Backend lưu session, ID demo, version, challenge, echo, trạng thái và timestamp vào bảng `dev_transport_sessions`; PostgreSQL ưu tiên, SQLite tạm được nếu setup DB vướng và phải ghi rõ trong báo cáo. Không dùng bảng DEV để quản lý danh tính hoặc lá phiếu thật.

## Ghi chú triển khai

Các endpoint chưa quy định cụ thể HTTP success code có thể trả 2xx; script kiểm thử không ép mã cụ thể ngoài `start` (201) và `complete` (200). Thống nhất thêm cấu trúc body lỗi, health và close khi cần; không thay đổi payload đã chốt.
