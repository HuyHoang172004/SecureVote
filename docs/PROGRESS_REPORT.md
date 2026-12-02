# Báo cáo tiến độ — SecureVote Foundation

**Mốc dự kiến:** 05/12/2026. **Trạng thái:** mẫu điền; chưa có kết quả thực nghiệm của hệ thống.

## 1. Mục tiêu 3 ngày

Xây dựng Applet chạy trên Java Card Simulator, kết nối Android qua Card Bridge, giao tiếp FastAPI và ghi DB. Chưa triển khai xác thực bảo mật thật.

## 2. Tiến độ từng thành viên

| Thành viên | Việc đã xong | PR/commit/test | Blocker | Việc tiếp theo |
|---|---|---|---|---|
| Hoàng | | | | |
| Hoàn | | | | |
| Hoàng Anh | | | | |
| Tuyến | | | | |

## 3. Demo và minh chứng

- Giới thiệu đề tài và sơ đồ Android ↔ Bridge ↔ Simulator; Android ↔ Backend ↔ DB.
- Mở phiên, SELECT/version/ID, nhận challenge, ECHO, gửi Backend, hiển thị TRANSPORT_OK.
- Đối chiếu session ID, challenge và echo trong DB; thử tối thiểu 3 lượt khác nhau.
- Demo một lỗi: echo không khớp hoặc dịch vụ không kết nối.
- Nêu rõ phần nào là Applet thật, phần nào mock, test nào chưa chạy.

| Minh chứng | Đường dẫn/commit | Kết quả |
|---|---|---|
| Applet test và APDU trace | | NOT_RUN |
| Card Bridge + Backend smoke | | NOT_RUN |
| Android 3 lượt đầu cuối | | NOT_RUN |
| DB đối chiếu | | NOT_RUN |
| Demo lỗi | | NOT_RUN |

## 4. GĐ2 dự kiến

OwnerPIN, ECDSA và challenge–response, chống replay, nghiệp vụ election, credential thường một lần, mã hóa ballot, chống trùng và tally offline. Không trình bày echo như chữ ký số hoặc xác thực cử tri.

## 5. Báo nhanh mỗi ngày

Ngày / Thành viên / Task ID / Đã hoàn thành / Minh chứng / Đang làm / Blocker / Việc tiếp theo.
