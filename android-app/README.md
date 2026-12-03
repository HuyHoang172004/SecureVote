# SecureVote Android — Giai đoạn 1 (Foundation)

Module Android (`android-app/`) phụ trách bởi **Hoàng Anh** (Issues: `F1-05`, `F1-06`, `F1-09`, `F1-10`).

Ứng dụng Kotlin + Jetpack Compose phục vụ kiểm thử luồng truyền dữ liệu đầu cuối GĐ1:
`Card Bridge (Java Card Simulator)` ↔ `Android` ↔ `FastAPI Backend`.

> **Lưu ý GĐ1:** Chỉ dùng **Java Card Simulator** qua Card Bridge HTTP; không dùng NFC/IsoDep/thẻ thật. `ECHO_DEMO` và `GET_DEMO_CARD_ID` chỉ chứng minh đường truyền byte, không phải xác thực bảo mật.

## Yêu cầu môi trường

- **JDK**: 17
- **Android SDK**: `compileSdk 35`, `minSdk 26`, `targetSdk 35`
- **Gradle**: 8.14.3 (đã kèm `gradlew` / `gradlew.bat`)
- Tạo `android-app/local.properties` (không commit vào Git) trỏ tới Android SDK:
  ```properties
  sdk.dir=C\:\\Users\\<USER>\\AppData\\Local\\Android\\Sdk
  ```

## Cấu trúc mã nguồn chính

- `app/src/main/java/com/securevote/app/transport/ApduProtocol.kt`: Đặc tả APDU GĐ1 (`SELECT`, `GET_VERSION`, `GET_DEMO_CARD_ID`, `ECHO_DEMO`), kiểm tra hex/độ dài và parse `Data || SW1 || SW2`.
- `app/src/main/java/com/securevote/app/transport/CardTransport.kt`: Interface giao tiếp thẻ.
- `app/src/main/java/com/securevote/app/transport/SimulatorTransport.kt`: Client HTTP gọi Card Bridge (`GET /health`, `POST /card-sessions`, `POST /card-sessions/{id}/apdu`, `DELETE /card-sessions/{id}`), tách biệt lỗi HTTP transport và lỗi SW Applet, có timeout (connect 5s, read/write 10s).
- `app/src/main/java/com/securevote/app/transport/mock/MockCardTransport.kt`: Mock cục bộ tách riêng để phát triển độc lập khi chưa có Bridge; gắn nhãn `MOCK LOCAL` rõ ràng và **không dùng thay thế demo Simulator thật**.
- `app/src/main/java/com/securevote/app/network/BackendApiClient.kt`: Client REST gọi FastAPI (`GET /health`, `POST /api/v1/dev/transport/start`, `POST /api/v1/dev/transport/complete`, `GET /api/v1/dev/elections`).
- `app/src/main/java/com/securevote/app/flow/FoundationTransportRunner.kt`: Điều phối luồng GĐ1 và luôn đóng phiên thẻ trong khối `finally`.
- `app/src/main/java/com/securevote/app/ui/MainViewModel.kt` & `MainActivity.kt`: Màn hình debug cấu hình động 2 Base URL, chuyển đổi Simulator/Mock, kiểm tra `/health`, chạy luồng GĐ1 và hiển thị nhật ký/lỗi.

## Lệnh build và chạy test

Tại thư mục `android-app/`:

```powershell
# Chạy unit tests
.\gradlew.bat testDebugUnitTest

# Build APK debug
.\gradlew.bat assembleDebug
```

APK debug được tạo tại:
`app/build/outputs/apk/debug/app-debug.apk`

Cài đặt lên thiết bị/Emulator:
```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Cấu hình URL khi chạy demo

- **Android Emulator**: mặc định `Bridge = http://10.0.2.2:8081`, `Backend = http://10.0.2.2:8000`.
- **Điện thoại thật (mạng LAN lab)**: nhập trực tiếp IP LAN của máy host (ví dụ `http://192.168.1.x:8081` và `http://192.168.1.x:8000`) ngay trên màn hình debug. Không hard-code IP thật vào mã nguồn.
- Bản `debug` cho phép cleartext HTTP trong mạng lab; bản `release` tắt `usesCleartextTraffic` theo `docs/API_SPEC.md`.
