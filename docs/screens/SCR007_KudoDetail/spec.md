---
status: implemented
authored_by: takumi
fcode: F005
created: 2026-12-11
lang: vi
---

# SCR007_KudoDetail — Screen Spec

**Screen**: SCR007_KudoDetail: Chi tiết Kudo — Sun*Kudos_View kudo (Figma "[iOS] Sun*Kudos_View kudo" 6885:10128 và biến thể "[iOS] Sun*Kudos_View kudo ẩn danh" 6885:10194, 375×924; MoMorph [iOS] Sun*Kudos_Kudo detail, màn IzYIL5Q1mp, fileKey 9ypp4enmFmdK3YAFJLIu6C, không có ảnh, hạng mục spec hay test case; hai khung được đọc qua plugin Figma và lưu ở `momorph/view-kudo-6885-10128.png`, `momorph/view-kudo-anonymous-6885-10194.png`)
**Feature**: F005_KudosBoard
**Type**: composite
**Route**: không có nav route (app không dùng thư viện điều hướng); là màn con của tab Kudos trong vỏ đã đăng nhập, bật bằng một cờ trạng thái của vỏ mang id Kudos (mã ROUTE### TBD (draft))
**Generated**: 2026-12-11

## 1. Overview

**Purpose:** Sunner đã đăng nhập dùng màn này để đọc trọn một Kudos (người gửi, người nhận, thời gian, tiêu đề, nội dung đầy đủ, mọi hashtag), xem ảnh đính kèm (tối đa 5, mở được toàn màn hình), thả tim và chép link; mở từ thân thẻ hoặc nút "Xem chi tiết" trên Highlight, khối ALL KUDOS của tab Kudos và màn All Kudos. Người gửi ẩn danh được hiện dưới dạng ẩn danh.
**Actors:** Sunner
**Entry Conditions:** Đã đăng nhập, đang ở tab Kudos hoặc màn All Kudos và bấm thân thẻ hoặc "Xem chi tiết" của một thẻ. Mỗi lần mở đều đọc lại Kudos và ảnh theo id từ máy chủ.
**Exit Conditions:** Bấm nút back trên thanh trên hoặc Back hệ thống để về nơi đã mở (tab Kudos hoặc All Kudos) đúng vị trí cũ; bấm lại tab Kudos để về tab Kudos; bấm tab khác để sang tab đó; phiên bị máy chủ từ chối thì hộp thoại phiên hết hạn của F001 hiện và về Login sau khi bấm OK.

Quyền sở hữu: F005_KudosBoard sở hữu nội dung màn (thẻ chi tiết, dải ảnh, trình xem ảnh, trạng thái tải, lỗi và không tìm thấy, thanh trên), trừ nút tim và luật tim (F006_KudosHeart), hành vi màn con (mở, back, Back hệ thống, bấm lại tab Kudos, ẩn header của vỏ), thanh tab dưới, chỗ hiện toast chung và kiểm tra phiên (F001_SunnerAuthentication), chuỗi VN/EN/JA (F002_DisplayLanguage), kiểu spinner, popup lỗi và gợi ý tải lại (F003_HomeEventOverview).

## 2. Screen Layout

### Layout Sketch

Màn dọc, nền hình key-visual trải phía sau. Thanh trên (R1: thanh trạng thái hệ thống, nút back bên trái, tiêu đề "Kudo" ở giữa) ghim ở trên và không cuộn; một thẻ Kudo (R2) nằm dưới thanh trên, cuộn khi nội dung dài và kéo xuống để làm mới; thanh tab dưới của vỏ (R3) cố định ở đáy, Kudos đang chọn. Header chung của vỏ (ngôn ngữ, tìm kiếm, chuông) không hiện. Popup lỗi (R4), toast (R5) và trình xem ảnh toàn màn hình (R6, phủ cả R1 và R3) nổi tạm.

```
┌─────────────────────────────────────────┐
│ R1: Thanh trên (ghim)                   │
│   ◀ back              Kudo              │
├─────────────────────────────────────────┤
│ R2: Thẻ Kudo (cuộn)                     │
│  ┌───────────────────────────────────┐  │
│  │ người gửi ──▶ người nhận          │  │
│  │ ───────────────────────────────── │  │
│  │ thời gian                         │  │
│  │ TIÊU ĐỀ (giữa, đậm, chữ hoa)      │  │
│  │ ┌ nội dung đầy đủ ──────────────┐ │  │
│  │ └───────────────────────────────┘ │  │
│  │ [ảnh][ảnh][ảnh][ảnh][ảnh]  0..5   │  │
│  │ #hashtag #hashtag ... (đủ)        │  │
│  │ 10 ♥                  Copy Link ⧉ │  │
│  └───────────────────────────────────┘  │
├─────────────────────────────────────────┤
│ R3: Thanh tab dưới (fixed)  Kudos ●     │
└─────────────────────────────────────────┘
 nền key-visual phía sau · R4 popup lỗi · R5 toast · R6 trình xem ảnh: nổi tạm
```

Biến thể ẩn danh chỉ khác khối người gửi: biểu tượng ẩn danh làm ảnh đại diện, tên ẩn danh ở dòng tên, "Người gửi ẩn danh" ở dòng thứ hai thay cho mã phòng ban, sao và chip danh hiệu.

### Layout Regions

| Region ID | Name | Position | Scrollable | Key Components |
|-----------|------|----------|------------|----------------|
| R1 | Thanh trên (nút back, "Kudo") | fixed-top | no | TBD (draft) |
| R2 | Thẻ Kudo: người gửi, người nhận, thời gian, tiêu đề, nội dung, dải ảnh, hashtag, hàng thao tác | static | yes | TBD (draft) |
| R3 | Thanh tab dưới | fixed-bottom | no | TBD (draft) |
| R4 | Popup lỗi tải | floating | no | TBD (draft) |
| R5 | Toast | floating | no | TBD (draft) |
| R6 | Trình xem ảnh toàn màn hình | floating | no | TBD (draft) |

Phần cuộn chỉ là R2; R1 đứng yên. Thiết kế liệt kê theo thứ tự: thanh trên, nền, thẻ (người gửi, mũi tên, người nhận, đường kẻ, thời gian, tiêu đề, nội dung, dải ảnh, hashtag, hàng thao tác), thanh tab dưới.

## 3. UI Elements

| ID | Element | Type | Required | Default | Visibility | Action | Source | Format | Empty Behavior | Cross-ref |
|----|---------|------|----------|---------|------------|--------|--------|--------|-----------------|-----------|
| E01 | Nút back ở thanh trên | button | — | Enabled | Always | Về nơi đã mở | static | — | — | N/A |
| E02 | Tiêu đề thanh trên "Kudo" (luôn tiếng Anh ở cả ba ngôn ngữ) | display field | — | Hiện | Always | — | static | — | — | N/A |
| E03 | Nền hình key-visual | image | — | Hiện | Always | — | static | trang trí | — | N/A |
| E04 | Người gửi (Kudos thường): chữ cái đầu, tên, mã phòng ban, sao, chip danh hiệu | display field | — | Dữ liệu của Kudos | Conditional | Bấm hiện "Sắp ra mắt" | API field | tên cắt gọn một dòng; 0 sao thì ẩn sao; không có danh hiệu thì ẩn chip | hidden | binding: `kudos_feed.sender_name`, `sender_department`, `sender_title_badge`, `sender_kudos_received` |
| E05 | Người gửi (Kudos ẩn danh): biểu tượng ẩn danh, tên ẩn danh, "Người gửi ẩn danh" | display field | — | Dữ liệu của Kudos | Conditional | Bấm hiện "Sắp ra mắt" | API field | tên ẩn danh cắt gọn một dòng; không mã phòng ban, sao, chip | hidden | binding: `kudos_feed.is_anonymous`, `anonymous_name` |
| E06 | Mũi tên gửi giữa người gửi và người nhận | image | — | Hiện | Conditional | — | static | trang trí | — | N/A |
| E07 | Người nhận: chữ cái đầu, tên, mã phòng ban, sao, chip danh hiệu | display field | — | Dữ liệu của Kudos | Conditional | Bấm hiện "Sắp ra mắt" | API field | như E04 | hidden | binding: `kudos_feed.receiver_name`, `receiver_department`, `receiver_title_badge`, `receiver_kudos_received` |
| E08 | Thời gian | display field | — | Dữ liệu của Kudos | Conditional | — | API field | "HH:mm - MM/DD/YYYY" giờ máy | hidden | binding: `kudos_feed.created_at` |
| E09 | Tiêu đề Kudo (giữa, đậm, chữ hoa) | display field | — | Dữ liệu của Kudos | Conditional | — | API field | raw | hidden (không tiêu đề) | binding: `kudos_feed.title` |
| E10 | Nội dung đầy đủ (không cắt dòng) | display field | — | Dữ liệu của Kudos | Conditional | Bấm liên kết (chỉ địa chỉ http hoặc https) mở địa chỉ ở trình duyệt ngoài; nhắc tên không bấm được (chưa có màn Hồ sơ) | API field | Markdown dựng thành chữ có định dạng: đậm, nghiêng, gạch ngang, danh sách số theo số đã gõ, trích dẫn thụt lề kèm thanh nhấn trái, liên kết gạch chân màu nhấn, nhắc tên "@Tên" màu nhấn; không lộ ký tự đánh dấu; nhiều dòng; Kudos cũ chữ thuần hiện y như trước (F007) | hidden | binding: `kudos_feed.content` |
| E11 | Dải ảnh, 0..5 ô theo thứ tự `position` | list | — | Ảnh của Kudos | Conditional | — | API field | các ô cùng cỡ cạnh nhau | hidden (0 ảnh, không chừa khoảng trống) | binding: `kudos_images.storage_path`, `position` |
| E12 | Ô ảnh (một ảnh; xám khi đang tải hoặc lỗi) | button | — | Enabled | Conditional | Mở trình xem E21 ở ảnh đó | API field | ảnh tải qua Storage; ô xám khi chưa có | ô xám | binding: Storage `kudos-images` |
| E13 | Hàng hashtag, mọi hashtag, không cắt dòng | list | — | Hashtag của Kudos | Conditional | Bấm hashtag hiện "Sắp ra mắt", không lọc | API field | "#tên", màu đỏ của thiết kế | hidden (không hashtag) | binding: `kudos_feed.hashtags` |
| E14 | Số tim và nút tim (F006 sở hữu hành vi) | button | — | Số người đã tim | Conditional | Thả hoặc bỏ tim; đổi ngay ở tab Kudos và All Kudos | API field | số nguyên | 0 | binding: `kudos_feed.hearts_count`, `hearted_by_me`, `sent_by_me` |
| E15 | Copy Link | button | — | Enabled | Conditional | Chép link, hiện toast E23 | computed | — | — | N/A |
| E16 | Spinner tải (vùng nội dung) | display field | — | Ẩn | Conditional | — | computed | — | hidden | N/A |
| E17 | Câu không tìm thấy | message | — | Ẩn | Conditional | — | static | raw | hidden | N/A |
| E18 | Gợi ý "Kéo xuống để tải lại" (vùng nội dung khi lỗi và đã đóng popup) | message | — | Ẩn | Conditional | — | static | raw, nhỏ | hidden | N/A |
| E19 | Popup lỗi tải "Không tải được dữ liệu. Vui lòng thử lại." kèm "Đóng" và "Thử lại" | message | — | Ẩn | Conditional | Đóng tắt popup; Thử lại tải lại | static | raw | hidden | N/A |
| E20 | Chỉ báo kéo để làm mới | display field | — | Ẩn | Conditional | — | computed | — | hidden | N/A |
| E21 | Trình xem ảnh toàn màn hình: lớp phủ tối, ảnh vừa khít không cắt | image | — | Ẩn | Conditional | Bấm vùng ngoài ảnh để đóng | API field | ảnh tải qua Storage; khung xám khi lỗi | hidden | binding: Storage `kudos-images` |
| E22 | Nút đóng của trình xem ảnh | button | — | Enabled | Conditional | Đóng trình xem | static | — | hidden | N/A |
| E23 | Toast ("Link copied — ready to share!", "Sắp ra mắt" và lỗi tim của F006) | message | — | Ẩn | Conditional | — | static | raw | hidden | N/A |
| E24 | Thanh tab dưới (SAA 2025, Awards, Kudos, Profile; Kudos đang chọn) | region label | — | Hiện | Always | Chuyển tab; bấm lại Kudos thì về tab Kudos | static | — | — | N/A |

Không có nút "Xem chi tiết" trên màn này: Figma vẫn vẽ nút nhưng người dùng đã chốt ẩn (D032), nên đây là lệch thiết kế có chủ đích. Ảnh đại diện luôn là chữ cái đầu (E04, E07) thay cho ảnh người thật trong Figma, và biểu tượng ẩn danh cho E05. Tên, mã phòng ban, chip danh hiệu, tên ẩn danh và hashtag là nội dung seed nên giữ nguyên văn. Nút tim E14 và luật tim do F006 sở hữu.

### Chuỗi mới của màn (do F002 sở hữu; EN và JA là bản agent soạn, chờ người bản ngữ duyệt)

| Khoá | VN | EN | JA | Ghi chú |
|--------------|----|----|----|---------|
| `kudo_detail_title` | Kudo | Kudo | Kudo | E02, luôn tiếng Anh ở cả ba ngôn ngữ như "All Kudos" |
| `kudos_anonymous_sender` | Người gửi ẩn danh | Anonymous sender | 匿名の送信者 | E05 (dòng thứ hai), cũng là nhãn đọc của biểu tượng ẩn danh; dùng cả ở thẻ trong danh sách |
| `kudo_detail_not_found` | Kudos này không còn tồn tại. | This Kudos no longer exists. | このKudosはもう存在しません。 | E17, đã chốt (D041) |
| `a11y_kudo_image` | Ảnh %1$d trên %2$d của Kudos | Image %1$d of %2$d of this Kudos | Kudosの画像 %1$d/%2$d | nhãn đọc của E12 |
| `a11y_kudo_image_viewer` | Ảnh %1$d trên %2$d, xem toàn màn hình | Image %1$d of %2$d, full screen | 画像 %1$d/%2$d、全画面表示 | nhãn đọc của E21 |
| `a11y_kudo_image_viewer_close` | Đóng ảnh | Close image | 画像を閉じる | nhãn đọc của E22 |

Dùng lại chuỗi có sẵn: nhãn đọc nút back E01 là `a11y_all_kudos_back` ("Quay lại"); lỗi tải E19 là chuỗi lỗi tải và hai nút Đóng, Thử lại của `LoadErrorDialog`; gợi ý E18 là gợi ý "Kéo xuống để tải lại"; Copy Link E15, toast E23, nhãn đọc tim E14 và nhãn đọc Copy Link, sao của thẻ danh sách.

## 4. User Actions

### Available Actions

| Action | Element | Trigger | Condition | Result on this screen | Source |
|--------|---------|---------|-----------|------------------------|--------|
| Cuộn thẻ | R2 | vuốt dọc | Nội dung dài hơn màn | Thẻ cuộn; thanh trên đứng yên | TBD (draft) |
| Kéo để làm mới | E20 | kéo xuống ở đầu thẻ | Ở mọi trạng thái (D040); đang tải thì tải lại từ đầu | Đọc lại Kudos và ảnh theo id; thẻ đang hiện (đã tải xong) vẫn hiện trong lúc tải; xong thì thay. Từ trạng thái lỗi (kể cả làm mới lỗi còn thẻ cũ), không tìm thấy hoặc gợi ý tải lại thì thẻ cũ bỏ và E16 hiện | TBD (draft) |
| Đóng popup lỗi | E19 | tap "Đóng" | Popup đang mở | Popup tắt; chưa có dữ liệu thì hiện E18, đã có dữ liệu thì giữ thẻ cũ | TBD (draft) |
| Thử lại | E19 | tap "Thử lại" | Popup đang mở | Đọc lại; E16 hiện nếu chưa có dữ liệu | TBD (draft) |
| Mở ảnh | E12 | tap | Ô ảnh đang hiện (kể cả ô xám) | Mở trình xem E21 ở ảnh đó | TBD (draft) |
| Đóng trình xem ảnh | E22, vùng ngoài ảnh, Back hệ thống | tap hoặc Back | Trình xem đang mở | Trình xem đóng; về thẻ đúng vị trí cuộn; Back không rời màn | TBD (draft) |
| Chuyển ảnh trong trình xem | E21 | vuốt ngang | Kudos có hơn 1 ảnh (D042) | Sang ảnh kề của cùng Kudos; ở ảnh đầu hoặc cuối thì dừng; không phóng to; xoay máy thì mở lại đúng ảnh đang xem | TBD (draft) |
| Thả hoặc bỏ tim | E14 | tap | Kudos không phải của mình | Số tim và màu tim đổi sau khi máy chủ trả lời (F006); cùng Kudos ở tab Kudos và All Kudos đổi theo ngay | TBD (draft) |
| Mở liên kết trong nội dung | E10 | tap vào chữ liên kết | Liên kết có địa chỉ http hoặc https | Mở địa chỉ ở trình duyệt ngoài, app ở lại màn; địa chỉ khác (javascript, intent, tel...) hiện như chữ thường và không bấm được; không có trình duyệt hoặc hệ thống từ chối địa chỉ thì không làm gì, không lỗi | `KudosRichTextMapper.kt#openKudosLink` |
| Chép link | E15 | tap | Thẻ đang hiện | Link vào clipboard; hiện E23 "Link copied — ready to share!" | TBD (draft) |
| Bấm nút chưa có màn | E04, E05, E07, E13 | tap người gửi, người nhận, hashtag | — | Hiện E23 "Sắp ra mắt"; ở lại màn; hashtag không lọc; bấm liên tiếp không xếp chồng | TBD (draft) |

### Happy Path

1. Sunner bấm "Xem chi tiết" (hoặc thân thẻ) của một Kudos; màn mở với thanh trên E01, E02, nền E03; vùng nội dung hiện E16 trong lúc đọc theo id.
2. Đọc xong: thẻ hiện người gửi (E04 hoặc E05), E06, người nhận E07, thời gian E08, tiêu đề E09, nội dung đầy đủ E10, dải ảnh E11 (nếu có ảnh), hashtag E13 và hàng thao tác E14, E15.
3. Sunner cuộn thẻ nếu nội dung dài; thanh trên không cuộn theo.
4. Sunner bấm một ảnh E12; trình xem E21 mở ở ảnh đó; bấm E22 để đóng.
5. Sunner thả tim (E14); số tim và màu tim đổi khi máy chủ trả lời.
6. Sunner bấm Copy Link (E15); E23 hiện "Link copied — ready to share!".

### Branches

| Decision point | Condition | Outcome on this screen | Source |
|----------------|-----------|------------------------|--------|
| Bước 1 (đọc theo id) | Đọc lỗi | Vùng nội dung trống; E19 hiện; sau "Đóng" hiện E18 | TBD (draft) |
| Bước 1 (đọc theo id) | Kudos không còn | Hiện E17 thay cho thẻ; không popup; E01 dùng được | TBD (draft) |
| Bước 1 (đọc theo id) | Máy chủ trả 401 và phiên bị từ chối | Không popup; hộp thoại phiên hết hạn của F001 hiện | TBD (draft) |
| Bước 2 | Kudos ẩn danh | Hiện E05 thay cho E04; người nhận như thường | TBD (draft) |
| Bước 2 | Kudos không có ảnh | Không có E11, không chừa khoảng trống | TBD (draft) |
| Bước 2 | Một ảnh đang tải hoặc lỗi | Ô E12 đó xám; các ô khác bình thường; không popup | TBD (draft) |
| Bước 4 | Bấm Back hệ thống khi trình xem mở | Chỉ đóng trình xem | TBD (draft) |
| Bước 5 | Kudos do mình gửi (kể cả ẩn danh) | Nút tim xám và không bấm được (F006) | TBD (draft) |
| Bước 6 | Toast khác đang hiện | Link vẫn được chép và toast Copy Link vẫn hiện | TBD (draft) |
| Kéo để làm mới | Làm mới lỗi khi đã có thẻ | Thẻ cũ vẫn hiện; E19 hiện; sau "Đóng" vẫn thẻ cũ | TBD (draft) |
| Kéo để làm mới | Kéo tiếp từ trạng thái làm mới lỗi (thẻ cũ còn) | Thẻ cũ bỏ, E16 hiện, rồi thẻ mới hoặc E19 | TBD (draft) |

### Interaction Notes

- **Thanh trên đứng yên khi cuộn; chỉ thẻ cuộn** — source: TBD (draft)
- **Mỗi lần mở màn đều đọc lại Kudos và ảnh theo id; dữ liệu của lần mở trước không còn** — source: TBD (draft)
- **Đổi ngôn ngữ ở tab khác rồi mở lại: chữ đổi theo ngôn ngữ đang chọn; tiêu đề E02 vẫn tiếng Anh** — source: TBD (draft)
- **Cùng một Kudos ở màn này, tab Kudos và All Kudos luôn có cùng số tim và màu tim** — source: TBD (draft)
- **Thanh trên và hàng thao tác (tim, Copy Link) cao 48dp, Figma vẽ 42 và 24: lựa chọn vùng chạm, thẻ cao hơn thiết kế 8dp** — source: `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/KudoDetailCard.kt:27-38`, `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/components/AllKudosTopBar.kt:35-38`
- **Chỉ mở màn khi Kudos đã nhận lệnh mở (đã đăng nhập, phiên không bị từ chối); màn chỉ vẽ Kudos có id đã yêu cầu, id khác thì E16** — source: `android/app/src/main/java/com/thanhdnv/saa/kudos/KudosViewModel.kt:111-121`, `android/app/src/main/java/com/thanhdnv/saa/ui/kudos/KudoDetailUiMapper.kt:22-45`
- **Thẻ ở danh sách không hiện ảnh; chỉ màn này có dải ảnh** — source: TBD (draft)

## 5. UI States

| State | Trigger | Visual Behavior | User Action Available | Source |
|-------|---------|----------------|-----------------------|--------|
| loading | Mở màn, đang đọc theo id | E16 ở vùng nội dung; thanh trên, thanh tab dưới vẫn hiện | back | TBD (draft) |
| content | Đọc xong, có Kudos | Thẻ đầy đủ (E04 hoặc E05 tới E15) | cuộn, mở ảnh, thả tim, chép link, back | TBD (draft) |
| content-no-images | Đọc xong, Kudos không có ảnh | Thẻ không có E11 | như content, không mở ảnh | TBD (draft) |
| anonymous | Kudos ẩn danh | E05 thay E04; người nhận bình thường | như content | TBD (draft) |
| image-loading | Một ảnh đang tải | Ô E12 xám | mở ảnh (trình xem thử tải lại) | TBD (draft) |
| image-failed | Một ảnh tải lỗi | Ô E12 xám; không popup, không toast | mở ảnh (trình xem thử tải lại) | TBD (draft) |
| viewer-open | Bấm một ảnh | E21 phủ toàn màn hình (một `Dialog`), E22; thanh trên và thanh tab dưới bị che; xoay máy thì mở lại ở ảnh đang xem | đóng bằng E22, vùng ngoài ảnh, Back | TBD (draft) |
| viewer-image-failed | Ảnh trong trình xem tải lỗi | Khung xám trong E21; E22 vẫn dùng được | đóng | TBD (draft) |
| not-found | Kudos không còn | E17 thay cho thẻ; không popup | back, kéo để làm mới | TBD (draft) |
| error | Đọc lỗi, chưa có dữ liệu | Vùng nội dung trống; E19 hiện | Đóng, Thử lại | TBD (draft) |
| error-dismissed | Đóng popup khi chưa có dữ liệu | Vùng nội dung hiện E18 | kéo để làm mới, back | TBD (draft) |
| refreshing | Kéo để làm mới khi đã có thẻ | Thẻ cũ giữ nguyên, chỉ E20 | none | TBD (draft) |
| refresh-failed | Làm mới lỗi khi đã có thẻ | Thẻ cũ giữ nguyên; E19 hiện; sau "Đóng" vẫn thẻ cũ | Đóng, Thử lại | TBD (draft) |
| success | Chép link xong | Toast E23 "Link copied — ready to share!" | none | TBD (draft) |
| session-rejected | Máy chủ trả 401 và phiên bị từ chối | Không hiện gì thêm; hộp thoại phiên hết hạn của F001 hiện | OK trên hộp thoại | TBD (draft) |

Màn không có thao tác ghi dữ liệu của F005 nên không có trạng thái saving; tim đang chờ máy chủ (spinner nhỏ trên nút) thuộc F006.

## 6. Validation & Feedback

| Element | Rule | Feedback | Trigger |
|---------|------|----------|---------|
| E15 | Chép link xong luôn báo, kể cả khi Android 13+ hiện khung xác nhận của hệ thống | "Link copied — ready to share!" | submit |
| E04, E05, E07, E13 | Đích chưa có màn | "Sắp ra mắt" | submit |
| E19 | Đọc lỗi | "Không tải được dữ liệu. Vui lòng thử lại." | server response |
| E17 | Kudos không còn | "Kudos này không còn tồn tại." (D041) | server response |
| E18 | Đã đóng popup khi chưa có dữ liệu | "Kéo xuống để tải lại" | change |
| E12 | Ảnh tải chậm hoặc lỗi | Ô xám, không có chữ báo lỗi | server response |

Màn không có ô nhập nên không có luật kiểm tra dữ liệu nhập.

## 7. Conditional UI

| Condition | Type | Element(s) | Visible when | Hidden when | Notes |
|-----------|------|------------|--------------|-------------|-------|
| Có Kudos để hiện | configuration | R2 (E04 tới E15) so với E16, E17, E18 | Đã đọc xong và Kudos còn | Đang đọc (E16), không tìm thấy (E17), lỗi đã đóng (E18) | Theo trạng thái ở § 5 |
| Kudos ẩn danh | configuration | E05 so với E04 | `is_anonymous` đúng | `is_anonymous` sai | Không mã phòng ban, sao, chip của người gửi |
| Kudos có ảnh | configuration | E11, E12 | Có ít nhất một ảnh | Không có ảnh | Tối đa 5, theo thứ tự `position` |
| Ảnh chưa tải hoặc lỗi | configuration | E12 (nội dung ô) | Ảnh đã tải | Đang tải hoặc lỗi | Ô xám thay cho ảnh |
| Trình xem đang mở | configuration | E21, E22 | Sau khi bấm một ảnh | Sau khi đóng | Phủ cả thanh trên và thanh tab dưới |
| Người nhận hoặc người gửi thường có từ 10 Kudos đã nhận | configuration | E04, E07 (sao cạnh tên) | Số Kudos đã nhận ≥ 10 (1 sao), ≥ 20 (2 sao), ≥ 50 (3 sao) | Dưới 10 | Cùng ngưỡng với tab Kudos |
| Sunner có danh hiệu | configuration | E04, E07 (chip danh hiệu) | `title_badge` không rỗng | Rỗng | Chữ seed giữ nguyên, không dịch |
| Kudos có tiêu đề | configuration | E09 | `title` không rỗng | Rỗng | — |
| Kudos có hashtag | configuration | E13 | Có ít nhất một hashtag | Không có hashtag | — |
| Kudos do mình gửi | configuration | E14 | Nút tim bấm được | Nút tim xám, không bấm được | F006 sở hữu luật; áp cả Kudos ẩn danh của mình |

## 8. Navigation

> **D3 — the DRY statement that MUST appear verbatim in the template and the contract:**
>
> `## 8. Navigation` is the **per-screen projection** of `screen-flow.md § Screen Access Paths`.
> It is not a second source of truth. Every row here MUST be derivable from a path in
> `screen-flow.md`; every path in `screen-flow.md` touching this SCR### MUST appear here.
> Two-way consistency is a reviewer rule (`screen.nav_flow_skew`), not a Python check.
> `## 4. User Actions § Happy Path` narrative keeps its v27 scope rule unchanged: **prose still
> must not narrate cross-screen navigation**; only the § Exits *table* may name destinations.

### Entry Points

| From | Trigger there | Condition | Source |
|------|----------------|-----------|--------|
| SCR005_Kudos | Bấm thân thẻ hoặc "Xem chi tiết" của thẻ ở Highlight hoặc khối ALL KUDOS (3 Kudos mới nhất) | Đã đăng nhập | TBD (draft) |
| SCR006_AllKudos | Bấm thân thẻ hoặc "Xem chi tiết" của một thẻ trong danh sách | Đã đăng nhập | TBD (draft) |

Bấm người gửi, người nhận hoặc hashtag trên thẻ không mở màn này. Nút nổi "S", ABOUT KUDOS và "Chi tiết" (Home, Awards) mở tab Kudos, không mở màn này. Mỗi lần vào đều đọc lại theo id.

### Exits

| Action | Element | Condition | Destination | Result | Source |
|--------|---------|-----------|-------------|--------|--------|
| Bấm nút back | E01 | Trình xem ảnh đóng | Nơi đã mở: SCR005_Kudos hoặc SCR006_AllKudos (đúng vị trí cuộn cũ; nơi đó không tải lại) | chuyển màn con về nơi đã mở | TBD (draft) |
| Back hệ thống | — | Trình xem ảnh đóng | Nơi đã mở: SCR005_Kudos hoặc SCR006_AllKudos | chuyển màn con về nơi đã mở | TBD (draft) |
| Back hệ thống | — | Trình xem ảnh đang mở | (stays on screen) | chỉ đóng trình xem | TBD (draft) |
| Bấm lại tab Kudos | E24 | — | SCR005_Kudos (kể cả khi mở từ SCR006_AllKudos: cả hai màn con đóng) | chuyển màn con về tab | TBD (draft) |
| Bấm tab SAA 2025, Awards hoặc Profile | E24 | — | Tab tương ứng của vỏ (SCR002_Home, SCR004_Awards, SCR003_Profile) | chuyển tab; màn này đóng | TBD (draft) |
| Bấm người gửi, người nhận, hashtag | E04, E05, E07, E13 | — | (stays on screen) | toast "Sắp ra mắt" | TBD (draft) |
| Phiên bị từ chối | — | Máy chủ trả 401 và phiên bị từ chối | SCR001_Login sau khi bấm OK trên hộp thoại của F001 | modal rồi chuyển màn | TBD (draft) |

## 9. Accessibility

| Aspect | Status | Notes |
|--------|--------|-------|
| ARIA roles/labels | [EXPECTED] | Nút back E01 có nhãn đọc dùng chuỗi back có sẵn ("Quay lại"); biểu tượng ẩn danh E05 đọc "Người gửi ẩn danh"; mỗi ô ảnh E12 đọc "Ảnh n trên m của Kudos" và là nút; trình xem E21 đọc "Ảnh n trên m, xem toàn màn hình", nút đóng E22 đọc "Đóng ảnh"; nút tim đọc trạng thái như thẻ danh sách (đã tim, chưa tim, Kudos của bạn không thể thả tim); Copy Link kèm tên người nhận; sao đọc "1 sao", "2 sao", "3 sao"; ảnh chữ cái đầu, mũi tên và nền key-visual là trang trí |
| Keyboard navigation | [EXPECTED] | Phần tử bấm được tới bằng thanh điều hướng của TalkBack; thứ tự từ trên xuống: back, tiêu đề, người gửi, người nhận, thời gian, tiêu đề Kudo, nội dung, các ảnh, hashtag, tim, Copy Link |
| Focus management | [EXPECTED] | Khi trình xem ảnh mở, tiêu điểm vào nút đóng hoặc ảnh và không lọt ra các phần tử phía sau; khi đóng, tiêu điểm trở về ô ảnh đã bấm; popup lỗi giữ tiêu điểm tới khi đóng |
| Screen reader compatibility | [EXPECTED] | Spinner E16 có mô tả "đang tải"; câu không tìm thấy E17 đọc như văn bản thường; nội dung E10 có định dạng được đọc kèm ngắt dòng: mỗi đoạn danh sách hoặc trích dẫn ở một dòng riêng, không lộ ký tự đánh dấu |
| Error announcement | [EXPECTED] | Popup lỗi E19 và toast E23 được đọc khi xuất hiện; ô ảnh lỗi chỉ đọc nhãn ảnh, không thêm thông báo |

## 10. Responsive Behavior

N/A — no responsive behavior found in source.
