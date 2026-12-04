---
status: implemented
authored_by: takumi
fcode: F004
created: 2026-12-03
lang: vi
---

# SCR004_Awards — Screen Spec

**Screen**: SCR004_Awards: Awards — Hệ thống giải thưởng SAA 2025 (MoMorph [iOS] Award_MVP, màn b2BuS8HYIt, Figma 6885:10732, 375×1822, cuộn dọc)
**Feature**: F004_AwardCatalog
**Type**: composite
**Route**: không có nav route (app không dùng thư viện điều hướng); là tab Awards của vỏ đã đăng nhập (`SignedInShellRoute`, mã ROUTE### TBD (draft))
**Generated**: 2026-12-03

## 1. Overview

**Purpose:** Sunner đã đăng nhập dùng màn này để chọn một trong 6 giải của SAA 2025 và xem đầy đủ về giải đó: ảnh, mô tả, có bao nhiêu giải, giá trị bao nhiêu, bằng ngôn ngữ mình chọn.
**Actors:** Sunner
**Entry Conditions:** Đã đăng nhập; bấm tab Awards trên thanh tab dưới (giữ giải đang chọn; lần đầu trong phiên là giải đầu tiên), nút ABOUT AWARD trên Home (giải đầu tiên), hoặc "Chi tiết ↗" trên một thẻ giải ở Home (đúng giải của thẻ). Lần mở đầu tiên trong phiên thì màn tải dữ liệu của riêng nó.
**Exit Conditions:** Bấm tab khác trên thanh tab dưới hoặc Back hệ thống (về Home); phiên bị máy chủ từ chối thì hộp thoại phiên hết hạn của F001 hiện và về Login sau khi bấm OK. Các đích chưa có (tìm kiếm, chuông, tab Kudos, Kudos "Chi tiết") chỉ hiện "Sắp ra mắt" và không rời màn.

Quyền sở hữu: F004_AwardCatalog sở hữu khung màn và mọi vùng của nó, trừ ô chọn ngôn ngữ ở header (F002_DisplayLanguage), phần header chung, khối Kudos tái dùng, thanh tab dưới, popup lỗi và snackbar (F003_HomeEventOverview), và việc tab Awards tồn tại trong vỏ, nút Back, việc giữ giải đang chọn và vị trí cuộn trong phiên (F001_SunnerAuthentication).

## 2. Screen Layout

### Layout Sketch

Màn dọc, vẽ tràn viền dưới thanh trạng thái hệ thống, cuộn dọc và kéo xuống để làm mới; nền hình key-visual (cùng họ ảnh với Home) trải phía sau toàn bộ. Header chung (R1) ghim ở trên cùng, không cuộn theo nội dung. Phần cuộn gồm, từ trên xuống: banner "Hệ thống ghi nhận và cảm ơn" với logo KUDOS (R2), tiêu đề màn và ô chọn giải (R3), khối giải đang chọn gồm ảnh, tên, mô tả (R4), khối số lượng (R5), khối giá trị (R6), khối Sun* Kudos tĩnh (R7). Thanh tab dưới cố định (R8), tab Awards đang chọn, không có nút nổi trên màn này. Popup menu chọn giải (R9), popup lỗi tải (R10) và thông báo "Sắp ra mắt" (R11) hiện tạm phía trên.

```
┌─────────────────────────────────────────┐
│ R1: Header chung (ghim, không cuộn)     │
│   logo SAA │ [ngôn ngữ: F002] 🔍 🔔      │
├─────────────────────────────────────────┤
│ R2: Banner "Hệ thống ghi nhận và cảm ơn"│
│   + logo KUDOS                          │
├─────────────────────────────────────────┤
│ R3: Sun* Annual Awards 2025 ─────────── │
│   Hệ thống giải thưởng SAA 2025         │
│   [ Tên giải đang chọn            ▾ ]   │
│     ┌ R9: popup menu 6 giải ┐ (nổi)     │
├─────────────────────────────────────────┤
│ R4: [ ảnh giải ] · tên · mô tả          │
├─────────────────────────────────────────┤
│ R5: Số lượng giải thưởng · 01 Cá nhân   │
├─────────────────────────────────────────┤
│ R6: Giá trị giải thưởng · 1..n dòng     │
├─────────────────────────────────────────┤
│ R7: Sun* Kudos (tĩnh) · [Chi tiết ↗]    │
├─────────────────────────────────────────┤
│ R8: Thanh tab dưới (fixed)  Awards ●    │
└─────────────────────────────────────────┘
 R10 popup lỗi · R11 snackbar: nổi tạm
```

### Layout Regions

| Region ID | Name | Position | Scrollable | Key Components |
|-----------|------|----------|------------|----------------|
| R1 | Header chung | fixed-top (ghim; nền mờ khi nội dung đã cuộn) | no | `ShellHeader`, `PinnedHeaderScreen` |
| R2 | Banner Kudos đầu màn | static | no | `AwardsKudosBanner` |
| R3 | Tiêu đề màn và ô chọn giải | static | no | `AwardsTitleHeader`, `AwardsSelector` |
| R4 | Giải đang chọn (ảnh, tên, mô tả) | static | no | `AwardDetailContent` |
| R5 | Số lượng giải thưởng | static | no | `AwardDetailContent (InfoBlock số lượng)` |
| R6 | Giá trị giải thưởng | static | no | `AwardDetailContent (InfoBlock giá trị)` |
| R7 | Khối Sun* Kudos | static | no | `KudosSection` |
| R8 | Thanh tab dưới | fixed-bottom | no | `ShellBottomBar` |
| R9 | Popup menu chọn giải | floating (dưới ô chọn) | no | `AwardsSelector (DropdownMenu)` |
| R10 | Popup lỗi tải | floating | no | `LoadErrorDialog` |
| R11 | Thông báo "Sắp ra mắt" | floating | no | `ComingSoonSnackbar` |

Phần cuộn là một cột dọc duy nhất chứa R2 tới R7; R1 ghim phía trên cột này và nằm đè lên nội dung khi cuộn (đổi so với thiết kế, đã chấp nhận).

## 3. UI Elements

| ID | Element | Type | Required | Default | Visibility | Action | Source | Format | Empty Behavior | Cross-ref |
|----|---------|------|----------|---------|------------|--------|--------|--------|-----------------|-----------|
| E01 | Header chung (logo, ô chọn ngôn ngữ, tìm kiếm, chuông) | region label | — | Hiện | Always | Tìm kiếm, chuông: hiện "Sắp ra mắt"; ô chọn ngôn ngữ: đổi ngôn ngữ | static | — | — | N/A |
| E02 | Banner "Hệ thống ghi nhận và cảm ơn" + logo KUDOS | region label | — | Hiện | Always | — | static | — | — | N/A |
| E03 | Sun* Annual Awards 2025 | display field | — | Hiện | Always | — | static | raw | — | N/A |
| E04 | Hệ thống giải thưởng SAA 2025 | display field | — | Hiện | Always | — | static | raw (2 dòng, vàng) | — | N/A |
| E05 | Ô chọn giải (tên giải đang chọn + mũi tên xuống) | select | yes | Giải đầu tiên | Conditional | Mở menu chọn giải | API field | tên theo ngôn ngữ, lùi về VN | hidden | binding: `awards.name_*` |
| E06 | Menu chọn giải (6 mục, mục đang chọn tô sáng) | list | — | Đóng | Conditional | Chọn một giải | API field | tên theo ngôn ngữ, thứ tự hiển thị | hidden | binding: `awards.name_*`, `awards.sort_order` |
| E07 | Ảnh giải | image | — | Ảnh của giải đang chọn | Conditional | — | computed | khung vuông viền vàng, căn giữa | nền giải thưởng chung | binding: `awards.image_key` |
| E08 | Tên giải (biểu tượng mục tiêu + tên) | display field | — | Tên giải đang chọn | Conditional | — | API field | vàng, đậm; theo ngôn ngữ | hidden | binding: `awards.name_*` |
| E09 | Mô tả giải | display field | — | Mô tả giải đang chọn | Conditional | — | API field | `\n` xuống dòng, `\n\n` dòng trống như trong dữ liệu; theo ngôn ngữ | hidden | binding: `awards.description_*` |
| E10 | Nhãn "Số lượng giải thưởng" | region label | — | Hiện | Conditional | — | static | vàng, đậm, kèm biểu tượng kim cương | hidden | N/A |
| E11 | Số lượng và đơn vị | display field | — | Giá trị của giải đang chọn | Conditional | — | API field | số luôn tối thiểu 2 chữ số (01, 10) rồi đơn vị theo ngôn ngữ | hidden | binding: `awards.quantity`, `awards.quantity_unit_*` |
| E12 | Nhãn "Giá trị giải thưởng" | region label | — | Hiện | Conditional | — | static | vàng, đậm, kèm biểu tượng huy chương | hidden (khi giải không có dòng giá trị: ẩn cả nhãn lẫn dòng) | N/A |
| E13 | Dòng giá trị `{số tiền + ghi chú}` (lặp 1..n lần) | display field | — | Các dòng của giải đang chọn | Conditional | — | API field | tiền VN "15.000.000 VNĐ", EN/JA "15,000,000 VND", đậm lớn; ghi chú nhẹ đi sau, theo ngôn ngữ | hidden | binding: `award_prizes.amount_vnd`, `award_prizes.note_*` |
| E14 | Khối Sun* Kudos (nhãn "Phong trào ghi nhận", "Sun* Kudos", banner, "ĐIỂM MỚI CỦA SAA 2025" + mô tả) | region label | — | Hiện | Always | — | static | — | — | N/A |
| E15 | Chi tiết ↗ (Kudos) | button | — | Enabled | Always | Hiện "Sắp ra mắt" | static | — | — | N/A |
| E16 | Spinner tải | display field | — | Ẩn | Conditional | — | computed | — | hidden | N/A |
| E17 | Chưa có giải thưởng | message | — | Ẩn | Conditional | — | static | raw | hidden | N/A |
| E18 | Kéo xuống để tải lại | message | — | Ẩn | Conditional | — | static | raw, nhỏ | hidden | N/A |
| E19 | Popup lỗi tải ("Không tải được dữ liệu. Vui lòng thử lại.") | message | — | Ẩn | Conditional | — | static | raw | hidden | N/A |
| E20 | Đóng (trên popup lỗi) | button | — | Enabled | Conditional | Tắt popup | static | — | — | N/A |
| E21 | Thử lại (trên popup lỗi) | button | — | Enabled | Conditional | Tải lại | static | — | — | N/A |
| E22 | Chỉ báo kéo để làm mới | display field | — | Ẩn | Conditional | — | computed | — | hidden | N/A |
| E23 | Thông báo "Sắp ra mắt" | message | — | Ẩn | Conditional | — | static | raw | hidden | N/A |
| E24 | Thanh tab dưới (SAA 2025, Awards, Kudos, Profile; Awards đang chọn) | region label | — | Hiện | Always | Chuyển tab (SAA 2025, Profile); Kudos: "Sắp ra mắt" | static | — | — | N/A |
| E25 | Nền hình key-visual | image | — | Hiện | Always | — | static | trang trí | — | N/A |
| E26 | Lớp nền mờ sau header (màu nền ứng dụng, bán trong suốt, liền với lớp phủ thanh trạng thái hiện có) | display field | — | Ẩn | Conditional | — | computed | — | hidden | N/A |

Chữ EN/JA của các nhãn tĩnh do agent soạn, chờ người bản ngữ duyệt. Ô chọn ngôn ngữ trong E01 do F002 sở hữu.

## 4. User Actions

### Available Actions

| Action | Element | Trigger | Condition | Result on this screen | Source |
|--------|---------|---------|-----------|------------------------|--------|
| Mở menu chọn giải | E05 | tap | Đã có dữ liệu | Menu E06 bật ngay dưới ô, giải đang chọn được tô sáng | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsSelector.kt:49-114` |
| Chọn một giải | E06 | tap mục | Menu đang mở | Menu đóng; E05, E07 đến E13 đổi sang giải đó; màn cuộn tới khối ảnh giải E07 | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsSelector.kt:49-114`, `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsSelection.kt:16-17`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsRoute.kt:81-107` |
| Đóng menu không đổi | E06 | tap ra ngoài menu, hoặc Back hệ thống khi menu mở | Menu đang mở | Menu đóng, giải đang chọn giữ nguyên | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsSelector.kt:49-114` |
| Cuộn xem | E25 | vuốt dọc | — | Cuộn qua R2 tới R7; R1 (E01) ghim ở trên cùng, E26 hiện khi nội dung đã cuộn lên dưới header | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/PinnedHeaderScreen.kt:46-133` |
| Kéo để làm mới | E22 | kéo xuống ở đầu trang | Không đang tải | Tải lại danh sách giải; nội dung cũ vẫn hiện, chỉ có E22 (nằm ngay dưới header ghim nên thấy được) | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:82-88`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/PinnedHeaderScreen.kt:46-87` |
| Bấm Chi tiết của Kudos | E15 | tap | — | Hiện E23 "Sắp ra mắt", ở lại màn; bấm liên tiếp không xếp chồng | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:93-95`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:54` |
| Đóng popup lỗi | E20 | tap | Popup lỗi đang mở | Popup tắt; chưa có dữ liệu thì hiện E18, đã có dữ liệu thì giữ nội dung cũ | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:92-93`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsRoute.kt:76-78` |
| Thử lại | E21 | tap | Popup lỗi đang mở | Tải lại; chưa có dữ liệu thì E16 hiện, đã có dữ liệu thì chỉ E22 | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:89-90`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsRoute.kt:76-78` |

### Happy Path

1. Sunner mở màn Awards lần đầu; E16 hiện ở phần giữa trong khi header, E02, E03, E04 và khối Kudos E14 vẫn hiện.
2. Dữ liệu tải xong: E05 hiện tên giải đang chọn (giải đầu tiên, hoặc giải của thẻ vừa bấm), E07 đến E13 hiện nội dung của giải đó.
3. Sunner cuộn xuống đọc mô tả E09, số lượng E11 (ví dụ "01 Cá nhân") và giá trị E13 (ví dụ "15.000.000 VNĐ cho giải cá nhân"), rồi thấy khối Kudos E14.
4. Sunner cuộn lên, bấm E05; menu E06 bật dưới ô với 6 giải, giải đang chọn tô sáng.
5. Sunner chọn một giải khác; menu đóng, nội dung đổi và màn cuộn tới ảnh giải E07.
6. Sunner đổi ngôn ngữ ở E01; mọi chữ trên màn (tên, mô tả, đơn vị, ghi chú, tiền) đổi ngay, giải đang chọn giữ nguyên.

### Branches

| Decision point | Condition | Outcome on this screen | Source |
|----------------|-----------|------------------------|--------|
| Bước 1 (tải) | Tải lỗi lần đầu | E19 với E20, E21 hiện; phần giữa trống; E02, E03, E04, E14 vẫn hiện | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:25-34`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsRoute.kt:76-78` |
| Bước 1 (tải) | Không có giải nào | E17 hiện, không popup | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:42`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:66-74` |
| Bước 1 (tải) | Máy chủ trả 401 và phiên bị từ chối | Không popup, không lỗi riêng; hộp thoại phiên hết hạn của F001 hiện | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:103-108`, `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt:30-44` |
| Sau E20 | Chưa có dữ liệu | E18 hiện ở phần giữa; kéo để làm mới là cách tải lại | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:28`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:62-65` |
| Kéo để làm mới | Đã có nội dung | Nội dung cũ vẫn hiện; lỗi thì E19 hiện, sau E20 nội dung cũ vẫn ở đó | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:82-88`, `android/app/src/main/java/com/thanhdnv/saa/home/BlockState.kt:46-56` |
| Bước 2 | Giải có 2 dòng giá trị (Signature 2025 - Creator) | E13 lặp 2 lần: 5.000.000 cho giải cá nhân, 8.000.000 cho giải tập thể | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardDetailContent.kt:68-77` |
| Bước 2 | Giải không có dòng giá trị | Ẩn E12 và E13; không phải lỗi, không popup | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardDetailContent.kt:68-77` |
| Bước 5 | Chọn lại đúng giải đang chọn | Menu đóng, màn vẫn cuộn tới E07 | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsSelection.kt:16-17` |
| Sau làm mới, hoặc đích "Chi tiết" không còn | Giải đang chọn (hoặc giải của thẻ) không còn trong dữ liệu | Về giải đầu theo thứ tự hiển thị và cuộn lên đầu | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsSelection.kt:19-25`, `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:72-76` |

### Interaction Notes

- **Giải đang chọn gắn với giải chứ không với tên, nên đổi ngôn ngữ không làm đổi giải** — source: `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsSelection.kt:5-11`, `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:22-27`, `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:78`
- **Vào từ "Chi tiết" hoặc ABOUT AWARD luôn cuộn màn lên đầu; vào từ tab Awards lần sau giữ vị trí cuộn như lần trước trong phiên (do F001)** — source: `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsSelection.kt:13-14`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:52`
- **Header nhận mọi chạm trong vùng của nó: cuộn hay kéo để làm mới phải bắt đầu bên dưới header; header được đo cùng một lượt bố cục với trang nên vị trí cuộn đã giữ không bị kẹp** — source: `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/PinnedHeaderScreen.kt:32-43`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/PinnedHeaderScreen.kt:112-133`
- **Header chung ghim ở trên cùng: trong suốt ở đầu trang (đúng thiết kế); khi nội dung đã cuộn lên dưới header thì E26 hiện phía sau, liền với lớp phủ thanh trạng thái hiện có, để logo, ô chọn ngôn ngữ, tìm kiếm, chuông còn đọc được. Cuộn tự động (tới E07, lên đầu trang) không để header che nội dung đích** — source: clarifications.md, Session 2026-12-03 (spec gaps, Stage 1.5 Step 3); điểm lệch thiết kế đã chấp nhận

## 5. UI States

| State | Trigger | Visual Behavior | User Action Available | Source |
|-------|---------|----------------|-----------------------|--------|
| loading | Lần mở tab đầu tiên trong phiên, dữ liệu chưa về | E16 thay cho ô chọn và nội dung giải (cả hai ẩn); E01, E02, E03, E04, E14, E24 vẫn hiện | cuộn; đổi tab | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:27`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:58-61` |
| empty | Bảng giải thưởng không có dòng | Ô chọn và nội dung giải ẩn; E17 "Chưa có giải thưởng" ở phần giữa; không popup | kéo để làm mới | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:42`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:66-74` |
| error | Tải lỗi, chưa có dữ liệu | E19 với E20, E21; ô chọn và nội dung giải ẩn, phần giữa trống | Đóng, Thử lại | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:29-31`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsRoute.kt:76-78` |
| error-dismissed | Đã bấm Đóng, chưa có dữ liệu | Phần giữa trống kèm E18 | kéo để làm mới | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:28`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:62-65` |
| refreshing | Kéo để làm mới, đã có nội dung | Nội dung cũ giữ nguyên; chỉ E22 ở đầu trang | cuộn | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:33`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/PinnedHeaderScreen.kt:46-87` |
| refresh-failed | Tải lại lỗi, đã có nội dung | Nội dung cũ vẫn hiện; E19 với E20, E21; sau Đóng không rỗng, không gợi ý | Đóng, Thử lại | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:29-31`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsRoute.kt:76-78` |
| session-rejected | 401 và phiên bị từ chối | Không thêm gì trên màn; hộp thoại phiên hết hạn của F001 hiện | OK trên hộp thoại (F001) | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:103-108`, `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt:30-44` |
| scrolled | Nội dung đã cuộn lên dưới header | E01 vẫn ghim ở trên cùng; E26 hiện phía sau header; ở đầu trang E26 ẩn và header trong suốt | mọi thao tác như trạng thái hiện tại | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/PinnedHeaderScreen.kt:112-133` |
| saving | N/A — màn chỉ đọc, không gọi API ghi | — | — | N/A |
| success | Dữ liệu đã tải, có ít nhất 1 giải | E05 và nội dung giải đang chọn (E07 đến E13) hiện đủ | chọn giải, cuộn, kéo để làm mới | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:36-58`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:75-91` |

## 6. Validation & Feedback

| Element | Rule | Feedback | Trigger |
|---------|------|----------|---------|
| E19 | Tải danh sách giải thất bại (mạng hoặc máy chủ) | "Không tải được dữ liệu. Vui lòng thử lại." kèm "Đóng" và "Thử lại" | server response |
| E18 | Đã đóng popup lỗi mà chưa có dữ liệu | "Kéo xuống để tải lại" | server response |
| E17 | Tải xong và không có giải nào | "Chưa có giải thưởng" | server response |
| E15 | Tính năng của Kudos "Chi tiết" chưa làm | "Sắp ra mắt" | submit |

Chữ EN/JA của các thông báo trên do agent soạn, chờ người bản ngữ duyệt.

## 7. Conditional UI

| Condition | Type | Element(s) | Visible when | Hidden when | Notes |
|-----------|------|------------|--------------|-------------|-------|
| Nội dung giải chỉ hiện khi đã có giải để chọn | data-state | E05, E07, E08, E09, E10, E11, E12, E13 | Dữ liệu đã tải và có ít nhất 1 giải (kể cả khi đang làm mới hoặc làm mới lỗi) | Đang tải lần đầu, rỗng, lỗi chưa có dữ liệu (ô chọn cũng ẩn) | Header màn và khối Kudos không phụ thuộc điều kiện này |
| Menu chọn giải hiện khi đang mở | data-state | E06 | Sunner vừa bấm ô chọn | Sau khi chọn một giải, chạm ra ngoài hoặc Back | — |
| Spinner khi tải lần đầu | data-state | E16 | Đang tải mà chưa có dữ liệu | Có dữ liệu, rỗng hoặc lỗi | Làm mới khi đã có nội dung chỉ dùng E22, không dùng E16 |
| Trạng thái rỗng | data-state | E17 | Tải xong, 0 giải | Có giải, đang tải, lỗi | — |
| Gợi ý tải lại | data-state | E18 | Đã đóng popup lỗi mà chưa có dữ liệu | Có dữ liệu, hoặc popup lỗi đang mở | — |
| Popup lỗi tải | data-state | E19, E20, E21 | Tải lỗi (cả khi chưa có dữ liệu lẫn khi tải lại) mà phiên chưa bị xác nhận từ chối | Sau Đóng, đang tải lại, 401 đã xác nhận | Chỉ phản ánh lần tải của Awards; lỗi của event (Home) không hiện ở đây |
| Chỉ báo kéo để làm mới | data-state | E22 | Đang kéo hoặc đang làm mới | Còn lại | — |
| Dòng giá trị lặp theo dữ liệu | data-state | E13 | Mỗi dòng giá trị của giải đang chọn | Giải không có dòng nào (ẩn cả E12 và E13) | 1 dòng với 5 giải, 2 dòng với Signature 2025 - Creator |
| Thông báo "Sắp ra mắt" | data-state | E23 | Vừa bấm E15, tìm kiếm, chuông hoặc tab Kudos | Sau vài giây hoặc khi bấm lại (không xếp chồng) | Cơ chế snackbar do F003 sở hữu |
| Lớp nền mờ sau header ghim | scroll-state | E26 | Nội dung đã cuộn lên dưới header | Ở đầu trang (header trong suốt) | Hành vi do F003 định nghĩa, dùng chung với Home |

## 8. Navigation

> **D3 — the DRY statement that MUST appear verbatim in the template and the contract:**
>
> `## 8. Navigation` is the **per-screen projection** of `screen-flow.md § Screen Access Paths`.
> It is not a second source of truth. Every row here MUST be derivable from a path in
> `screen-flow.md`; every path in `screen-flow.md` touching this SCR### MUST appear here.
> Two-way consistency is a reviewer rule (`screen.nav_flow_skew`), not a Python check.
> `## 4. User Actions § Happy Path` narrative keeps its v27 scope rule unchanged: **prose still
> must not narrate cross-screen navigation**; only the § Exits *table* may name destinations.

Các đường dưới đây chưa có trong `screen-flow.md` (màn mới); chúng trở thành đường truy cập khi promote.

### Entry Points

| From | Trigger there | Condition | Source |
|------|----------------|-----------|--------|
| SCR002_Home | Bấm tab Awards trên thanh tab dưới (F001) | Giải đầu tiên được chọn, màn ở đầu trang ở lần đầu; lần sau giữ như lần trước trong phiên | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:79-90`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ShellTabMapping.kt:6-11` |
| SCR002_Home | Bấm nút ABOUT AWARD (F003) | Giải đầu tiên được chọn, cuộn lên đầu | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:43`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:56-60` |
| SCR002_Home (SCR002/REG002) | Bấm "Chi tiết ↗" trên thẻ giải | Đúng giải của thẻ được chọn, cuộn lên đầu | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:44`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:56-60` |
| SCR003_Profile | Bấm tab Awards trên thanh tab dưới (F001) | Giữ giải và vị trí cuộn như lần trước trong phiên | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:79-90`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ShellTabMapping.kt:6-11` |

### Exits

| Action | Element | Condition | Destination | Result | Source |
|--------|---------|-----------|-------------|--------|--------|
| Bấm tab SAA 2025 | E24 | — | SCR002_Home | redirect (chuyển tab) | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:79-90`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ShellTabMapping.kt:6-11` |
| Bấm tab Profile | E24 | — | SCR003_Profile | redirect (chuyển tab) | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:79-90`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ShellTabMapping.kt:6-11` |
| Back hệ thống | — | Menu chọn giải đang đóng | SCR002_Home | redirect (F001) | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:67`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellViewModel.kt:70-71` |
| Bấm tab Kudos, tìm kiếm, chuông, Kudos "Chi tiết ↗" | E24, E01, E15 | — | (stays on screen) | toast "Sắp ra mắt" | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:53-55`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:54` |
| Phiên bị từ chối khi tải | — | Server trả 401 và phiên bị xác nhận từ chối | SCR001_Login | modal hộp thoại phiên hết hạn rồi redirect (F001) | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:103-108` |

## 9. Accessibility

| Aspect | Status | Notes |
|--------|--------|-------|
| ARIA roles/labels | [EXPECTED] | Nhãn TalkBack cho ô chọn (tên giải đang chọn kèm gợi ý mở danh sách) và cho từng mục menu; ảnh giải trang trí vì tên giải đã được đọc ngay bên dưới; Kudos "Chi tiết" đọc là "Chi tiết" kèm ngữ cảnh Kudos |
| Keyboard navigation | [EXPECTED] | Thứ tự focus theo thứ tự trên xuống của màn; ô chọn và mục menu bấm được bằng bàn phím và công tắc |
| Focus management | [EXPECTED] | Mở menu thì focus vào mục đang chọn; đóng menu trả focus về ô chọn; popup lỗi giữ focus trong popup tới khi đóng |
| Screen reader compatibility | [EXPECTED] | Số lượng và giá trị đọc liền với đơn vị và ghi chú ("01 Cá nhân", "15.000.000 VNĐ cho giải cá nhân"); phần cỡ chữ lớn vẫn dùng được các điều khiển |
| Error announcement | [EXPECTED] | Popup lỗi tải được đọc khi hiện; thông báo "Sắp ra mắt" đọc qua vùng thông báo của snackbar |

## 10. Responsive Behavior

N/A — no responsive behavior found in source.
