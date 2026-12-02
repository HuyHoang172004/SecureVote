# APDU_SPEC — Foundation (DEV/DEMO)

Nguồn: Roadmap V2.1, mục 3.2.A. Các giá trị dưới đây được giữ nguyên. Mục tiêu GĐ1 chỉ là truyền dữ liệu.

- AID Applet demo đề xuất: `F0 53 56 01 00 02` (6 byte, khác AID phát hành `F0 53 56 01 00 01`; xác nhận tránh trùng trong Simulator).
- CLA nghiệp vụ: `80`; P1/P2: `00 00`; dùng short APDU. Các INS `70`, `71` chỉ tồn tại trong bản DEV, không có trong applet phát hành. `GET_VERSION` giữ INS `10` cho cả hai bản.
- Response = `Data || SW1 || SW2`; Android tách hai byte cuối, chỉ xử lý Data nếu SW = `9000`.

| Lệnh | Command APDU (hex) | Response Data | Điều kiện |
|---|---|---|---|
| SELECT | `00 A4 04 00 06 F0 53 56 01 00 02 00` | Có thể rỗng hoặc FCI; SW `9000` | AID cài thực tế phải đúng |
| GET_VERSION | `80 10 00 00 00` | `01 00 00` (major, minor, build) | SELECT thành công |
| GET_DEMO_CARD_ID | `80 70 00 00 00` | 8 byte ID demo; ví dụ `0102030405060708` | Không dùng làm xác thực |
| ECHO_DEMO | `80 71 00 00 20 <32-byte challenge> 20` | Chính xác 32 byte đầu vào | Sai độ dài trả lỗi |

`0x20` ở Lc/Le ECHO là 32 theo hệ thập lục phân. Applet không cần ghi challenge vào bộ nhớ bền vững. Nếu SDK/Simulator yêu cầu điều chỉnh case APDU hoặc SELECT Le, cập nhật hợp đồng và test cả ba module.

**SW tối thiểu:** `9000` thành công; `6700` sai độ dài; `6A86` sai P1/P2; `6D00` INS không hỗ trợ; `6E00` CLA không hỗ trợ. AID sai do JCRE mô phỏng trả lỗi, Android hiển thị lỗi thay vì tiếp tục. Chú ý nhận đủ dữ liệu APDU theo API của Java Card, không mặc định một lần receive luôn đủ.

**Test vector cố định trước khi nối Backend:**

```text
challenge_hex = 000102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F
ECHO command  = 8071000020000102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F20
ECHO response = 000102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F9000
```

## Chuyển tiếp GĐ2

AID phát hành `F0 53 56 01 00 01`; loại bỏ INS DEV `70` và `71`. APDU xác thực, PIN và chữ ký số sẽ theo thiết kế Word V2.1 mục 6–7; chưa triển khai trong GĐ1.
