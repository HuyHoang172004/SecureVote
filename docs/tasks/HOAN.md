# Nhiệm vụ GĐ1 — Hoàn

Module: `card-applet/` | Branch: `feat/card-foundation` | Issue: F1-02,03,04,06,10

## Công việc

Chọn JDK/SDK/Simulator tương thích; khởi tạo Applet, install/register/select, GET_VERSION, GET_DEMO_CARD_ID, ECHO_DEMO và SW. Viết Card Bridge giữ instance/phiên, chuyển nguyên APDU tới Simulator, xử lý health/open/transmit/close. Test vector, sai CLA/INS/P1P2/Lc và AID. Bàn giao hướng dẫn chạy, test Applet/Bridge và trace; phối hợp Hoàng Anh.

Đọc `docs/tasks/ISSUES.md` để xem phụ thuộc, tiêu chí hoàn thành và lịch 03–05/12/2026.

## Prompt dùng với Codex/AI

Tôi là Hoàn, phụ trách card-applet/ trong SecureVote. Đọc AGENTS.md, docs/CORE.md, docs/SecureVote_ROADMAP.md mục 3, docs/APDU_SPEC.md, docs/API_SPEC.md, docs/TEST_PLAN.md và file này. Kiểm tra repository và môi trường trước; lập kế hoạch ngắn, sau đó triển khai từng nhiệm vụ GĐ1 được giao (F1-02,03,04,06,10). Chỉ sửa module thuộc phạm vi của tôi; không tự đổi AID/INS/API/schema. Chỉ dùng Java Card Simulator; không dùng NFC/thẻ thật. Chưa làm bảo mật nâng cao. Mock phải tách riêng và không báo thành công giả. Chạy test, cung cấp lệnh build/run, minh chứng, blocker và những phần chưa kiểm thử.
