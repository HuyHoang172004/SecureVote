# Nhiệm vụ GĐ1 — Tuyến

Module: `backend/` | Branch: `feat/backend-foundation` | Issue: F1-07,08,09,10

## Công việc

Khởi tạo FastAPI và DB, health, start/complete theo schema, sinh challenge ngẫu nhiên 32 byte, kiểm tra echo/SW/session, chống complete lặp, lưu dev_transport_sessions. Test HTTP 201/200/404/409/422; hướng dẫn chạy, DB query đối chiếu, .env.example; PostgreSQL ưu tiên, SQLite chỉ fallback ghi rõ.

Đọc `docs/tasks/ISSUES.md` để xem phụ thuộc, tiêu chí hoàn thành và lịch 03–05/12/2026.

## Prompt dùng với Codex/AI

Tôi là Tuyến, phụ trách backend/ trong SecureVote. Đọc AGENTS.md, docs/CORE.md, docs/SecureVote_ROADMAP.md mục 3, docs/APDU_SPEC.md, docs/API_SPEC.md, docs/TEST_PLAN.md và file này. Kiểm tra repository và môi trường trước; lập kế hoạch ngắn, sau đó triển khai từng nhiệm vụ GĐ1 được giao (F1-07,08,09,10). Chỉ sửa module thuộc phạm vi của tôi; không tự đổi AID/INS/API/schema. Chỉ dùng Java Card Simulator; không dùng NFC/thẻ thật. Chưa làm bảo mật nâng cao. Mock phải tách riêng và không báo thành công giả. Chạy test, cung cấp lệnh build/run, minh chứng, blocker và những phần chưa kiểm thử.
