# Hướng dẫn cho AI coding agents

- Đọc `docs/CORE.md`, `docs/SecureVote_ROADMAP.md` (mục 3), `docs/APDU_SPEC.md`, `docs/API_SPEC.md`, `docs/TEST_PLAN.md` và file nhiệm vụ của người dùng trong `docs/tasks/` trước khi chỉnh mã.
- Hai tài liệu V2.1 là căn cứ thiết kế. CORE là tóm tắt; APDU/API_SPEC là phần trích roadmap. Nếu có mâu thuẫn, báo cho Hoàng và thống nhất trước khi sửa. Không tự thay đổi giao diện giữa module.
- Mốc hiện tại GĐ1, chỉ chạy transport; không triển khai ECDSA/OwnerPIN/Blind Signature/MFA/mã hóa ballot hoặc quản trị đầy đủ trừ khi nhóm quyết định chuyển giai đoạn.
- Chỉ dùng Java Card Simulator; Applet phải được thực thi trong Simulator. Card Bridge chỉ chuyển APDU thật đến Applet, không hard-code response. Mock Android phải tách riêng và ghi nhãn; không coi mock là demo tích hợp.
- Chỉ sửa module thuộc phạm vi người dùng; yêu cầu review nếu cần thay đổi dùng chung. Giữ tên INS, AID, JSON, SW, HTTP status, encoding theo spec.
- Chọn phiên bản JDK/SDK/Simulator và dependencies có khả năng chạy được, ghi rõ trong module README và kiểm thử; không khẳng định đã hỗ trợ ECDSA nếu chưa thử.
- Có README build/run, .env.example (nếu cần), test, xử lý lỗi và timeout; cấu hình URL thay vì hard-code IP. Không ghi PIN/secret vào log; DEV chỉ dùng mạng lab và dữ liệu giả.
- Không xóa tài liệu nền, không tuyên bố chức năng hoàn thành khi chưa có test. Báo rõ những gì đã chạy, chưa chạy, blocker, file thay đổi và bước tiếp theo.
