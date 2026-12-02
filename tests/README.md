# Công cụ kiểm thử của Hoàng — GĐ1

Chạy từ thư mục gốc repo, Python 3.10 trở lên (chỉ standard library).

## 1. Có thể chạy ngay (không cần module của thành viên)

```powershell
python -m unittest discover -s tests -p "test_*.py" -v
```

Kiểm tra vector APDU, độ dài, mã hex/SW và luồng kiểm thử bằng test double. Kết quả này chỉ chứng minh bộ kiểm thử nền đúng, không chứng minh Simulator/Backend/Android chạy.

## 2. Khi Hoàn và Tuyến bàn giao dịch vụ

Khởi động Card Bridge và Backend theo README do họ cung cấp. Đóng phiên thẻ khác trước khi test; script giả định một phiên duy nhất, theo roadmap. Chỉ chạy trong môi trường DEV có dữ liệu giả vì script sẽ tạo các bản ghi transport thử nghiệm, gửi yêu cầu lỗi và thử gửi trùng.

```powershell
python tests/integration/smoke.py --mode bridge --bridge-url http://127.0.0.1:8081 --report tests/evidence/generated/bridge.json
python tests/integration/smoke.py --mode backend --backend-url http://127.0.0.1:8000 --report tests/evidence/generated/backend.json
python tests/integration/smoke.py --mode full --bridge-url http://127.0.0.1:8081 --backend-url http://127.0.0.1:8000 --rounds 3 --report tests/evidence/generated/full.json
```

Thay URL bằng địa chỉ thực tế nếu chạy khác máy. `10.0.2.2` chỉ dành cho Android Emulator mặc định gọi host, không dùng làm URL mặc định của Python trên host. Có thể thêm `--timeout 10` nếu cần. Không mở cổng dịch vụ ra Internet. Mã thoát `0` nếu tất cả ca tự động đã chọn đạt; `1` nếu không đạt. Report JSON chứa request/response DEV, session ID, challenge, echo và thời gian phản hồi; rà soát trước khi chia sẻ.

- `bridge`: kiểm tra trực tiếp APDU qua Bridge, chưa gọi Backend.
- `backend`: kiểm tra API độc lập bằng echo giả của test client, chưa gọi Applet.
- `full`: chạy cả hai nhóm kiểm tra và 3 vòng Bridge ↔ Python test client ↔ Backend, dùng challenge thực từ Backend và echo trả về Bridge. Python thay thế Android trong script này, **không phải demo Android end-to-end**.

Nếu F-T01–11 có lỗi, script không tiếp tục F-T12. Sửa nguyên nhân hoặc thống nhất lại đặc tả trước khi rerun; không bỏ test để có PASS. Script kiểm tra mã SW lỗi và HTTP theo roadmap; các mã success chưa chốt được chấp nhận 2xx.

## 3. Nghiệm thu thủ công bắt buộc

1. Hoàn cung cấp source/test và trace cho thấy Applet thật sự xử lý APDU trong Simulator.
2. Hoàng Anh chạy APK thật, cấu hình riêng URL Bridge/Backend, thực hiện 3 lượt, chụp màn hình `TRANSPORT_OK`; thử ngắt từng dịch vụ, xác minh app báo lỗi.
3. Tuyến truy vấn bảng `dev_transport_sessions` theo session ID; đối chiếu challenge, echo và trạng thái với từng lượt. Script không có quyền DB và không xác nhận lưu DB.
4. Hoàng ghi kết quả trong `docs/TEST_PLAN.md` và `docs/PROGRESS_REPORT.md`; chỉ tag release khi đáp ứng đầy đủ roadmap mục 3.6.

Không dùng script với môi trường bầu chọn thật hoặc dữ liệu nhạy cảm; không suy diễn PASS của HTTP thành chứng minh bảo mật.
