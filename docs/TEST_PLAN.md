# Test plan — GĐ1 Foundation

## Điều kiện chạy

Hoàn bàn giao Simulator + Card Bridge và hướng dẫn chạy; Tuyến bàn giao FastAPI/DB; Hoàng Anh bàn giao APK debug và cách cấu hình hai base URL. Python 3.10+ chạy công cụ kiểm thử của Hoàng, không cần dependencies ngoài. Dùng `tests/fixtures/apdu_vectors.json` để thống nhất vector. Không dùng dữ liệu thật.

## Test matrix

| ID | Mục tiêu | Mong đợi | Cách kiểm tra |
|---|---|---|---|
| F-T01 | Bridge health + mở phiên | HTTP 2xx, session ID | Script bridge/full |
| F-T02 | SELECT đúng AID | SW 9000 | Script bridge/full |
| F-T03 | GET_VERSION | 0100009000 | Script bridge/full |
| F-T04 | GET_DEMO_CARD_ID | 8 byte ID và SW 9000 | Script bridge/full |
| F-T05 | ECHO vector 32 byte | Echo giống input + 9000 | Script bridge/full |
| F-T06 | Sai INS/CLA/P1P2/độ dài | 6D00/6E00/6A86/6700 | Script bridge/full |
| F-T07 | SELECT AID sai | SW khác 9000 | Script bridge/full |
| F-T08 | Bridge hex sai / phiên không tồn tại / phiên bận | 422 / 404 / 409 | Script bridge/full |
| F-T09 | Backend health/start | 2xx/201, UUID, nonce 32 byte, PENDING | Script backend/full |
| F-T10 | Echo sai / SW sai / session không tồn tại | 422 / 422 / 404 | Script backend/full |
| F-T11 | Complete đúng / complete lặp | 200 TRANSPORT_OK / 409 | Script backend/full |
| F-T12 | Bridge–Backend 3 lần | Challenge khác nhau; mỗi lượt thành công | Script full, Python đóng vai Android |
| F-T13 | Android thực tế | Hiển thị version/ID/challenge/TRANSPORT_OK, 3 lần liên tiếp | Manual, APK + màn hình |
| F-T14 | Mất kết nối Bridge hoặc Backend | Android báo lỗi, không giả thành công | Manual, ngừng từng dịch vụ hoặc URL debug sai |
| F-T15 | DB persistence | Bản ghi dev_transport_sessions đúng session/challenge/echo/status | Manual, đối chiếu truy vấn của Tuyến với trace |
| F-T16 | Applet thực thi thật trong Simulator | Source, test Applet và trace Simulator/Bridge | Manual/review; HTTP response không tự chứng minh Applet thật |

Script `bridge`/`full` kiểm tra response APDU theo hợp đồng; không thể tự chứng minh nguồn tạo response, vì vậy F-T16 bắt buộc. Chế độ `backend` gửi echo từ test client để cô lập API; không phải test Applet. Chế độ `full` sử dụng Bridge thật và Backend thật theo URL nhưng **không chạy APK hoặc truy vấn DB**. Nếu script không kết nối được hoặc một ca sai, không báo PASS toàn hệ thống.

## Checklist báo cáo

- [ ] F1-01 hợp đồng được bốn thành viên xác nhận; README/run guide đầy đủ.
- [ ] F-T01–F-T12 đạt hoặc ghi chính xác ca lỗi và blocker.
- [ ] F-T13–F-T16 đã có minh chứng, không dùng mock thay Applet thật.
- [ ] 3 lượt Android đầu cuối thành công, challenge khác nhau, DB khớp.
- [ ] Demo thêm một trường hợp lỗi; ảnh/video và kết quả đã rà soát không chứa secret.
- [ ] Chỉ tag `v0.1-foundation` sau khi đạt tiêu chí gốc mục 3.6 roadmap.

## Mẫu ghi nhận

| Test ID | Ngày/commit | Kết quả (PASS/FAIL/NOT_RUN) | Evidence | Blocker |
|---|---|---|---|---|
| F-T01 | | NOT_RUN | | |

Các ca còn lại ghi tương tự. Mục tiêu nghiệm thu chứ không phải kết quả đã đo.
