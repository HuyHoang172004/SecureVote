# Khởi tạo và giao việc — Hoàng

## 1. Đưa bộ khung lên GitHub

Giải nén ZIP, mở terminal trong thư mục `SecureVote`. Tạo repository **Private** tên `SecureVote` trên GitHub, để trống (không khởi tạo README/license/gitignore). Dùng tài khoản có quyền. Chạy:

```powershell
git init -b main
git add .
git commit -m "chore: initialize SecureVote foundation and contracts"
git remote add origin https://github.com/<YOUR_ACCOUNT>/SecureVote.git
git push -u origin main
```

Thay `<YOUR_ACCOUNT>` bằng username/organization thực tế. Nếu repo đã tồn tại, clone repo đó và copy các file vào thư mục clone, kiểm tra xung đột trước khi commit; không force push. Nếu Git thiếu name/email, cấu hình danh tính Git của bạn. Không commit secret hoặc thông tin tài khoản.

## 2. Mời thành viên và giao nhiệm vụ

Mở repository Settings → Collaborators (hoặc quyền truy cập tương ứng organization), mời Hoàn, Hoàng Anh, Tuyến bằng GitHub username. Chờ họ chấp nhận. Gửi mỗi người file `docs/tasks/` tương ứng. Tạo Issues F1-01 đến F1-11 theo `docs/tasks/ISSUES.md` và assign thực tế. Không cần đợi mọi Issue tạo xong mới bắt đầu.

Mỗi thành viên clone, sau đó dùng branch riêng:

```powershell
git clone https://github.com/<YOUR_ACCOUNT>/SecureVote.git
cd SecureVote
git switch -c feat/card-foundation
```

Hoàn dùng `feat/card-foundation`; Hoàng Anh `feat/android-foundation`; Tuyến `feat/backend-foundation`; Hoàng `feat/integration-foundation`. Push branch bằng `git push -u origin <branch>`; mở PR, review theo hợp đồng, merge vào main. `main` ưu tiên trạng thái chạy được. Không tự sửa code module khác.

## 3. Việc cần làm trong ngày đầu

- [ ] Tạo repo private, push baseline, mời 3 thành viên.
- [ ] Bốn người đồng ý APDU/API/Bridge spec; mọi thay đổi ghi lại và review cùng module liên quan.
- [ ] Hoàn xác nhận JDK/SDK/Simulator và khả năng install/select; thử ECDSA sớm nếu có thể, chưa xây auth.
- [ ] Hoàng Anh xác nhận môi trường Android Emulator; Tuyến xác nhận DB, port và địa chỉ host.
- [ ] Chạy unit test nền và gửi test vector cho nhóm; thống nhất ca nghiệm thu và giờ tích hợp.

Không cần chờ hoàn thiện code Java Card/Android/Backend để giao việc. Các module do người phụ trách tự khởi tạo.
