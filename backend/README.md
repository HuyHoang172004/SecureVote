# SecureVote Backend — GĐ1

Tuyến triển khai API transport DEV bằng FastAPI theo [đặc tả API](../docs/API_SPEC.md). `TRANSPORT_OK` xác nhận echo khớp challenge của phiên demo.

## Phần việc đã làm

- **F1-07** — Thêm `GET /health`, cấu hình đường dẫn SQLite và schema ban đầu `001_dev_transport_sessions.sql`. Backend tạo bảng khi khởi động, giữ dữ liệu qua các lần chạy. SQLite là phương án dự phòng vì môi trường hiện tại chưa có PostgreSQL sẵn sàng.
- **F1-08** — `POST /api/v1/dev/transport/start` tạo UUID và challenge ngẫu nhiên 32 byte, lưu phiên `PENDING` và trả `201`. `POST /api/v1/dev/transport/complete` kiểm tra UUID, echo và SW `9000`, lưu echo và thời điểm hoàn tất, rồi trả `200 TRANSPORT_OK`. Cập nhật trong một giao dịch để mỗi phiên chỉ hoàn tất một lần.
- API trả `404` cho phiên không tồn tại, `409` cho yêu cầu hợp lệ gọi lại phiên đã hoàn tất và `422` cho dữ liệu sai hoặc echo không khớp.

## Cài đặt và chạy

Chạy PowerShell từ thư mục gốc `SecureVote`. Phiên bản đã kiểm tra gồm Python 3.12.9, FastAPI 0.141.1, Uvicorn 0.52.1 và SQLite 3.45.3.

```powershell
python -m venv backend/.venv
./backend/.venv/Scripts/python.exe -m pip install -r backend/requirements.txt
./backend/.venv/Scripts/python.exe -m uvicorn backend.main:app --host 127.0.0.1 --port 8000
```

Mặc định DB là `backend/transport.sqlite3`. Đặt biến môi trường `SECUREVOTE_DB_PATH` trước khi chạy để dùng tệp khác. [.env.example](.env.example) ghi giá trị mẫu. Đường dẫn tương đối tính từ thư mục chạy lệnh và thư mục cha của DB phải tồn tại. SQLite chờ khóa tối đa 5 giây.

Mở Swagger UI tại `http://127.0.0.1:8000/docs` hoặc gọi `curl.exe --max-time 5 http://127.0.0.1:8000/health`. Khi tích hợp Android, cấu hình URL Backend độc lập với URL Bridge. Chỉ dùng dữ liệu giả trong mạng lab.

## Kiểm thử và đối chiếu DB

Giữ Backend chạy, mở terminal khác tại thư mục gốc và chạy:

```powershell
python -m unittest discover -s tests -p "test_*.py" -v
python tests/integration/smoke.py --mode backend --backend-url http://127.0.0.1:8000
python -m sqlite3 backend/transport.sqlite3 "SELECT session_id, card_id_hex, applet_version, challenge_hex, echo_hex, status, created_at, completed_at FROM dev_transport_sessions ORDER BY created_at DESC LIMIT 10;"
```

Lệnh truy vấn dùng CLI SQLite đi kèm Python 3.12 trở lên. Tìm `session_id` cần đối chiếu trong kết quả. Một phiên hoàn tất có challenge và echo giống nhau, trạng thái `TRANSPORT_OK` và thời điểm hoàn tất UTC.

**Kết quả đã chạy ngày 04/12/2026.** Bộ kiểm thử nền đạt 11/11. Smoke test qua Uvicorn thật đạt F-T09–F-T11 với echo do test client gửi. Kiểm tra bổ sung xác nhận hai phiên sinh challenge khác nhau, hex chữ thường bị từ chối, hai yêu cầu hoàn tất đồng thời trả một `200` và một `409`, và bản ghi SQLite khớp payload đã gửi.

**Còn chờ F1-09 và F1-10.** Xác minh Android gọi API và chạy đủ ba lượt đầu cuối với Card Bridge/Applet trong Simulator. Các lượt đó cần đối chiếu với DB để nghiệm thu F-T15. Kiểm thử PostgreSQL còn chờ môi trường DB.
