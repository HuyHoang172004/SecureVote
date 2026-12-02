# Nhiệm vụ GĐ1 — Hoàng Anh

Module: `android-app/` | Branch: `feat/android-foundation` | Issue: F1-05,06,09,10

## Công việc

Khởi tạo Kotlin/Compose, màn hình debug, CardTransport và SimulatorTransport qua Bridge, mock tách riêng; API client Backend. SELECT/version/ID/ECHO, parse SW, timeout và finally đóng phiên. Hiển thị TRANSPORT_OK sau complete thật, lỗi khi dịch vụ hỏng. Bàn giao APK debug, hướng dẫn chạy và 3 lượt demo thật.

Đọc `docs/tasks/ISSUES.md` để xem phụ thuộc, tiêu chí hoàn thành và lịch 03–05/12/2026.

## Prompt dùng với Codex/AI

Tôi là Hoàng Anh, phụ trách android-app/ trong SecureVote. Đọc AGENTS.md, docs/CORE.md, docs/SecureVote_ROADMAP.md mục 3, docs/APDU_SPEC.md, docs/API_SPEC.md, docs/TEST_PLAN.md và file này. Kiểm tra repository và môi trường trước; lập kế hoạch ngắn, sau đó triển khai từng nhiệm vụ GĐ1 được giao (F1-05,06,09,10). Chỉ sửa module thuộc phạm vi của tôi; không tự đổi AID/INS/API/schema. Chỉ dùng Java Card Simulator; không dùng NFC/thẻ thật. Chưa làm bảo mật nâng cao. Mock phải tách riêng và không báo thành công giả. Chạy test, cung cấp lệnh build/run, minh chứng, blocker và những phần chưa kiểm thử.
