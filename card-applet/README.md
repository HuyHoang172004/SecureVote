# Card Applet và Card Bridge — GĐ1 DEV/DEMO

Module của Hoàn cung cấp thẻ ảo cho Android. Card Bridge cài `SecureVoteApplet` một lần vào jCardSim với AID `F05356010002`. Mỗi APDU short hợp lệ, kể cả SELECT, được chuyển nguyên byte vào `Simulator.transmitCommand`. Applet xử lý version `1.0.0`, ID demo `0102030405060708` và ECHO 32 byte trong Simulator. Bridge trả nguyên phản hồi, gồm hai byte SW cuối, dưới dạng hex viết hoa. ECHO dùng bộ đệm tạm và chỉ kiểm tra truyền dữ liệu.

## Build và chạy

Cài JDK 21 và Gradle 8.13, cấu hình `JAVA_HOME` và thêm `gradle` vào PATH. Môi trường đã kiểm thử dùng Microsoft OpenJDK `21.0.12.1`, Gradle `8.13`, jCardSim `3.0.6.0` (Java Card Classic API `3.0.5` đi kèm) và Gson `2.11.0`. Gradle tải dependencies từ Maven Central ở lần build đầu. Module chạy trực tiếp các lớp Java Card trong Simulator. [jCardSim trên Maven Central](https://central.sonatype.com/artifact/com.klinec/jcardsim/3.0.6.0)

Chạy hai lệnh sau từ thư mục gốc repository bằng PowerShell.

```powershell
gradle -p card-applet clean test installDist
.\card-applet\build\install\securevote-card-bridge\bin\securevote-card-bridge.bat
```

Trên Linux/macOS, lệnh build tương tự và lệnh chạy là `./card-applet/build/install/securevote-card-bridge/bin/securevote-card-bridge`. Bridge mặc định lắng nghe `http://127.0.0.1:8081`. Có thể đặt biến môi trường `SECUREVOTE_BRIDGE_HOST` và `SECUREVOTE_BRIDGE_PORT` trước khi chạy. Xem [`.env.example`](.env.example) để lấy giá trị mẫu và đặt trực tiếp trong shell. Khi thử qua LAN, đặt bind address thành IP LAN của máy host và chỉ dùng HTTP trong mạng lab với dữ liệu giả.

## Hợp đồng và tích hợp

| HTTP | Đầu vào và kết quả |
| --- | --- |
| `GET /health` | `200` sau khi Bridge khởi tạo Simulator và cài Applet |
| `POST /card-sessions` | `{"card_ref":"demo-card-01"}` → `201` với `card_session_id` dạng UUID |
| `POST /card-sessions/{id}/apdu` | `{"command_hex":"…"}` → `200` với `response_hex`, kể cả khi SW báo lỗi |
| `DELETE /card-sessions/{id}` | `204`, reset lựa chọn Applet và giải phóng phiên |

Bridge hỗ trợ một phiên hoạt động. `404` báo phiên không tồn tại, `409` báo đã có phiên và `422` báo dữ liệu sai, gồm JSON lỗi, hex sai hoặc cấu trúc short APDU sai. APDU đúng cấu trúc nhưng sai độ dài nghiệp vụ được Applet xử lý và trả SW, ví dụ ECHO với Lc 31 trả `6700`. Bridge dùng timeout HTTP khoảng 10 giây cho mỗi chiều trên JDK đã kiểm thử, tùy chu kỳ timer của JDK. Nhật ký Bridge ghi CLA, INS, độ dài, SW và sự kiện cài Applet.

Trong Android debug, cấu hình hai base URL riêng cho Bridge và Backend. Với Android Emulator trên cùng máy, dùng `http://10.0.2.2:8081` cho Bridge và cổng Backend theo cấu hình của Tuyến. Mở phiên, gửi SELECT, đọc version/ID rồi gọi Backend lấy challenge. Gửi challenge qua ECHO, kiểm tra `SW=9000` trước khi gửi echo đến Backend, và đóng `card_session_id` trong `finally`. Đặt timeout ở client cho cả hai dịch vụ và hiển thị lỗi khi mất kết nối. Nếu client mất phản hồi mở phiên và gặp `409` mà chưa có UUID, khởi động lại Bridge DEV để giải phóng phiên.

Đoạn PowerShell sau gọi `/health`, SELECT và GET_VERSION từ máy host.

```powershell
$bridge = 'http://127.0.0.1:8081'
curl.exe --max-time 10 --noproxy 127.0.0.1 "$bridge/health"
$session = Invoke-RestMethod -Method Post -Uri "$bridge/card-sessions" `
    -ContentType 'application/json' -Body '{"card_ref":"demo-card-01"}'
$card = "$bridge/card-sessions/$($session.card_session_id)"
try {
    foreach ($command in @('00A4040006F0535601000200', '8010000000')) {
        Invoke-RestMethod -Method Post -Uri "$card/apdu" -ContentType 'application/json' `
            -Body (@{command_hex = $command} | ConvertTo-Json -Compress)
    }
} finally {
    Invoke-RestMethod -Method Delete -Uri $card | Out-Null
}
```

Kết quả SELECT là `9000` và GET_VERSION là `0100009000`.

## Kiểm thử và minh chứng

`gradle -p card-applet test` chạy test Applet trực tiếp trên Simulator, test HTTP với Bridge thật và phép thử tương thích ECDSA theo F1-02. Phép thử dùng một Applet riêng trong mã test để xác minh P-256, `ALG_ECDSA_SHA_256`, chữ ký hợp lệ và phát hiện thông điệp bị đổi. Các lệnh APDU của SecureVote GĐ1 dùng cho transport.

Khi Bridge đang chạy, mở terminal thứ hai để chạy F-T01–F-T08 với Python 3.10+.

```powershell
python tests/integration/smoke.py --mode bridge --bridge-url http://127.0.0.1:8081 --report card-applet/build/evidence/bridge.json
```

Xem báo cáo Gradle ở `build/reports/tests/test/index.html` trong module. Với F-T16, đối chiếu mã Applet, kết quả `SecureVoteAppletTest` và dòng `jCardSim transmitCommand` trong console Bridge. Để lưu trace, chuyển stdout và stderr của lệnh chạy Bridge vào tệp trong `card-applet/build/evidence/`. Lưu minh chứng cần giữ trước khi chạy `clean`.

Nghiệm thu phần Android của F1-06 và luồng chung F1-10 cần APK debug, FastAPI và DB. Đối chiếu session với Hoàng Anh và Tuyến, rồi bàn giao báo cáo và trace cho Hoàng theo [TEST_PLAN](../docs/TEST_PLAN.md) và [hướng dẫn kiểm thử](../tests/README.md).
