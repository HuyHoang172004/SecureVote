# GitHub Issues — GĐ1

Các ID giữ nguyên roadmap mục 3.4. Tạo Issue trên GitHub và assign username thực tế.

| ID | Owner | Việc | Tiêu chí hoàn thành | Phụ thuộc |
|---|---|---|---|---|
| F1-01 | Hoàng | Repo + APDU/API/Bridge spec + fixtures | Hợp đồng được cả nhóm xác nhận | Không |
| F1-02 | Hoàng + Hoàn | Setup Simulator/JDK/SDK | Ghi phiên bản, install/select được; kiểm tra hỗ trợ ECDSA dự kiến | Không |
| F1-03 | Hoàn | Applet install/select/version | SELECT `9000`, version 3 byte | F1-01,02 |
| F1-04 | Hoàn | ID demo + ECHO | Vector khớp, sai INS/Lc bị từ chối | F1-03 |
| F1-05 | Hoàng Anh | Android skeleton + mock | Build APK; mock kết nối được | F1-01 |
| F1-06 | Hoàn + Hoàng Anh | Card Bridge + SimulatorTransport | Android đọc version/ID và echo qua Applet; xử lý SW/timeout | F1-04,05 |
| F1-07 | Tuyến | API/DB nền | `/health`, schema/migration, run guide | F1-01 |
| F1-08 | Tuyến | Start/complete | Test success/error, DB có bản ghi | F1-07 |
| F1-09 | Hoàng Anh + Tuyến | Android gọi API | App nhận challenge và gửi echo, nhận status | F1-05,08 |
| F1-10 | Cả nhóm; Hoàng điều phối | Tích hợp 3 thành phần | Applet trong Simulator → Android → Backend → TRANSPORT_OK và DB | F1-04,06,09 |
| F1-11 | Hoàng | Báo cáo tiến độ | Demo, kiến trúc, checklist, blocker và kế hoạch tiếp | F1-10 |

## Kế hoạch 3 ngày

| Thành viên | Ngày 1 — 03/12 | Ngày 2 — 04/12 | Ngày 3 — 05/12 |
|---|---|---|---|
| Hoàng | Tạo repo, phân quyền, chốt APDU/API/Bridge, fixtures và checklist; xác nhận JDK/SDK | Review PR; tích hợp từng cặp module, kiểm tra địa chỉ host/port, theo dõi blocker | Ghép end-to-end, test, chuẩn bị slide/ảnh/video, tổng hợp tiến độ |
| Hoàn | Cài SDK/JDK và Simulator; install/select Applet, GET_VERSION; tạo khung Card Bridge | ID demo, ECHO, SW, test vector; Bridge mở phiên/transmit/close, test curl | Hỗ trợ kết nối Android, sửa lỗi APDU/phiên; bàn giao Applet + Bridge, test và run guide |
| Hoàng Anh | Tạo Kotlin project, màn hình debug, CardTransport interface, mock và API client khung | SimulatorTransport, SELECT/version/ID/ECHO; parse SW, timeout; tích hợp Bridge | Ghép Android với Bridge + Backend, xử lý lỗi/mất kết nối, bàn giao APK debug và demo |
| Tuyến | Khởi tạo FastAPI, `/health`, DB, schema/DTO và `.env.example` | Hoàn thiện start/complete, validate, persist; OpenAPI/curl test | Hỗ trợ tích hợp app, kiểm tra DB và lỗi, bàn giao hướng dẫn chạy/API evidence |
