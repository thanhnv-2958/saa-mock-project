---
status: draft
authored_by: takumi
fcode: F003
created: 2026-12-02
lang: vi
---

# SCR002_Home — Screen Spec

**Screen**: SCR002_Home: Home (MoMorph [iOS] Home, màn OuH1BUTYT0)
**Feature**: F003_HomeEventOverview
**Type**: composite
**Route**: không có nav route (app không dùng thư viện điều hướng); là tab Home của vỏ đã đăng nhập (`SignedInShellRoute` → `HomeRoute`, mã ROUTE### TBD (draft))
**Generated**: 2026-12-02

## 1. Overview

**Purpose:** Sunner đã đăng nhập dùng màn này làm điểm xuất phát: xem tình hình sự kiện SAA 2025 (đếm ngược, thời gian, địa điểm, nơi xem tường thuật), đọc giới thiệu chủ đề và Kudos, rồi đi tới các mục khác của app.
**Actors:** Sunner
**Entry Conditions:** Vừa đăng nhập thành công, hoặc mở app khi có phiên đã lưu, hoặc bấm tab "SAA 2025" hoặc Back từ màn Profile tạm.
**Exit Conditions:** Bấm tab Profile sang màn Profile tạm; bấm tab Awards, nút ABOUT AWARD hoặc "Chi tiết" của một thẻ giải sang màn Awards (SCR004_Awards); Back thoát app; phiên bị máy chủ từ chối (kể cả lúc tải dữ liệu) thì hiện hộp thoại của F001 và về Login sau khi bấm OK. Các đích chưa có không rời Home.

**Thay thế Home tạm:** Spec này thay thế bản Home tạm trước đây của `SCR002_Home` (chỉ có email và nút Logout, do F001 sở hữu). Khi promote, mã `SCR002_Home` được dùng lại cho màn này, không cấp mã SCR### mới; quyền sở hữu khung màn chuyển từ F001 sang F003_HomeEventOverview. Email, nút Logout và hai hộp thoại xác nhận đăng xuất, phiên hết hạn chuyển sang màn Profile tạm và lớp vỏ đã đăng nhập (F001), không còn nằm trên Home.

## 2. Screen Layout

### Layout Sketch

Màn dọc, vẽ tràn viền dưới thanh trạng thái hệ thống của Android, cuộn dọc và kéo xuống để làm mới. Nền hình hero trải phía sau header và hero. Header (R1) ghim ở trên cùng và không cuộn theo nội dung (F003 FR-217, đổi so với bản đã ship); trang cuộn bên dưới nó. Từ trên xuống: header (R1), hero sự kiện (R2), đoạn giới thiệu chủ đề (R3), khối Awards (R4), khối Sun* Kudos (R5). Nút nổi (R6) và thanh tab dưới (R7) cố định đè lên nội dung; thông báo "Sắp ra mắt" (R8) và popup lỗi tải (R9) hiện tạm trên cùng lớp phủ.

Quyền sở hữu vùng:
- R1 gồm một vùng con là ô chọn ngôn ngữ (R1a) do F002_DisplayLanguage sở hữu; mọi phần còn lại của R1 thuộc F003.
- R4 (khối Awards) do F004_AwardCatalog sở hữu; screen spec này chỉ chừa vùng, không mô tả bên trong. Nút Chi tiết của thẻ giải mở màn Awards (SCR004_Awards) với đúng giải của thẻ, qua vỏ F001; F004 đưa trạng thái tải của khối Awards trên Home vào popup lỗi chung R9 do F003 sở hữu (màn Awards có popup lỗi riêng).
- Khung màn, kéo để làm mới, R2, R3, R5, R6, R7, R8, R9 và mọi vùng khác thuộc F003.
- Lớp vỏ đã đăng nhập chứa màn này, trạng thái tab đang chọn và Back thuộc F001.

Mã region trong screen-list: R1a (ô chọn ngôn ngữ) = `SCR002/REG001` (F002_DisplayLanguage), R4 (khối Awards) = `SCR002/REG002` (F004_AwardCatalog). Header và thanh tab dưới (R1 và R7) được dùng chung với màn Profile tạm của F001; nút nổi (R6) chỉ có trên Home.

```
┌─────────────────────────────────────────┐
│ (thanh trạng thái hệ thống — ngoài app) │
│ R1: Header (ghim, không cuộn)           │
│   logo SAA │ [R1a ngôn ngữ: F002] 🔍 🔔 │
├─────────────────────────────────────────┤
│ R2: Hero sự kiện (nền hero phía sau)    │
│   logo ROOT FURTHER                     │
│   Coming soon                           │
│   [ DAYS ][ HOURS ][ MINUTES ]          │
│   Thời gian / Địa điểm / Tường thuật    │
│   [ABOUT AWARD]  [ABOUT KUDOS]          │
├─────────────────────────────────────────┤
│ R3: Đoạn chủ đề Root Further            │
├─────────────────────────────────────────┤
│ R4: Khối Awards (F004) — cuộn ngang     │
├─────────────────────────────────────────┤
│ R5: Khối Sun* Kudos                     │
│   banner · ĐIỂM MỚI · mô tả · [Chi tiết]│
│                           ╭────────╮    │
│ R6: Nút nổi (fixed)       │ bút / S│    │
│                           ╰────────╯    │
│ R7: Thanh tab dưới (fixed-bottom)       │
│ SAA 2025 │ Awards │ Kudos │ Profile     │
│ - - R8: snackbar "Sắp ra mắt" (tạm) - - │
│ - - R9: popup lỗi tải (tạm, hộp thoại)- │
└─────────────────────────────────────────┘
```

### Layout Regions

| Region ID | Name | Position | Scrollable | Key Components |
|-----------|------|----------|------------|----------------|
| R1 | Header (vùng con R1a ô chọn ngôn ngữ thuộc F002) | fixed-top (ghim; nền mờ khi nội dung đã cuộn) | no | `ShellHeader` (`android/app/src/main/java/com/thanhdnv/saa/ui/home/components/ShellHeader.kt:36-92`), `PinnedHeaderScreen` (`android/app/src/main/java/com/thanhdnv/saa/ui/home/components/PinnedHeaderScreen.kt:46-133`) |
| R2 | Hero sự kiện | static | no | TBD (draft) |
| R3 | Đoạn giới thiệu chủ đề | static | no | TBD (draft) |
| R4 | Khối Awards (thuộc F004) | static | no (danh sách bên trong cuộn ngang) | TBD (draft) |
| R5 | Khối Sun* Kudos | static | no | TBD (draft) |
| R6 | Nút nổi | fixed | no | TBD (draft) |
| R7 | Thanh tab dưới | fixed-bottom | no | TBD (draft) |
| R8 | Thông báo "Sắp ra mắt" | fixed (lớp phủ tạm) | no | TBD (draft) |
| R9 | Popup lỗi tải dữ liệu | fixed (hộp thoại, lớp phủ tạm) | no | TBD (draft) |

Toàn bộ nội dung R1 đến R5 nằm trong một vùng cuộn dọc duy nhất có kéo để làm mới.

## 3. UI Elements

Giá trị hiển thị (màu, cỡ chữ, khoảng cách, kích thước) lấy từ MoMorph lúc hiện thực, không đặt ở đây. Cột Cross-ref ghi số mục MoMorph tương ứng. Các nhãn tiếng Anh trong thiết kế bản VN (Coming soon, DAYS / HOURS / MINUTES, ABOUT AWARD, ABOUT KUDOS, tên bốn tab SAA 2025, Awards, Kudos, Profile) giữ nguyên tiếng Anh ở cả ba ngôn ngữ; chữ khác được dịch sang EN/JA, bản EN/JA do agent soạn, chờ người bản ngữ duyệt.

| ID | Element | Type | Required | Default | Visibility | Action | Source | Format | Empty Behavior | Cross-ref |
|----|---------|------|----------|---------|------------|--------|--------|--------|-----------------|-----------|
| E01 | Logo Sun* Annual Awards 2025 | image | — | Hiện | Always | — | static | raw | — | MoMorph 1 |
| E02 | Ô chọn ngôn ngữ (VN, cờ và mũi tên) — vùng R1a thuộc F002, không mô tả bên trong | region label | — | Ngôn ngữ đang chọn | Always | Mở popup chọn ngôn ngữ (F002) | store state | — | — | MoMorph 1 |
| E03 | Nút tìm kiếm (biểu tượng kính lúp) | button | — | Enabled | Always | Hiện "Sắp ra mắt" (E25) | static | — | — | MoMorph 1 |
| E04 | Chuông thông báo (có chấm đỏ khi cờ `hasUnread` bật) | button | — | Enabled, không có chấm đỏ | Always | Hiện "Sắp ra mắt" (E25) | static | — | hidden (chấm đỏ) | MoMorph 1 |
| E05 | Logo ROOT FURTHER (và nền hero) | image | — | Hiện | Always | — | static | raw | — | MoMorph 2.1 |
| E06 | Nhãn "Coming soon" | display field | — | Hiện | Conditional | — | static | raw | hidden | MoMorph 2 |
| E07 | Đếm ngược: ba ô DAYS, HOURS, MINUTES | display field | — | Theo thời gian còn lại | Conditional | — | computed | Hai chữ số trở lên (đủ chữ số nếu quá 99), 00 khi hết giờ, không có giây, cập nhật mỗi phút | "--" ở cả ba ô khi tải lỗi | MoMorph 2 · binding: event start time |
| E08 | Dòng "Thời gian: <ngày>" | display field | — | Ngày sự kiện | Conditional | — | API field | Ngày theo UTC+7, không có giờ: VN 26/12/2026, EN Dec 26, 2026, JA 2026年12月26日 | placeholder text (dòng để trống khi lỗi) | MoMorph 2 · binding: event start time |
| E09 | Dòng "Địa điểm: <địa điểm>" | display field | — | Địa điểm theo ngôn ngữ đang chọn | Conditional | — | API field | raw; thiếu bản dịch thì dùng VN | placeholder text (dòng để trống khi lỗi) | MoMorph 2 · binding: event venue |
| E10 | Ghi chú tường thuật trực tiếp | display field | — | Ghi chú theo ngôn ngữ đang chọn | Conditional | — | API field | raw; thiếu bản dịch thì dùng VN | placeholder text (dòng để trống khi lỗi) | MoMorph 2 · binding: event livestream note |
| E11 | Spinner của khối event (thay hàng E07 và ba dòng E08 đến E10, chỉ khi chưa có dữ liệu) | message | — | Ẩn | Conditional | — | computed | — | — | MoMorph 2 |
| E12 | Popup lỗi tải dữ liệu: thông báo, nút "Đóng", nút "Thử lại" (dùng chung cho khối event và khối Awards) | dialog | — | Ẩn | Conditional | Đóng: ẩn popup; Thử lại: tải lại phần đã lỗi | static | raw | — | clarifications.md, Session 2026-12-02 (spec gaps) |
| E13 | Gợi ý "Kéo xuống để tải lại" tại khối đã lỗi | message | — | Ẩn | Conditional | — | static | raw | — | clarifications.md, Session 2026-12-02 (spec gaps) |
| E14 | Nút ABOUT AWARD (kèm biểu tượng mũi tên) | button | — | Enabled | Always | Mở màn Awards ở giải đầu tiên (SCR004_Awards, F004) | static | nhãn đủ khi còn chỗ (padding ngang co về tối thiểu 4dp chỉ khi nhờ đó hiện đủ nhãn); ở cỡ chữ lớn giữ padding danh nghĩa và cắt nhãn bằng "…" | — | MoMorph 2.2 |
| E15 | Nút ABOUT KUDOS (kèm biểu tượng mũi tên) | button | — | Enabled | Always | Hiện "Sắp ra mắt" (E25) | static | — | — | MoMorph 2.3 |
| E16 | Đoạn mô tả chủ đề Root Further | display field | — | Văn bản cố định theo ngôn ngữ | Always | — | static | raw | — | MoMorph 3 |
| E17 | Khối Awards (nhãn, tiêu đề, danh sách thẻ cuộn ngang) — vùng R4 thuộc F004, không mô tả bên trong | region label | — | Theo F004 | Always | Theo F004 (nút Chi tiết của thẻ mở màn Awards ở đúng giải của thẻ) | — | — | — | MoMorph 4, 4.1, 4.2 |
| E18 | Giới thiệu Kudos: nhãn "Phong trào ghi nhận", tiêu đề "Sun* Kudos", nhãn "ĐIỂM MỚI CỦA SAA 2025" và đoạn mô tả (nguyên văn thiết kế) | display field | — | Văn bản cố định theo ngôn ngữ | Always | — | static | raw | — | MoMorph 5, 5.1 |
| E19 | Banner KUDOS | image | — | Hiện | Always | — | static | raw | — | MoMorph 5.2 |
| E20 | Nút Chi tiết của khối Kudos (kèm biểu tượng mũi tên) | button | — | Enabled | Always | Hiện "Sắp ra mắt" (E25) | static | — | — | MoMorph 5.3 |
| E21 | Nút nổi: phần bút và phần biểu tượng Kudos (chỉ có trên Home) | button | — | Enabled | Always | Phần bút: mở màn Viết Kudo (SCR008_WriteKudo) với form trống, như ô gửi Kudos ở tab Kudos; phần biểu tượng Kudos ("S"): mở tab Kudos (SCR005_Kudos) | static | — | — | MoMorph 6 |
| E22 | Tab SAA 2025 (đang chọn) | button | — | Đang chọn | Always | Không làm gì | static | — | — | MoMorph 7 |
| E23 | Tab Awards và tab Kudos | button | — | Enabled | Always | Tab Awards: mở màn Awards (SCR004_Awards); tab Kudos: hiện "Sắp ra mắt" (E25) | static | — | — | MoMorph 7 |
| E24 | Tab Profile | button | — | Enabled | Always | Mở màn Profile tạm (F001) | static | — | — | MoMorph 7 |
| E25 | Thông báo "Sắp ra mắt" (VN: "Sắp ra mắt" · EN: "Coming soon" · JA: bản agent soạn) | message | — | Ẩn | Conditional | Tự biến mất | static | raw | — | clarifications.md, Session 2026-12-02 |

Nội dung thông báo và popup (bản agent soạn, chờ người bản ngữ duyệt):

| Phần | VN | EN | JA |
|------|----|----|----|
| Thông báo của popup E12 | "Không tải được dữ liệu. Vui lòng thử lại." | "Couldn't load data. Please try again." | "データを読み込めませんでした。もう一度お試しください。" |
| Nút Đóng của E12 | "Đóng" | "Close" | "閉じる" |
| Nút Thử lại của E12 | "Thử lại" | "Retry" | "再試行" |
| Gợi ý E13 | "Kéo xuống để tải lại" | "Pull down to reload" | "下に引いて再読み込み" |
| Snackbar E25 | "Sắp ra mắt" | "Coming soon" | "近日公開" |

Văn bản cố định của E16 và E18: bản VN lấy nguyên văn từ thiết kế MoMorph (nội dung tiếng Anh của mục 3 trong bảng thông số chỉ để tham khảo), bản EN/JA do agent soạn.

## 4. User Actions

> **Scope:** within-screen interactions only. Cross-screen navigation belongs in `## 8. Navigation`.

### Available Actions

| Action | Element | Trigger | Condition | Result on this screen | Source |
|--------|---------|---------|-----------|------------------------|--------|
| Cuộn nội dung | R2 đến R5 | swipe dọc | — | Nội dung cuộn dưới R1; R1, R6 và R7 đứng yên; khi đã cuộn thì có lớp nền mờ sau R1 | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/PinnedHeaderScreen.kt:46-133` |
| Kéo để làm mới | R2 đến R5 | swipe xuống ở đầu trang (bên dưới header) | Không có lần tải đang chạy; header nhận mọi chạm trong vùng của nó nên cú kéo phải bắt đầu bên dưới | Tải lại cả khối event lẫn khối Awards; khi đã có dữ liệu thì chỉ hiện chỉ báo kéo để làm mới ở đầu trang và nội dung giữ nguyên; khi chưa có dữ liệu thì E11 thay hàng E07 và ba dòng E08 đến E10 | TBD (draft) |
| Mở đích chưa có | E03, E04, E15, E20, E23 (tab Kudos) | tap | — | Hiện thông báo E25; thông báo đang hiện thì không tạo thêm; vẫn ở Home | TBD (draft) |
| Mở màn Viết Kudo | E21 (phần bút) | tap | — | Mở SCR008_WriteKudo, thanh tab dưới chọn Kudos; Back, nút back và "Huỷ" của form quay về Home, gửi thành công thì ở tab Kudos (xem `## 8. Navigation`) | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellViewModel.kt#onOpenWriteKudo` |
| Chi tiết của thẻ giải | E17 | tap | Vùng R4 của F004 có thẻ giải | Mở màn Awards ở đúng giải của thẻ, cuộn lên đầu (SCR004_Awards); không có thông báo | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:44`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:56-60` |
| Mở màn Awards | E14, E23 (tab Awards) | tap | — | ABOUT AWARD: mở SCR004_Awards ở giải đầu tiên, cuộn lên đầu. Tab Awards: mở SCR004_Awards, giữ giải và vị trí cuộn đang có (lần đầu trong phiên là giải đầu tiên). Home giữ dữ liệu và vị trí cuộn | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:43`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:56-60`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:79-90` |
| Thử lại | E12 | tap | Popup đang hiện | Popup đóng; phần đã lỗi (event, awards hoặc cả hai) về trạng thái loading | TBD (draft) |
| Đóng popup | E12 | tap | Popup đang hiện | Popup ẩn; phần chưa có dữ liệu để trống ("--", dòng trống) kèm gợi ý E13; phần đang có dữ liệu cũ (làm mới thất bại) vẫn hiện dữ liệu cũ, không trống, không gợi ý | TBD (draft) |
| Bấm tab đang chọn | E22 | tap | — | Không có thay đổi, không có thông báo | TBD (draft) |
| Đổi ngôn ngữ | E02 | tap | — | Mở popup chọn ngôn ngữ của F002; chọn xong thì toàn bộ chữ của Home vẽ lại theo ngôn ngữ mới, riêng snackbar đang hiện giữ chữ cũ | TBD (draft) |

### Happy Path

1. Sunner vào Home; khối event ở R2 hiện spinner (E11) rồi hiện ba ô đếm ngược (E07), Thời gian (E08), Địa điểm (E09) và ghi chú tường thuật (E10).
2. Sunner cuộn xuống đọc đoạn chủ đề (E16), xem khối Awards (E17) và khối Kudos (E18, E19).
3. Sunner bấm tab Kudos (E23); thông báo "Sắp ra mắt" (E25) hiện rồi tự biến mất, Sunner vẫn ở Home.
4. Sunner bấm tab Profile (E24) để rời Home (xem `## 8. Navigation`).

### Branches

| Decision point | Condition | Outcome on this screen | Source |
|----------------|-----------|------------------------|--------|
| Bước 1, tải khối event | Tải lỗi hoặc không có bản ghi (không phải lỗi phiên), chưa có dữ liệu | Popup E12 hiện; sau khi Đóng, hàng E07 hiện "--", E08 đến E10 để trống và có gợi ý E13; chữ tĩnh vẫn hiện | TBD (draft) |
| Làm mới (kéo hoặc Thử lại) | Thất bại khi đang có dữ liệu | Popup E12 hiện; sau khi Đóng, dữ liệu cũ vẫn hiện, không có "--" và không có gợi ý E13 | TBD (draft) |
| Bước 1, tải khối event | Máy chủ báo phiên hết hạn | Không có popup E12; hộp thoại phiên hết hạn của F001 hiện | TBD (draft) |
| Bước 1, đếm ngược | Đã tới hoặc qua thời điểm bắt đầu | E07 hiện 00 ở cả ba ô và E06 ẩn | TBD (draft) |
| Bước 3, bấm đích chưa có | Thông báo E25 đang hiện | Không tạo thêm thông báo | TBD (draft) |

### Interaction Notes

- **Đếm ngược tự cập nhật mỗi phút mà không cần thao tác, và tính lại ngay khi app quay lại foreground** — source: TBD (draft)
- **Dữ liệu chỉ tải khi vào lớp vỏ đã đăng nhập, khi kéo để làm mới và khi Thử lại; chuyển tab Home và Profile giữ dữ liệu cùng vị trí cuộn, quay lại từ nền không tải lại** — source: TBD (draft)
- **Cả hai khối cùng lỗi thì chỉ một popup; Thử lại chỉ tải lại phần đã lỗi; lỗi mới thì popup hiện lại; làm mới thất bại khi đang có dữ liệu thì giữ dữ liệu cũ** — source: TBD (draft)
- **Đổi ngôn ngữ thì ngày, địa điểm và ghi chú tường thuật đổi theo ngay, không tải lại từ mạng** — source: TBD (draft)
- **Bấm nhanh nhiều lần vào các đích chưa có chỉ cho một thông báo** — source: TBD (draft)

## 5. UI States

> Màn này chỉ có thao tác đọc (không gửi dữ liệu), nên không có trạng thái saving.

| State | Trigger | Visual Behavior | User Action Available | Source |
|-------|---------|----------------|-----------------------|--------|
| loading | Vào lớp vỏ đã đăng nhập, hoặc Thử lại / kéo để làm mới khi chưa có dữ liệu | E11 thay hàng E07 và ba dòng E08 đến E10; logo E05 và nhãn E06 vẫn hiện; chữ tĩnh vẫn hiện | Cuộn, bấm các nút khác | TBD (draft) |
| refreshing | Kéo để làm mới hoặc Thử lại khi đã có dữ liệu | Chỉ có chỉ báo kéo để làm mới ở đầu trang; nội dung giữ nguyên, không có E11 | Cuộn, bấm các nút khác | TBD (draft) |
| error-popup | Đọc event lỗi (mất mạng, máy chủ lỗi) hoặc bảng event không có bản ghi, chưa có dữ liệu | Popup E12 hiện; phía dưới hàng E07 hiện "--" và E08 đến E10 để trống | Đóng hoặc Thử lại (E12) | TBD (draft) |
| error-dismissed | Bấm Đóng ở popup E12 khi chưa có dữ liệu | Hàng E07 hiện "--", E08 đến E10 để trống, gợi ý E13 hiện tại khối event; chữ tĩnh vẫn hiện | Kéo để làm mới | TBD (draft) |
| refresh-error-popup | Làm mới thất bại khi đang có dữ liệu | Popup E12 hiện; dữ liệu cũ vẫn hiển thị; sau khi Đóng vẫn hiện dữ liệu cũ, không E13 | Đóng hoặc Thử lại (E12) | TBD (draft) |
| empty | Bảng event không có bản ghi | Xử lý như error-popup | Như error-popup | TBD (draft) |
| success (loaded) | Đọc event thành công | E07 đến E10 hiện đủ; E06 hiện | Cuộn, kéo để làm mới, bấm các nút | TBD (draft) |
| countdown-zero | Đã tới hoặc qua thời điểm bắt đầu | E07 hiện 00 ở cả ba ô; E06 ẩn | Như success | TBD (draft) |
| session-rejected | Máy chủ báo phiên hết hạn lúc tải | Hộp thoại phiên hết hạn của F001 hiện; không có popup E12 | Theo F001 (bấm OK để về Login) | TBD (draft) |
| coming-soon | Bấm một đích chưa có | E25 hiện tạm trên cùng lớp phủ, không xếp chồng | Bấm tiếp (không tạo thêm) | TBD (draft) |
| awards-region | Theo trạng thái của F004 | Trạng thái loading, empty ("Chưa có giải thưởng") và phần trống kèm gợi ý của R4 do F004 mô tả; lỗi của R4 được đưa vào popup E12 chung | Theo F004 | TBD (draft) |

## 6. Validation & Feedback

| Element | Rule | Feedback | Trigger |
|---------|------|----------|---------|
| E12 | Dữ liệu sự kiện (và danh sách giải thưởng) phải tải được | "Không tải được dữ liệu. Vui lòng thử lại." (EN/JA xem bảng ở § 3) | server response |
| E13 | Phần đã lỗi cần được tải lại sau khi Đóng popup | "Kéo xuống để tải lại" (EN/JA xem bảng ở § 3) | submit |
| E25 | Đích bấm vào chưa có | "Sắp ra mắt" (EN/JA xem bảng ở § 3) | submit |

Màn không có ô nhập, không có kiểm tra dữ liệu người dùng.

## 7. Conditional UI

| Condition | Type | Element(s) | Visible when | Hidden when | Notes |
|-----------|------|------------|--------------|-------------|-------|
| Thông tin sự kiện đã tải xong | configuration | E07, E08, E09, E10 | Khối event ở trạng thái loaded | Chưa có dữ liệu: đang tải (thay bằng E11) hoặc lỗi (hàng E07 hiện "--", E08 đến E10 để trống) | Dữ liệu cũ vẫn hiện khi làm mới hoặc làm mới thất bại |
| Thông tin sự kiện đang tải khi chưa có dữ liệu | configuration | E11 | Đang đọc event và chưa có dữ liệu | Đã tải xong, lỗi, hoặc đang làm mới khi đã có dữ liệu cũ (khi đó chỉ có chỉ báo kéo để làm mới) | — |
| Tải lỗi (không phải phiên hết hạn) | configuration | E12 | Đọc event hoặc awards lỗi, hoặc không có bản ghi event | Chưa lỗi, đã bấm Đóng hoặc Thử lại | Hai khối cùng lỗi vẫn chỉ một popup |
| Đã Đóng popup mà khối vẫn chưa có dữ liệu | configuration | E13 | Khối ở trạng thái error-dismissed (không hiện khi đang có dữ liệu cũ) | Đang tải hoặc đã tải xong | Kéo để làm mới sẽ tải lại |
| Sự kiện chưa bắt đầu | configuration | E06 | Thời gian còn lại lớn hơn 0, hoặc khối event chưa có dữ liệu | Đã tới hoặc qua thời điểm bắt đầu | Hiện cả khi loading hoặc error |
| Có thông báo chưa đọc | feature-flag | E04 (chấm đỏ) | Cờ `hasUnread` bật | Cờ `hasUnread` tắt (giá trị hiện tại: luôn tắt) | Chưa có hệ thống thông báo nên chấm đỏ ẩn |
| Vừa bấm một đích chưa có | configuration | E25 | Từ lúc bấm tới khi tự biến mất | Còn lại | Không xếp chồng; giữ chữ cũ khi đổi ngôn ngữ |

## 8. Navigation

> Phần này là hình chiếu của `screen-flow.md § Screen Access Paths` khi file đó tồn tại; hiện chưa có, nên mọi dòng dưới đây là dự kiến và đối chiếu lại khi promote. Lớp vỏ, trạng thái tab đang chọn và Back do F001 sở hữu.

### Entry Points

| From | Trigger there | Condition | Source |
|------|----------------|-----------|--------|
| SCR001_Login | Đăng nhập thành công | — | TBD (draft) |
| external (khởi động app) | Mở app | Có phiên Supabase đã lưu (kể cả khi không có mạng) | TBD (draft) |
| SCR003_Profile (Profile tạm, F001) | Bấm tab "SAA 2025" hoặc Back | — | TBD (draft) |
| SCR004_Awards (F004) | Bấm tab "SAA 2025" hoặc Back | — | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:67`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:79-90` |

### Exits

| Action | Element | Condition | Destination | Result | Source |
|--------|---------|-----------|-------------|--------|--------|
| Mở Profile | E24 | — | SCR003_Profile (Profile tạm, F001) | redirect (chuyển màn trong cùng lớp vỏ; Home giữ dữ liệu và vị trí cuộn) | TBD (draft) |
| Mở Awards | E14, E17 (nút Chi tiết của thẻ), E23 (tab Awards) | — | SCR004_Awards (F004) | redirect (chuyển tab trong cùng lớp vỏ; Home giữ dữ liệu và vị trí cuộn) | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:43-44`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:56-60` |
| Mở đích chưa có | E03, E04, E15, E20, E23 (tab Kudos) | — | (stays on screen) | toast (thông báo "Sắp ra mắt") | TBD (draft) |
| Mở màn Viết Kudo | E21 (phần bút) | — | SCR008_WriteKudo (F007) | redirect (form là màn con của vỏ, mở trên tab Kudos; Home giữ dữ liệu và vị trí cuộn; Back, nút back hoặc "Huỷ" của form quay về Home, gửi thành công thì chuyển sang tab Kudos để thấy Kudo mới) | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellViewModel.kt#onBack`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ShellKudosNavigation.kt#onWriteKudoSent` |
| Bấm tab đang chọn | E22 | — | (stays on screen) | không có gì | TBD (draft) |
| Back | — | Đang ở Home | external (thoát app) | thoát app (do F001 xử lý) | TBD (draft) |
| Xác nhận phiên hết hạn | hộp thoại của F001 | Máy chủ từ chối phiên (lúc đang dùng hoặc lúc tải dữ liệu) | SCR001_Login | redirect (thay màn; hộp thoại và logic do F001 sở hữu, nằm ở lớp vỏ) | TBD (draft) |

## 9. Accessibility

| Aspect | Status | Notes |
|--------|--------|-------|
| ARIA roles/labels | [EXPECTED] | Nút tìm kiếm, chuông, nút nổi (hai phần), các tab, nút Chi tiết và hai nút của popup có mô tả cho TalkBack; mô tả theo ngôn ngữ đang chọn; ảnh trang trí đặt là bỏ qua |
| Keyboard navigation | [EXPECTED] | Thứ tự focus theo thứ tự đọc từ trên xuống: header, hero, đoạn chủ đề, khối Awards, khối Kudos, nút nổi, thanh tab |
| Focus management | [EXPECTED] | Popup E12 giữ focus trong hộp thoại cho tới khi đóng rồi trả focus về khối event; snackbar không cướp focus |
| Screen reader compatibility | [EXPECTED] | Ba ô đếm ngược đọc thành một câu (ví dụ "24 ngày 03 giờ 15 phút"; khi "--" đọc là chưa có dữ liệu); tab đang chọn được báo là đã chọn; gợi ý E13 đọc được |
| Error announcement | [EXPECTED] | Popup lỗi E12 và snackbar E25 được TalkBack đọc lên khi xuất hiện |

## 10. Responsive Behavior

| Breakpoint | Region / Element | Behavior | Source |
|------------|-------------------|----------|--------|
| mobile (điện thoại dọc, khung thiết kế do MoMorph quy định) | R1 đến R5 | Một cột, cuộn dọc kèm kéo để làm mới; header ghim ở trên cùng, trang cuộn dưới header; ảnh nền hero trải phía sau header và hero | TBD (draft) |
| mobile | R6, R7 | Cố định đè lên nội dung; R5 cuộn qua phía dưới chúng | TBD (draft) |
| mobile | E17 (R4) | Danh sách thẻ cuộn ngang bên trong (do F004 mô tả) | TBD (draft) |
