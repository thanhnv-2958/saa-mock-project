---
status: implemented
fcode: F005
authored_by: takumi
created: 2026-12-09
lang: vi
---

# SCR005_Kudos — Screen Spec

**Screen**: SCR005_Kudos: Kudos — Sun* Kudos (MoMorph [iOS] Sun*Kudos, màn fO0Kt19sZZ, Figma 6885:9059, 375 rộng, cuộn dọc; dropdown lọc theo V5GRjAdJyb; hành vi bổ sung từ spec web MaZUn5xHXZ)
**Feature**: F005_KudosBoard
**Type**: composite
**Route**: không có nav route (app không dùng thư viện điều hướng); là tab Kudos của vỏ đã đăng nhập (mã ROUTE### TBD (draft))
**Generated**: 2026-12-09

## 1. Overview

**Purpose:** Sunner đã đăng nhập dùng màn này để xem đồng nghiệp đang ghi nhận nhau thế nào: 5 Kudos được yêu thích nhất, bảng Spotlight, chỉ số của mình, 10 Sunner nhận quà mới nhất và 3 Kudos mới nhất; có thể lọc theo hashtag hoặc phòng ban và chép link một Kudos.
**Actors:** Sunner
**Entry Conditions:** Đã đăng nhập; bấm tab Kudos trên thanh tab dưới, nút nổi "S" hoặc ABOUT KUDOS hoặc "Chi tiết" của khối Kudos trên Home, hoặc "Chi tiết" của khối Kudos trên Awards. Lần mở đầu tiên trong phiên thì mỗi khối tải dữ liệu riêng.
**Exit Conditions:** Bấm tab khác trên thanh tab dưới hoặc Back hệ thống (về Home); phiên bị máy chủ từ chối thì hộp thoại phiên hết hạn của F001 hiện và về Login sau khi bấm OK. Ô gửi Kudos (E03) mở màn Viết Kudo (SCR008_WriteKudo). Các đích chưa có (hồ sơ Sunner, Secret Box, tìm Sunner) chỉ hiện "Sắp ra mắt" và không rời màn.

Quyền sở hữu: F005_KudosBoard sở hữu khung màn và mọi vùng của nó (kể cả huy hiệu x2 trong khu thống kê, vẽ theo cờ của F006), trừ ô chọn ngôn ngữ ở header (F002_DisplayLanguage), header chung, thanh tab dưới, kiểu spinner, popup lỗi (F003_HomeEventOverview), nút tim trên thẻ và luật ngày đặc biệt (F006_KudosHeart), và việc tab Kudos tồn tại trong vỏ, nút Back, giữ vị trí cuộn trong phiên, chỗ hiện toast chung (F001_SunnerAuthentication).

## 2. Screen Layout

### Layout Sketch

Màn dọc, vẽ tràn viền dưới thanh trạng thái hệ thống, cuộn dọc và kéo xuống để làm mới; nền hình key-visual trải phía sau. Header chung (R1) ghim ở trên cùng, không cuộn theo nội dung. Phần cuộn gồm, từ trên xuống: banner "Hệ thống ghi nhận và cảm ơn" kèm logo KUDOS và ô gửi Kudos (R2), khối HIGHLIGHT KUDOS gồm hai nút lọc, carousel thẻ và chỉ báo trang (R3), khối SPOTLIGHT BOARD (R4), tiêu đề ALL KUDOS rồi khu thống kê (R5), danh sách 10 Sunner nhận quà (R6) và 3 Kudos mới nhất kèm "View all Kudos" (R7). Thanh tab dưới (R8) cố định ở đáy. Dropdown lọc (R9), popup lỗi (R10) và toast (R11) nổi tạm. Màn không có nút nổi.

```
┌─────────────────────────────────────────┐
│ R1: Header chung (ghim, không cuộn)     │
│   logo SAA │ [ngôn ngữ: F002] 🔍 🔔      │
├─────────────────────────────────────────┤
│ R2: Banner "Hệ thống ghi nhận và cảm ơn"│
│   + logo KUDOS                          │
│   [ Hôm nay, bạn muốn gửi kudos đến ai?]│
├─────────────────────────────────────────┤
│ R3: HIGHLIGHT KUDOS                     │
│   [Hashtag ▾] [Phòng ban ▾]             │
│   ◀  ┌ thẻ Kudos (giữa, nổi) ┐  ▶        │
│        n/m                              │
│     ┌ R9: dropdown lọc ┐ (nổi)          │
├─────────────────────────────────────────┤
│ R4: SPOTLIGHT BOARD                     │
│   [ tổng KUDOS ] [ tìm Sunner ]         │
│   bảng tên (kéo, chụm)                  │
│   hh:mmA X đã nhận được một Kudos mới   │
├─────────────────────────────────────────┤
│ R5: ALL KUDOS · khu thống kê  [x2]      │
│   nhận · gửi · tim · Secret Box [Mở quà]│
├─────────────────────────────────────────┤
│ R6: 10 SUNNER NHẬN QUÀ MỚI NHẤT         │
├─────────────────────────────────────────┤
│ R7: 3 thẻ Kudos mới nhất · View all     │
├─────────────────────────────────────────┤
│ R8: Thanh tab dưới (fixed)  Kudos ●     │
└─────────────────────────────────────────┘
 R10 popup lỗi · R11 toast: nổi tạm
```

### Layout Regions

| Region ID | Name | Position | Scrollable | Key Components |
|-----------|------|----------|------------|----------------|
| R1 | Header chung | fixed-top (ghim; nền mờ khi nội dung đã cuộn) | no | TBD (draft) |
| R2 | Banner Kudos và ô gửi Kudos | static | no | TBD (draft) |
| R3 | Khối Highlight (nút lọc, carousel, chỉ báo trang) | static | no (carousel cuộn ngang) | TBD (draft) |
| R4 | Khối Spotlight board | static | no (bảng kéo, thu phóng) | TBD (draft) |
| R5 | Tiêu đề ALL KUDOS và khu thống kê | static | no | TBD (draft) |
| R6 | Danh sách 10 Sunner nhận quà mới nhất | static | no | TBD (draft) |
| R7 | 3 Kudos mới nhất và "View all Kudos" | static | no | TBD (draft) |
| R8 | Thanh tab dưới | fixed-bottom | no | TBD (draft) |
| R9 | Dropdown lọc Hashtag, Phòng ban | floating (dưới nút lọc) | no | TBD (draft) |
| R10 | Popup lỗi tải | floating | no | TBD (draft) |
| R11 | Toast | floating | no | TBD (draft) |

Phần cuộn là một cột dọc duy nhất chứa R2 tới R7; R1 ghim phía trên cột này và nằm đè lên nội dung khi cuộn (cùng cách Awards).

## 3. UI Elements

| ID | Element | Type | Required | Default | Visibility | Action | Source | Format | Empty Behavior | Cross-ref |
|----|---------|------|----------|---------|------------|--------|--------|--------|-----------------|-----------|
| E01 | Header chung (logo, ô chọn ngôn ngữ, tìm kiếm, chuông) | region label | — | Hiện | Always | Tìm kiếm, chuông: "Sắp ra mắt"; ngôn ngữ: đổi ngôn ngữ | static | — | — | N/A |
| E02 | Banner "Hệ thống ghi nhận và cảm ơn" + logo KUDOS | region label | — | Hiện | Always | — | static | — | — | N/A |
| E03 | Ô gửi Kudos "Hôm nay, bạn muốn gửi kudos đến ai?" | button | — | Enabled | Always | Mở màn Viết Kudo (SCR008_WriteKudo, F007) trên tab Kudos | static | — | — | N/A |
| E04 | Tiêu đề khối: dòng nhỏ "Sun* Annual Awards 2025" + "HIGHLIGHT KUDOS" / "SPOTLIGHT BOARD" / "ALL KUDOS" (3 lần); luôn tiếng Anh ở cả ba ngôn ngữ | display field | — | Hiện | Always | — | static | vàng, đậm | — | N/A |
| E05 | Nút lọc "Hashtag" (nhãn luôn tiếng Anh) và "Phòng ban" (nhãn dịch VN/EN/JA); hiện giá trị đang chọn, placeholder khi chưa chọn | select | no | Chưa chọn | Always | Mở dropdown E06 | computed | nhãn ngắn, mũi tên xuống | placeholder | binding: `filters.hashtag`, `filters.department` |
| E06 | Dropdown lọc (danh sách hashtag hoặc phòng ban, mục đang chọn tô sáng) | list | — | Đóng | Conditional | Chọn một mục; bấm lại mục đang chọn thì bỏ lọc | API field | tên hashtag; mã phòng ban | hidden | binding: `hashtags.name`, `kudos_filter_departments.department_code` |
| E07 | Carousel Highlight (tối đa 5 thẻ, thẻ giữa nổi) | list | — | Thẻ đầu | Conditional | Vuốt ngang | API field | 5 thẻ theo số tim giảm dần | hidden (hiện E26) | binding: `kudos_feed` |
| E08 | Chỉ báo trang "n/m" và nút trước, sau | button | — | "1/m", nút trước vô hiệu | Conditional | Chuyển thẻ trước, sau | computed | "n/m" theo số thẻ thật | hidden | N/A |
| E09 | Thẻ Kudos: người gửi, người nhận (chữ cái đầu, tên, mã phòng ban, sao, chip danh hiệu), mũi tên gửi (lặp ở E07 và E24) | display field | — | Dữ liệu của Kudos | Conditional | Bấm hiện "Sắp ra mắt" | API field | tên cắt gọn một dòng; mã phòng ban và chip danh hiệu giữ nguyên văn, không dịch; 0 sao thì ẩn sao; không có danh hiệu thì ẩn chip | hidden | binding: `kudos_feed.sender_name`, `receiver_name`, `sender_department`, `receiver_department`, `sender_title_badge`, `receiver_title_badge`, `*_kudos_received` |
| E10 | Thẻ Kudos: thời gian, tiêu đề, nội dung | display field | — | Dữ liệu của Kudos | Conditional | — | API field | thời gian "HH:mm - MM/DD/YYYY" giờ máy; nội dung cắt gọn 3 dòng, dựng định dạng từ Markdown (đậm, nghiêng, gạch ngang, danh sách số theo số đã gõ, trích dẫn thụt lề kèm thanh nhấn trái, liên kết gạch chân và nhắc tên màu nhấn; không lộ ký tự đánh dấu); liên kết trên thẻ chỉ được tô màu, không bấm được riêng (bấm vào nội dung vẫn mở chi tiết); nhắc tên không bấm được; Kudos cũ chữ thuần hiện y như trước (F007, bộ dựng `KudosMessageBox` do F005 sở hữu) | hidden | binding: `kudos_feed.created_at`, `title`, `content` |
| E11 | Thẻ Kudos: hàng hashtag (chip) | list | — | Hashtag của Kudos | Conditional | Bấm một hashtag để lọc theo hashtag đó | API field | "#tên" | hidden (không hashtag) | binding: `kudos_feed.hashtags` |
| E12 | Thẻ Kudos: số tim và nút tim (F006 sở hữu hành vi) | button | — | Số người đã tim | Conditional | Thả hoặc bỏ tim (F006) | API field | số nguyên | 0 | binding: `kudos_feed.hearts_count`, `hearted_by_me` |
| E13 | Thẻ Kudos: Copy Link | button | — | Enabled | Conditional | Chép link, hiện toast E31 | computed | — | — | N/A |
| E14 | Thẻ Kudos: "Xem chi tiết" | button | — | Enabled | Conditional | Hiện "Sắp ra mắt" | static | — | — | N/A |
| E15 | Spotlight: tổng số Kudos (ví dụ "388 KUDOS") | display field | — | 0 | Always | — | API field | số kèm nhãn "KUDOS" | 0 | binding: `kudos_feed` (đếm) |
| E16 | Spotlight: bảng tên người nhận (kéo, chụm thu phóng) | image | — | 1x, vị trí giữa | Conditional | Kéo dịch khi đã phóng; chụm 1x tới 4x; nhấn đúp về 1x | API field | tên rải theo bố cục cố định tính từ id | hidden | binding: `kudos_spotlight_receivers` |
| E17 | Spotlight: dòng "08:30PM X đã nhận được một Kudos mới" | display field | — | Ẩn | Conditional | — | API field | giờ "hh:mma" giờ máy + tên người nhận Kudos mới nhất | hidden | binding: `kudos_feed` (dòng mới nhất) |
| E18 | Spotlight: ô tìm Sunner | button | — | Enabled | Always | Hiện "Sắp ra mắt" | static | — | — | N/A |
| E19 | Khu thống kê: số Kudos nhận, số Kudos gửi | display field | — | 0 | Always | — | API field | số nguyên theo ngôn ngữ | 0 | binding: `kudos_my_stats.kudos_received`, `kudos_sent` |
| E20 | Khu thống kê: số tim nhận được và huy hiệu "x2" (nằm cạnh số tim nhận được) | display field | — | 0, huy hiệu ẩn | Conditional | — | API field | số nguyên; huy hiệu khi hôm nay là ngày đặc biệt | 0 | binding: `kudos_my_stats.hearts_received`, `is_special_day` |
| E21 | Khu thống kê: Secret Box đã mở, chưa mở và nút "Mở quà" | button | — | 0 / 0 | Always | "Mở quà" hiện "Sắp ra mắt"; vô hiệu (màu vô hiệu Material3, bấm không làm gì) khi `boxes_unopened` = 0 | API field | số nguyên | 0 | binding: `kudos_my_stats.boxes_opened`, `boxes_unopened` |
| E22 | Tiêu đề "10 SUNNER NHẬN QUÀ MỚI NHẤT" | display field | — | Hiện | Always | — | static | vàng, đậm | — | N/A |
| E23 | Hàng người nhận quà (chữ cái đầu, tên, tên quà), lặp tối đa 10 lần | list | — | Hộp mở gần nhất trước | Conditional | — | API field | tên quà theo ngôn ngữ, lùi về VN | hiện "Chưa có dữ liệu" dưới tiêu đề E22 | binding: `kudos_recent_gifts.gift_name_*`, `sunner_name` |
| E24 | Danh sách 3 thẻ Kudos mới nhất | list | — | 3 thẻ mới nhất | Conditional | — | API field | thẻ cùng kiểu E09 tới E14 | hidden (hiện E26) | binding: `kudos_feed` |
| E25 | "View all Kudos" | button | — | Enabled | Always | Hiện "Sắp ra mắt" | static | — | — | N/A |
| E26 | "Hiện tại chưa có Kudos nào." (trong vùng Highlight và 3 Kudos mới nhất) | message | — | Ẩn | Conditional | — | static | raw | hidden | N/A |
| E27 | Spinner tải (từng khối) | display field | — | Ẩn | Conditional | — | computed | — | hidden | N/A |
| E28 | Gợi ý "Kéo xuống để tải lại" (trong vùng khối lỗi) | message | — | Ẩn | Conditional | — | static | raw, nhỏ | hidden | N/A |
| E29 | Popup lỗi tải "Không tải được dữ liệu. Vui lòng thử lại." kèm "Đóng" và "Thử lại" | message | — | Ẩn | Conditional | Đóng tắt popup; Thử lại tải lại khối lỗi | static | raw | hidden | N/A |
| E30 | Chỉ báo kéo để làm mới | display field | — | Ẩn | Conditional | — | computed | — | hidden | N/A |
| E31 | Toast ("Link copied — ready to share!" và "Sắp ra mắt") | message | — | Ẩn | Conditional | — | static | raw | hidden | N/A |
| E32 | Thanh tab dưới (SAA 2025, Awards, Kudos, Profile; Kudos đang chọn) | region label | — | Hiện | Always | Chuyển tab | static | — | — | N/A |
| E33 | Nền hình key-visual | image | — | Hiện | Always | — | static | trang trí | — | N/A |
| E34 | Lớp nền mờ sau header (bán trong suốt, hiện khi nội dung đã cuộn lên dưới header) | display field | — | Ẩn | Conditional | — | computed | — | hidden | N/A |

Chữ EN/JA của các nhãn tĩnh do agent soạn, chờ người bản ngữ duyệt; chữ VN lấy nguyên văn từ iOS, chỗ iOS thiếu (nhãn chỉ số, "10 SUNNER NHẬN QUÀ MỚI NHẤT", "Mở quà", "Số tim bạn nhận được", toast, "Chưa có dữ liệu") lấy từ web spec MaZUn5xHXZ, nếu web spec cũng thiếu thì dùng bản agent soạn và đánh dấu chờ duyệt. Chỉ năm chữ sau luôn tiếng Anh ở cả ba ngôn ngữ: "HIGHLIGHT KUDOS", "SPOTLIGHT BOARD", "ALL KUDOS", "View all Kudos" và nhãn nút lọc "Hashtag"; mọi chữ còn lại dịch VN/EN/JA. Chip danh hiệu, mã phòng ban, tên và hashtag là nội dung seed nên giữ nguyên văn. Thời gian trên thẻ "HH:mm - MM/DD/YYYY" theo giờ địa phương của máy và không đổi theo ngôn ngữ; số có dấu phân cách hàng nghìn theo quy tắc Awards (VN dấu chấm, EN và JA dấu phẩy). Ô chọn ngôn ngữ trong E01 do F002 sở hữu; nút tim E12 và huy hiệu trên thẻ do F006 sở hữu. Số hàng vượt mốc 25 vì mỗi vùng của màn là một khối riêng.

## 4. User Actions

### Available Actions

| Action | Element | Trigger | Condition | Result on this screen | Source |
|--------|---------|---------|-----------|------------------------|--------|
| Mở dropdown lọc | E05 | tap | Đã tải xong danh sách lọc | E06 bật ngay dưới nút, mục đang chọn tô sáng | TBD (draft) |
| Chọn mục lọc | E06 | tap mục | Dropdown đang mở | Dropdown đóng; E05 đổi nhãn; E07, E24 tải lại với bộ lọc mới, E08 về "1/m" | TBD (draft) |
| Bỏ lọc | E06 | tap lại mục đang chọn | Dropdown đang mở | Dropdown đóng; E05 về placeholder; E07, E24 tải lại; E08 về "1/m" | TBD (draft) |
| Đóng dropdown không đổi | E06 | tap ra ngoài, hoặc Back hệ thống khi dropdown mở | Dropdown đang mở | Dropdown đóng, bộ lọc giữ nguyên, không rời tab | TBD (draft) |
| Lọc theo hashtag trên thẻ | E11 | tap hashtag | Thẻ đang hiện | Đặt bộ lọc hashtag đó; E05 đổi nhãn; E07, E24 tải lại | TBD (draft) |
| Chuyển thẻ Highlight | E07, E08 | vuốt ngang, hoặc tap nút trước, sau | Có ≥2 thẻ; nút trước vô hiệu ở thẻ đầu, nút sau vô hiệu ở thẻ cuối | Thẻ giữa đổi; E08 đổi "n/m" | TBD (draft) |
| Chép link | E13 | tap | Thẻ đang hiện | Link vào clipboard; hiện E31 "Link copied — ready to share!" | TBD (draft) |
| Phóng và dịch bảng | E16 | chụm, kéo | Kéo chỉ dịch khi đã phóng | Bảng phóng tới 4x, dịch trong biên khung | TBD (draft) |
| Về 1x | E16 | nhấn đúp | Bảng đã phóng | Bảng về 1x | TBD (draft) |
| Mở màn Viết Kudo | E03 | tap | Đã đăng nhập | Màn Viết Kudo (SCR008_WriteKudo) mở thay thân tab Kudos, form trống; tab Kudos vẫn sáng | `ShellKudosNavigation#openWriteKudo` |
| Bấm nút chưa có màn | E09, E14, E18, E21, E25 | tap | — | Hiện E31 "Sắp ra mắt"; ở lại màn; bấm liên tiếp không xếp chồng | TBD (draft) |
| Cuộn xem | E33 | vuốt dọc | — | Cuộn qua R2 tới R7; R1 ghim; E34 hiện khi nội dung đã cuộn lên dưới header | TBD (draft) |
| Kéo để làm mới | E30 | kéo xuống ở đầu trang | Không đang tải | Tải lại mọi khối, giữ bộ lọc; nội dung cũ vẫn hiện, chỉ có E30 | TBD (draft) |
| Đóng popup lỗi | E29 | tap "Đóng" | Popup đang mở | Popup tắt; khối chưa có dữ liệu hiện E28, khối đã có dữ liệu giữ nội dung cũ | TBD (draft) |
| Thử lại | E29 | tap "Thử lại" | Popup đang mở | Chỉ tải lại khối đang lỗi; khối chưa có dữ liệu hiện E27 | TBD (draft) |

### Happy Path

1. Sunner mở tab Kudos lần đầu; mỗi khối (E07, E15 tới E17, E19 tới E21, E23, E24) hiện E27 trong khi header, banner E02 và các tiêu đề E04 vẫn hiện.
2. Dữ liệu tải xong: E07 hiện thẻ Kudos nhiều tim nhất ở giữa kèm E08 "1/5"; E15 hiện tổng Kudos; E19 tới E21 hiện chỉ số; E23 hiện người nhận quà; E24 hiện 3 Kudos mới nhất.
3. Sunner vuốt carousel hoặc bấm nút sau của E08; thẻ kế hiện ở giữa, E08 đổi "2/5".
4. Sunner bấm E05 "Hashtag"; E06 bật dưới nút; chọn một hashtag thì E06 đóng, E05 đổi nhãn, E07 và E24 chỉ còn Kudos có hashtag đó, E08 về "1/m".
5. Sunner cuộn tới R4, chụm để phóng bảng E16, kéo để dịch, nhấn đúp để về 1x; đọc E17.
6. Sunner cuộn xuống R5, đọc E19 tới E21; nếu hôm nay là ngày đặc biệt thì E20 có huy hiệu "x2".
7. Sunner bấm Copy Link E13 trên một thẻ; E31 hiện "Link copied — ready to share!".
8. Sunner đổi ngôn ngữ ở E01; mọi chữ trên màn (nhãn, toast, tên quà) đổi ngay, bộ lọc và vị trí giữ nguyên.

### Branches

| Decision point | Condition | Outcome on this screen | Source |
|----------------|-----------|------------------------|--------|
| Bước 1 (tải) | Một khối tải lỗi lần đầu | Vùng khối đó trống; E29 hiện (chung cho mọi khối lỗi); các khối khác vẫn hiện | TBD (draft) |
| Bước 1 (tải) | Không có Kudos nào | E07 và E24 hiện E26; E15 hiện 0; không popup | TBD (draft) |
| Bước 1 (tải) | Máy chủ trả 401 và phiên bị từ chối | Không popup, không lỗi riêng; hộp thoại phiên hết hạn của F001 hiện | TBD (draft) |
| Sau Đóng (E29) | Khối chưa có dữ liệu | Vùng khối hiện E28; kéo để làm mới là cách tải lại | TBD (draft) |
| Kéo để làm mới | Đã có nội dung | Nội dung cũ vẫn hiện; lỗi thì E29 hiện, sau Đóng nội dung cũ vẫn ở đó | TBD (draft) |
| Bước 2 | Chỉ có 3 Kudos | E07 hiện 3 thẻ, E08 "1/3", nút sau vô hiệu ở thẻ 3 | TBD (draft) |
| Bước 2 | Tài khoản không khớp Sunner nào | E19 tới E21 hiện 0, không lỗi; E23 vẫn hiện | TBD (draft) |
| Bước 4 | Hashtag lọc không có Kudos | E07 và E24 hiện E26 | TBD (draft) |
| Bước 4 | Chọn cả hashtag và phòng ban | Chỉ còn Kudos thoả cả hai | TBD (draft) |
| Bước 5 | Chưa có Kudos nào | E15 hiện 0, E16 không tên, E17 ẩn | TBD (draft) |
| Bước 6 | Chưa có hộp quà nào được mở | E23 hiện "Chưa có dữ liệu" dưới E22 | TBD (draft) |
| Bước 7 | Toast E31 khác đang hiện | Link vẫn được chép và toast Copy Link vẫn hiện | TBD (draft) |

### Interaction Notes

- **Đổi bộ lọc đặt carousel về trang 1 nhưng không đặt lại vị trí cuộn của cả màn** — source: TBD (draft)
- **Rời tab Kudos rồi quay lại bằng thanh tab dưới giữ vị trí cuộn, bộ lọc, trang carousel; vào từ Home hoặc Awards luôn cuộn lên đầu và giữ bộ lọc và trang carousel; toast đang hiện khi vào vẫn tự mất theo thời gian của nó; đăng xuất, bấm OK ở hộp thoại phiên hết hạn hoặc mở lại app thì đặt lại tất cả** — source: TBD (draft)
- **Ở 1x vuốt dọc trên bảng Spotlight vẫn cuộn cả màn; chỉ khi đã phóng thì kéo mới dịch bảng** — source: TBD (draft)
- **Cùng một Kudos xuất hiện ở Highlight và 3 Kudos mới nhất thì số tim hiện giống nhau** — source: TBD (draft)

## 5. UI States

| State | Trigger | Visual Behavior | User Action Available | Source |
|-------|---------|----------------|-----------------------|--------|
| loading | Mở tab lần đầu, hoặc đổi bộ lọc (chỉ E07, E24) | E27 trong vùng khối đang tải; các khối khác vẫn hiện | none | TBD (draft) |
| empty | Không có Kudos (kể cả do bộ lọc) | E26 trong vùng E07 và E24; E15 hiện 0 | đổi hoặc bỏ lọc | TBD (draft) |
| empty-gifts | Chưa có hộp quà nào được mở | E22 còn đó, E23 hiện "Chưa có dữ liệu"; không popup | none | TBD (draft) |
| error | Một hoặc nhiều khối tải lỗi | Vùng khối lỗi trống; E29 hiện chung | Đóng, Thử lại | TBD (draft) |
| error-dismissed | Đóng popup khi chưa có dữ liệu | Vùng khối lỗi hiện E28 | kéo để làm mới | TBD (draft) |
| refreshing | Kéo để làm mới khi đã có dữ liệu | Nội dung cũ giữ nguyên, chỉ E30 | none | TBD (draft) |
| refresh-failed | Làm mới lỗi khi đã có dữ liệu | Nội dung cũ giữ nguyên; E29 hiện; sau Đóng vẫn nội dung cũ | Đóng, Thử lại | TBD (draft) |
| success | Chép link xong | Toast E31 "Link copied — ready to share!" | none | TBD (draft) |
| session-rejected | Máy chủ trả 401 và phiên bị từ chối | Không hiện gì thêm; hộp thoại phiên hết hạn của F001 hiện | OK trên hộp thoại | TBD (draft) |
| zoomed | Chụm phóng bảng Spotlight | E16 phóng tới 4x | kéo, nhấn đúp | TBD (draft) |

Màn không có thao tác ghi dữ liệu của F005 nên không có trạng thái saving; tim đang chờ server (spinner nhỏ trên nút) thuộc F006.

## 6. Validation & Feedback

| Element | Rule | Feedback | Trigger |
|---------|------|----------|---------|
| E13 | Chép link xong luôn báo, kể cả khi Android 13+ hiện khung xác nhận của hệ thống | "Link copied — ready to share!" | submit |
| E09, E14, E18, E21, E25 | Đích chưa có màn | "Sắp ra mắt" | submit |
| E29 | Khối tải lỗi | "Không tải được dữ liệu. Vui lòng thử lại." | server response |
| E26 | Không có Kudos nào, kể cả do bộ lọc | "Hiện tại chưa có Kudos nào." | server response |
| E28 | Đã đóng popup khi chưa có dữ liệu | "Kéo xuống để tải lại" | change |
| E23 | Chưa có hộp quà nào được mở | "Chưa có dữ liệu" | server response |

Màn không có ô nhập nên không có luật kiểm tra dữ liệu nhập.

## 7. Conditional UI

| Condition | Type | Element(s) | Visible when | Hidden when | Notes |
|-----------|------|------------|--------------|-------------|-------|
| Hôm nay là ngày đặc biệt | configuration | E20 (huy hiệu "x2", cạnh số tim nhận được) | Cờ `is_special_day` của dòng chỉ số bằng đúng | Còn lại | Máy chủ tính theo Asia/Ho_Chi_Minh; do F006 sở hữu bảng và luật ngày đặc biệt |
| Sunner có danh hiệu | configuration | E09 (chip danh hiệu) | `title_badge` không rỗng | Rỗng | Chữ seed giữ nguyên, không dịch |
| Người nhận hoặc người gửi có từ 10 Kudos đã nhận | configuration | E09 (sao cạnh tên) | Số Kudos đã nhận ≥ 10 (1 sao), ≥ 20 (2 sao), ≥ 50 (3 sao) | Dưới 10 | Ngưỡng cố định trong app |
| Kudos có hashtag | configuration | E11 | Kudos có ít nhất một hashtag | Không có hashtag | — |
| Có từ 2 thẻ trong Highlight | configuration | E08 (nút trước, sau) | Còn thẻ ở phía đó | Thẻ đầu (nút trước), thẻ cuối (nút sau) vô hiệu | Chỉ báo "n/m" theo số thẻ thật |
| Đã phóng bảng | configuration | E16 (kéo dịch) | Mức phóng khác 1x | 1x | Ở 1x kéo dọc cuộn cả màn |
| Dropdown lọc đang mở | configuration | E06 | Đang mở | Đóng | Back chỉ đóng dropdown |
| Có dữ liệu trong khối | configuration | E07, E16, E24 so với E26, E27, E28, E29 | Có dữ liệu thì E07, E16, E24; rỗng thì E26; đang tải thì E27 | Ngược lại | Theo trạng thái ở § 5 |
| Có hộp quà đã mở | configuration | E23 | Có ít nhất một hộp đã mở | Không có hộp nào đã mở (giữ tiêu đề E22, hiện "Chưa có dữ liệu") | — |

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
| (thanh tab dưới của vỏ) | Bấm tab Kudos | Đã đăng nhập | TBD (draft) |
| SCR002_Home | Bấm nút nổi "S" (chỉ vẽ khi ở Home) | — | TBD (draft) |
| SCR002_Home | Bấm ABOUT KUDOS ở hero | — | TBD (draft) |
| SCR002_Home | Bấm "Chi tiết" của khối Kudos | — | TBD (draft) |
| SCR004_Awards | Bấm "Chi tiết" của khối Kudos | — | TBD (draft) |

Mọi lối vào mở tab Kudos ở đầu trang và giữ bộ lọc đang chọn và trang carousel; mở lần đầu trong phiên thì tải dữ liệu.

### Exits

| Action | Element | Condition | Destination | Result | Source |
|--------|---------|-----------|-------------|--------|--------|
| Bấm tab SAA 2025 hoặc Profile hoặc Awards | E32 | — | Tab tương ứng của vỏ (SCR002_Home, SCR003_Profile, SCR004_Awards) | chuyển tab | TBD (draft) |
| Back hệ thống | — | Dropdown E06 không mở | SCR002_Home | chuyển tab | TBD (draft) |
| Bấm ô gửi Kudos | E03 | — | SCR008_WriteKudo | redirect (sub-screen của tab Kudos); gửi xong hoặc thoát thì về lại tab Kudos đúng vị trí cũ | TBD (draft) |
| Bấm người gửi, người nhận, thẻ, "Xem chi tiết", ô tìm Sunner, "Mở quà", "View all Kudos" | E09, E14, E18, E21, E25 | — | (stays on screen) | toast "Sắp ra mắt" | TBD (draft) |
| Bấm tìm kiếm hoặc chuông ở header | E01 | — | (stays on screen) | toast "Sắp ra mắt" | TBD (draft) |
| Phiên bị từ chối | — | Máy chủ trả 401 và phiên bị từ chối | SCR001_Login sau khi bấm OK trên hộp thoại của F001 | modal rồi chuyển màn | TBD (draft) |

## 9. Accessibility

| Aspect | Status | Notes |
|--------|--------|-------|
| ARIA roles/labels | [EXPECTED] | Nút lọc, nút trước, sau và Copy Link có nhãn đọc được (ví dụ "Copy Link" kèm tên người nhận); sao đọc "1 sao", "2 sao", "3 sao"; ảnh chữ cái đầu là trang trí |
| Keyboard navigation | [EXPECTED] | Phần tử bấm được có thể tới bằng thanh điều hướng của TalkBack; thứ tự từ trên xuống theo bố cục |
| Focus management | [EXPECTED] | Dropdown lọc mở thì tiêu điểm vào danh sách, đóng thì trả về nút lọc; popup lỗi giữ tiêu điểm tới khi đóng |
| Screen reader compatibility | [EXPECTED] | Nội dung thẻ có định dạng được đọc như chữ thường, mỗi đoạn danh sách hoặc trích dẫn đọc ở một dòng riêng (không đọc dính "một2. hai"); Chỉ báo "n/m" đọc "trang n trên m"; mục dropdown đang chọn đọc là đã chọn; bảng Spotlight có mô tả nội dung thay cho từng tên |
| Error announcement | [EXPECTED] | Popup lỗi và toast được đọc khi xuất hiện |

## 10. Responsive Behavior

N/A — no responsive behavior found in source.
