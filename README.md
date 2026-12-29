# Sổ — app quản lý chi tiêu

App Android ghi thu chi nhiều ví, làm cho người vừa đi làm công ty vừa chạy Grab.

## Nó giải quyết cái gì

Thu nhập đến từ nhiều nguồn và nằm ở nhiều chỗ: lương vào ngân hàng, tiền mặt khách
đưa nằm trong túi, thu nhập Grab nằm trong ví của Grab, chi tiêu thì khi tiền mặt khi
MoMo khi chuyển khoản. Sổ chi tiêu thường chỉ có một nguồn tiền nên không mô tả nổi.

App này coi mỗi chỗ chứa tiền là một **ví**, và mọi giao dịch đều thuộc một trong ba loại:

| Loại | Nghĩa | Có tính vào thu chi không |
|---|---|---|
| Thu | Tiền từ ngoài vào | Có |
| Chi | Tiền ra ngoài | Có |
| Chuyển ví | Tiền đổi chỗ giữa các ví của mình | **Không** |

Loại thứ ba là chỗ mà hầu hết sổ chi tiêu làm sai. Nạp ví tín dụng Grab, rút tiền ATM,
nạp MoMo — ba việc này trông như chi nhưng không phải, và nếu ghi nhầm thành chi thì
cuối tháng mọi con số đều sai.

## Bốn ví

- **Tiền mặt** — tiền trong túi
- **MoMo**
- **Ngân hàng**
- **Ví Grab** — gộp cả ví tín dụng lẫn ví tiền mặt bên app Grab

Số dư ví Grab trong sổ phải luôn bằng tổng hai ví bên app Grab. Lệch nghĩa là có thao
tác bị bỏ sót.

## Thu nhập Grab

Grab đã trừ chiết khấu trước khi hiện con số thu nhập ròng hàng ngày. Vì vậy:

- Ghi **thu** bằng đúng con số ròng mỗi ngày, một lần, lấy từ app Grab
- Nạp ví tín dụng là **chuyển ví**, không phải chi — chiết khấu đã nằm trong số ròng rồi

## Đọc thông báo

App dùng `NotificationListenerService` để đọc thông báo của những app mà người dùng tự
chọn, bóc ra số tiền, rồi đẩy vào **hộp chờ**. App không bao giờ tự ghi sổ: mọi khoản
đều chờ duyệt bằng một chạm.

Hai thông báo cùng số tiền, ngược chiều, khác ví, cách nhau dưới năm phút sẽ được
**khớp cặp** và gợi ý gộp thành một lần chuyển ví. Đây là trường hợp nạp MoMo từ ngân
hàng: điện thoại nhận hai thông báo cho cùng một việc.

Chỉ những app người dùng bật trong phần Cài đặt mới được xử lý. App không xin quyền đọc
danh sách ứng dụng; nó chỉ ghi nhận app nào từng bắn thông báo rồi để người dùng chọn.

## Dữ liệu

Một file JSON trong vùng riêng của app. Không có máy chủ, không gửi đi đâu. Có xuất CSV
và sao lưu, khôi phục bằng file.

## Build

Mỗi lần đẩy mã lên nhánh `main`, GitHub Actions tự build và đính kèm file APK. Vào tab
**Actions**, mở lần chạy mới nhất, tải `so-chi-tieu-apk` ở mục Artifacts.

Build tại máy:

```bash
./gradlew assembleDebug
```

File nằm ở `app/build/outputs/apk/debug/app-debug.apk`.

## Cài lên điện thoại

Đây là bản debug chưa ký bằng khoá phát hành, nên Android sẽ hỏi trước khi cài:

1. Chép file APK vào điện thoại
2. Mở file, Android hỏi có cho cài từ nguồn này không thì đồng ý
3. Mở app, vào Cài đặt, bật quyền đọc thông báo
4. Tắt tối ưu hoá pin cho app, không thì Android ngắt nền và thông báo bị lọt
