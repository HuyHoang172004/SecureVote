# SecureVote — Foundation

Hệ thống bỏ phiếu điện tử bảo mật và bảo vệ quyền riêng tư trên Android sử dụng Java Card Simulator và xác thực đa yếu tố. Nguyên mẫu học thuật, không dùng thẻ vật lý/NFC hoặc cho bầu cử chính thức.

**Mốc hiện tại: GĐ1 (03–05/12/2026)** — trao đổi dữ liệu hai chiều, chưa xác thực bảo mật thật. Repo này là bộ khung bàn giao, chưa chứa Applet, Android hay Backend thực thi.

## Bắt đầu

1. Đọc `docs/CORE.md` và hai tài liệu V2.1 trong `docs/`.
2. Đọc `docs/APDU_SPEC.md`, `docs/API_SPEC.md` và `docs/TEST_PLAN.md` trước khi code.
3. Mỗi người đọc file nhiệm vụ trong `docs/tasks/` và làm việc trên branch riêng. `AGENTS.md` là hướng dẫn chung cho công cụ AI lập trình.
4. Chạy kiểm tra dữ liệu nền: `python -m unittest discover -s tests -p "test_*.py" -v` (Python 3.10+; không cần cài thư viện ngoài).
5. Khi có Card Bridge/Backend, chạy các lệnh trong `tests/README.md`. Sau đó xác minh Android và bản ghi DB theo checklist nghiệm thu.

## Kiến trúc Foundation

```mermaid
flowchart LR
    A[Android] <-->|HTTP JSON / APDU hex| R[Card Bridge Java]
    R <-->|APDU bytes| C[Applet trong Simulator]
    A <-->|REST JSON| B[FastAPI]
    B <--> D[(PostgreSQL)]
```

Android SELECT, đọc version/ID, lấy challenge 32 byte từ Backend, chuyển challenge vào Applet bằng ECHO_DEMO, gửi echo về Backend và hiển thị TRANSPORT_OK. Echo và ID demo chỉ kiểm chứng trao đổi dữ liệu, không chứng minh quyền sở hữu khóa.

## Trách nhiệm

| Thành viên | Thư mục | Branch đề xuất |
|---|---|---|
| Hoàng | `docs/`, `tests/`, `deployment/`, `tally-tool/` (GĐ2) | `feat/integration-foundation` |
| Hoàn | `card-applet/` (gồm Simulator/Bridge) | `feat/card-foundation` |
| Hoàng Anh | `android-app/` | `feat/android-foundation` |
| Tuyến | `backend/`, phối hợp `deployment/` | `feat/backend-foundation` |

## Tài liệu

- [CORE](docs/CORE.md): tóm tắt thiết kế sản phẩm.
- [Word V2.1](docs/SecureVote_He_thong_va_kien_truc_v2.1.docx): thiết kế gốc.
- [Roadmap V2.1](docs/SecureVote_ROADMAP.md): kế hoạch 3 giai đoạn, phân công và hợp đồng GĐ1 gốc.
- [APDU](docs/APDU_SPEC.md), [API + Bridge](docs/API_SPEC.md): đặc tả GĐ1 tách nguyên nội dung từ roadmap.
- [Security](docs/SECURITY.md), [Test plan](docs/TEST_PLAN.md), [Issues](docs/tasks/ISSUES.md), [GitHub setup](docs/GITHUB_SETUP.md).
- [Hướng dẫn chạy test](tests/README.md), [Mẫu báo cáo tiến độ](docs/PROGRESS_REPORT.md).

Không đổi hợp đồng giao tiếp mà không có review của các module liên quan. Chỉ dùng dữ liệu giả và mạng lab ở GĐ1. Không commit secret, PIN thật, khóa riêng hoặc token. Không mở dịch vụ DEV ra Internet.
