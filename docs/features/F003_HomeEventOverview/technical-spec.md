---
status: implemented
fcode: F003
authored_by: takumi
created: 2026-12-09
lang: vi
---

# F003_HomeEventOverview

## 1. Technical Overview

Feature dựng khung màn Home (`SCR002_Home`) cho Sunner đã đăng nhập trên app Android (Kotlin, Compose) và bảng `event` một dòng trên Supabase local. Khi Sunner vào lớp vỏ đã đăng nhập (F001), app đọc bản ghi event qua supabase-kt (PostgREST) cùng lúc với danh sách giải thưởng của F004 cho khối Awards trên Home; sau đó chỉ tải lại khi kéo để làm mới hoặc bấm Thử lại, và chuyển tab (kể cả sang Awards hoặc Kudos rồi về) không tải lại. Lỗi tải hiện trong một popup chung do feature này sở hữu (F004 đưa trạng thái tải của khối Awards trên Home vào); lỗi phiên hết hạn (401) đi vào hộp thoại của F001 thay vì popup. Nút ABOUT AWARD (A8) không còn hiện snackbar mà yêu cầu vỏ đã đăng nhập (F001) chuyển sang tab Awards với giải đầu tiên được chọn và cuộn lên đầu; màn Awards (SCR004_Awards) có lần tải riêng do F004 sở hữu, chạy ở lần đầu mở tab trong phiên, nên không đụng tới `HomeState` của Home. Ba lối vào Kudos (A9) — phần S của nút nổi, nút ABOUT KUDOS ở hero và "Chi tiết" của khối Kudos — cũng không còn hiện snackbar: chúng yêu cầu vỏ đã đăng nhập (F001) qua lambda `openKudos` chuyển sang tab Kudos, cuộn lên đầu và giữ bộ lọc Kudos đang chọn; màn Kudos (SCR005_Kudos) do F005 sở hữu và có lần tải riêng, nên Home không tải lại và `HomeState` không đổi. Phần bút của nút nổi, tìm kiếm và chuông vẫn ra "Sắp ra mắt", nay qua chỗ hiện toast chung của vỏ (F001). Giao diện Home không đổi. Header, thanh tab dưới và khối Kudos của Home được màn Awards dùng lại. Header ghim ở trên cùng, không cuộn theo nội dung *(đổi so với bản đã ship: trước đây cuộn cùng nội dung; lệch thiết kế đã chấp nhận — `FR-217`, `DEC-009`, functional § 3 D008)*. Đếm ngược tính ở phía máy mỗi phút từ thời điểm bắt đầu; ngày hiển thị theo UTC+7 và theo định dạng của ngôn ngữ đang chọn. Phần còn lại của Home (đoạn chủ đề, khối Kudos, header, nút nổi, thanh tab dưới) là nội dung tĩnh trong tài nguyên string và drawable; vùng Awards (F004) và ô chọn ngôn ngữ (F002) do feature khác sở hữu; lớp vỏ, trạng thái tab đang chọn và nút Back thuộc F001. Mã nguồn đã có; tên handler bên dưới là tên thiết kế, ánh xạ sang tên trong mã ở § 5.4; riêng A9 là hành động dự kiến, chưa có mã.

```mermaid
flowchart LR
    S[Sunner]
    subgraph CAP01[CAP-01 Event Info and Countdown]
        A1[A1 loadEvent]
        A2[A2 countdown]
        A3[A3 loadErrorAction]
    end
    subgraph CAP02[CAP-02 Home Navigation Shell and Intro Content]
        A4[A4 comingSoon]
        A5[A5 tabSelect]
        A6[A6 staticRender]
        A7[A7 pullToRefresh]
        A8[A8 openAwardsFromAboutAward]
        A9[A9 openKudosFromHome]
    end
    S --> A1
    S --> A2
    S --> A3
    S --> A4
    S --> A5
    S --> A6
    S --> A7
    S --> A8
    S --> A9
    A1 -->|read| T1[(event)]
    A2 -.->|dùng dữ liệu của A1| A1
    A3 -.->|Thử lại| A1
    A7 -.->|tải lại| A1
    A5 -.->|tab Kudos| KU[Kudos F005]
    A8 -.->|giải đầu, cuộn đầu| AW[Awards F004]
    A9 -.->|cuộn đầu, giữ bộ lọc| KU
```

## 2. Action Index

| # | Action (handler) | Method · Path | Codes | Writes | Detail |
|---|---|---|---|---|---|
| **A0** | *cross-cutting — belongs to no single action* | — | FR-001, FR-002, FR-101, FR-104, FR-601 | — | § 4.4 |
| **A1** | `EventRepository#loadEvent` *(tên thiết kế `HomeViewModel#loadEvent`)* | `GET` `/rest/v1/event` | FR-201, FR-204, FR-205, FR-206, FR-213, FR-214, FR-216, BR-002, BR-003, BR-005, BR-007, DEC-001, DEC-006, SM-001, INT-001, US001, US003 | — *(read-only)* | § 3.1 |
| **A2** | `CountdownCalculator#remaining` | — | FR-202, FR-203, BR-001, DEC-002, US002 | — *(no persistence)* | § 3.1 |
| **A3** | `HomeViewModel#onErrorRetry` / `HomeViewModel#onErrorClose` *(tên thiết kế `onLoadErrorAction`)* | — | FR-206, FR-215, BR-006, DEC-007, US003 | — *(no persistence)* | § 3.1 |
| **A4** | `ComingSoonSnackbar#show` *(tên thiết kế `onUnbuiltDestinationTapped`; kế hoạch F001: qua chỗ hiện toast chung của vỏ, tên TBD (draft))* | — | FR-401, FR-402, BR-004, DEC-003, US005 | — *(no persistence)* | § 3.2 |
| **A5** | `SignedInShellViewModel#onTabSelected` *(tên thiết kế `HomeShell#onTabSelected`)* | — | FR-102, FR-103, FR-105, FR-212, DEC-005, US006 | — *(no persistence)* | § 3.2 |
| **A6** | `HomeContent` *(tên thiết kế `HomeScreen#render`)* | — | FR-201, FR-207, FR-208, FR-209, FR-210, FR-211, FR-217, DEC-004, DEC-009, US004 | — *(no persistence)* | § 3.2 |
| **A7** | `HomeViewModel#onPullToRefresh` | — | FR-217, FR-403, BR-008, US007 | — *(no persistence)* | § 3.2 |
| **A8** | `SignedInShellRoute#openAwards` *(tên thiết kế `onAboutAwardClick`; `SignedInShellTabBody` gọi)* | — | FR-404, BR-009, DEC-008, US008 | — *(no persistence)* | § 3.2 |
| **A9** | `SignedInShellRoute#openKudos` *(planned; tên thiết kế `onOpenKudos`; `SignedInShellTabBody` và nút nổi gọi)* | — | FR-405, FR-406, BR-010, DEC-010, US009 | — *(no persistence)* | § 3.2 |

## 3. Actions

### 3.1 CAP-01 — Event Info and Countdown

#### A1 · Load event info for the hero block
`GET /rest/v1/event` → `EventRepository#loadEvent` (gọi bởi `BlockLoader` trong `HomeViewModel`)
`FR-201` `FR-204` `FR-205` `FR-206` `FR-213` `FR-214` `FR-216` `BR-002` `BR-003` `BR-005` `BR-007` `DEC-001` `DEC-006` `SM-001` `INT-001` `US001` `US003` · `SCR002_Home`

**Who** · Sunner có phiên hợp lệ; bảng chỉ đọc được khi đã đăng nhập *(gate A0 — § 4.4)*
**FE** · Khối event trong hero của `SCR002_Home` (ba ô đếm ngược, dòng Thời gian, dòng Địa điểm, ghi chú tường thuật): khi chưa có dữ liệu và đang tải thì spinner thay hàng ba ô và ba dòng (logo và nhãn "Coming soon" ở lại); khi đã có dữ liệu và đang làm mới thì nội dung giữ nguyên, chỉ có chỉ báo kéo để làm mới ở đầu trang; tải xong thì hiện nội dung mới; khi lỗi và chưa có dữ liệu thì hàng ba ô hiện "--" và ba dòng để trống cùng popup do A3 điều khiển; khi lỗi mà đang có dữ liệu thì popup hiện và dữ liệu cũ vẫn hiển thị. Phần chữ tĩnh của Home không đổi theo trạng thái này.
**Request** · không có tham số từ người dùng; SDK đính kèm phiên đăng nhập hiện tại và chỉ lấy một bản ghi
**BE** · supabase-kt đọc bảng `event` qua PostgREST; chính sách chỉ đọc cho người đã đăng nhập chạy ở phía Supabase *(A0)*. Ghép chữ và định dạng ngày theo ngôn ngữ đang chọn ngay ở phía app, không gọi lại máy chủ khi đổi ngôn ngữ. Handler này được gọi khi vào lớp vỏ đã đăng nhập, khi A3 Thử lại và khi A7 kéo để làm mới. Mỗi lần gọi, `BlockLoader` chờ `AuthRepository#awaitSessionReady` (tối đa 3 giây) trước khi đọc: nếu `false` (không còn phiên, hoặc phiên chưa nạp xong sau 3 giây) thì yêu cầu không được gửi và khối sang lỗi như mất mạng (popup A3), thay vì gửi một yêu cầu `anon` trả `200 []` rồi bị coi là "không có dòng" (lỗi cold start). `SupabaseEventRepository` chỉ ghi log số dòng nhận được khi khác 1, không ghi nội dung.
**Rule** · quyết định lúc nào tải, khối event hiện gì và lỗi đi đâu:

- **BR-007 — Dữ liệu của Home tải khi vào lớp vỏ đã đăng nhập, rồi chỉ khi kéo để làm mới hoặc Thử lại; không tải lại khi chuyển tab (kể cả sang Awards hoặc Kudos rồi về) hay khi quay lại từ nền.** Dữ liệu và vị trí cuộn nằm ở trạng thái gắn với lớp vỏ của F001 nên giữ nguyên khi chuyển Home, Profile, Awards và Kudos. Màn Awards có lần tải riêng của F004, chạy ở lần đầu mở tab Awards trong phiên (tab, ABOUT AWARD hoặc "Chi tiết" của thẻ giải); lần tải đó, popup, Thử lại và kéo để làm mới của Awards không đi qua `HomeState` và không làm đổi hai khối của Home (FR-216). Màn Kudos cũng có lần tải riêng (F005), chạy ở lần đầu mở tab Kudos trong phiên (tab, phần S của nút nổi, ABOUT KUDOS hoặc "Chi tiết" của khối Kudos), và cũng không đi qua `HomeState` (FR-406, xem A9).
- **BR-002 — Ngày sự kiện là ngày theo UTC+7 bất kể múi giờ của máy, định dạng theo ngôn ngữ, không có giờ.** Thời điểm bắt đầu là một mốc tuyệt đối; khi định dạng thì ép múi giờ UTC+7 rồi lấy ngày: VN `dd/MM/yyyy` (26/12/2026), EN `MMM d, yyyy` (Dec 26, 2026), JA `yyyy年M月d日` (2026年12月26日).
- **BR-003 — Chữ lấy từ event dùng ngôn ngữ đang chọn, thiếu thì dùng VN.** Mỗi trường địa điểm và ghi chú tường thuật có ba cột VN/EN/JA; cột trống của ngôn ngữ đang chọn thì lùi về cột VN.
- **BR-005 — Bảng event giữ đúng một dòng và app chỉ đọc dòng đó.** Không có cờ "hiện hành"; không có dòng nào được coi là lỗi (xem DEC-001).

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-001** | render | yêu cầu đọc event đang chạy và chưa có dữ liệu | spinner thay hàng ba ô đếm ngược và ba dòng thông tin; logo, "Coming soon" và chữ tĩnh vẫn hiện `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeUiMapper.kt:25-43` |
| **DEC-001** | render | yêu cầu đọc event đang chạy khi đã có dữ liệu (kéo để làm mới hoặc Thử lại) | nội dung cũ giữ nguyên, chỉ có chỉ báo kéo để làm mới ở đầu trang; không có spinner thay nội dung `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeUiMapper.kt:25-43` |
| **DEC-001** | render | yêu cầu thất bại hoặc trả về không có dòng nào, chưa có dữ liệu, popup đang mở | popup lỗi (A3); phía dưới hàng ba ô hiện "--" và ba dòng trống `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeUiMapper.kt:25-43` |
| **DEC-001** | render | yêu cầu thất bại khi đã có dữ liệu, popup đang mở | popup lỗi (A3); dữ liệu cũ vẫn hiển thị `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeUiMapper.kt:25-43` |
| **DEC-001** | render | đã bấm Đóng ở popup, chưa có dữ liệu | ba ô "--", ba dòng trống, gợi ý "Kéo xuống để tải lại" tại khối event `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeUiMapper.kt:25-43` |
| **DEC-001** | render | đã bấm Đóng ở popup, đang có dữ liệu cũ | dữ liệu cũ vẫn hiển thị; không có trạng thái trống, không có gợi ý `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeUiMapper.kt:25-43` |
| **DEC-001** | render | yêu cầu thành công | ba ô đếm ngược, Thời gian, Địa điểm, ghi chú tường thuật `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeUiMapper.kt:25-43` |
| **DEC-006** | flow | máy chủ trả 401 **và** `AuthRepository#validateSession` xác nhận phiên bị từ chối | hộp thoại phiên hết hạn của F001; không có popup lỗi tải, khối event không hiện lỗi riêng `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:118-123` |
| **DEC-006** | flow | mọi lỗi khác (mạng, máy chủ, không có dòng), kể cả 401 mà phiên chưa bị xác nhận là từ chối | popup lỗi tải qua A3 `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:118-123` |

**Result** · read-only — không ghi gì xuống DB. Người dùng thấy khối event ở một trong các trạng thái của `SM-001` (vòng đời khối event: Loading, Loaded, Refreshing, ErrorPopup, ErrorDismissed, RefreshErrorPopup — § 4.3); `INT-001` là lần đọc bảng event qua PostgREST (§ 4.5): lỗi hoặc rỗng chuyển sang ErrorPopup (chưa có dữ liệu) hoặc RefreshErrorPopup (đang có dữ liệu cũ), 401 chuyển cho F001, không tự thử lại và không có bộ nhớ đệm.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/event/SupabaseEventRepository.kt:12-43` → `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt:30-44`

---

#### A2 · Count down to the event start
`—` → `CountdownCalculator#remaining`
`FR-202` `FR-203` `BR-001` `DEC-002` `US002` · `SCR002_Home`

**Who** · Sunner đang xem Home
**FE** · Ba ô DAYS / HOURS / MINUTES và nhãn "Coming soon" trong hero; ô tự cập nhật mỗi phút mà người dùng không cần thao tác, và tính lại ngay khi app quay lại foreground. Khi khối event chưa có dữ liệu thì spinner hoặc "--" thay cho ba ô (xem A1); khi đang làm mới với dữ liệu cũ thì ba ô vẫn tiếp tục đếm theo dữ liệu cũ.
**Request** · không có yêu cầu mạng; đầu vào là thời điểm bắt đầu lấy từ A1 và giờ hiện tại của máy
**BE** · hàm thuần `CountdownCalculator#remaining` nhận (giờ hiện tại, thời điểm bắt đầu) và trả về số ngày, giờ, phút còn lại; đồng hồ được truyền vào để unit test RED-first không phụ thuộc giờ thật.
**Rule** · quyết định ba ô và nhãn "Coming soon" tại mỗi lần tính:

- **BR-001 — Còn lại = bắt đầu trừ hiện tại, tách thành ngày nguyên, giờ 0 đến 23, phút 0 đến 59, làm tròn xuống, không có giây; từ 0 trở xuống thì cả ba là 00.** Mỗi ô hiện tối thiểu hai chữ số, số ngày lớn hơn 99 hiện đủ chữ số.

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-002** | render | còn lại lớn hơn 0, hoặc khối event chưa có dữ liệu | nhãn "Coming soon" hiện; ba ô hiện giá trị còn lại (khi đã Loaded) `android/app/src/main/java/com/thanhdnv/saa/home/CountdownCalculator.kt:20-31` |
| **DEC-002** | render | còn lại bằng hoặc nhỏ hơn 0 | ba ô hiện 00; nhãn "Coming soon" ẩn `android/app/src/main/java/com/thanhdnv/saa/home/CountdownCalculator.kt:20-31` |

**Result** · read-only — không ghi gì, không gọi mạng. Người dùng thấy ba ô đổi theo từng phút và nhãn "Coming soon" biến mất khi về 0. Khi khối event chưa Loaded (A1), không tính.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/home/CountdownCalculator.kt:12-34` → `android/app/src/main/java/com/thanhdnv/saa/home/MinuteTicker.kt:11-21` → `android/app/src/main/java/com/thanhdnv/saa/home/EventDateFormatter.kt:10-23`

---

#### A3 · Handle the load-error popup (Close or Retry)
`—` → `HomeViewModel#onErrorRetry` / `HomeViewModel#onErrorClose`
`FR-206` `FR-215` `BR-006` `DEC-007` `US003` · `SCR002_Home`

**Who** · Sunner đang xem Home khi một lần tải thất bại
**FE** · Popup (dialog) hiện khi khối event hoặc khối Awards tải lỗi: một thông báo bản địa hoá (VN draft "Không tải được dữ liệu. Vui lòng thử lại.") và hai nút "Đóng", "Thử lại". Popup thuộc feature này; F004 chỉ đưa trạng thái tải của khối Awards vào. Sau khi Đóng, tại khối lỗi có gợi ý nhỏ "Kéo xuống để tải lại".
**Request** · không có yêu cầu mạng của riêng handler này; Thử lại gọi lại A1 (và phía F004 cho khối Awards)
**BE** · `HomeViewModel#onErrorRetry` chỉ tải lại các khối đang ở `BlockState.Failed` (`loadIfFailed`); `onErrorClose` đưa khối lỗi về trống kèm gợi ý (chưa có dữ liệu) hoặc giữ dữ liệu cũ (đang làm mới). Hai khối cùng lỗi thì chỉ một popup (`HomeState.showErrorPopup`): popup chỉ mở khi có khối lỗi và không còn khối nào đang tải hoặc đang làm mới, nên một khối lỗi sớm sẽ chờ khối kia xong rồi mới hiện một popup chung. Popup `LoadErrorDialog` chỉ vẽ ở tab Home và nhường hộp thoại phiên hết hạn và hộp thoại xác nhận đăng xuất (`errorPopupAllowed` trong `SignedInShellRoute`). Popup lỗi của màn Awards thuộc lần tải riêng của F004 (có thể dùng lại cùng thành phần giao diện `LoadErrorDialog`) và không đi qua `HomeState.showErrorPopup`.
**Rule** · quyết định popup gồm gì và mỗi nút làm gì:

- **BR-006 — Chỉ một popup lỗi cho cả hai khối; Thử lại chỉ tải lại phần đã lỗi; Đóng để phần lỗi trống kèm gợi ý kéo xuống; lỗi mới hiện lại popup.** Hai khối cùng lỗi thì gộp vào một popup, không hiện hai lần liên tiếp.

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-007** | interaction | chỉ khối event lỗi | một popup; Thử lại tải lại event; Đóng ẩn popup `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:82-98` |
| **DEC-007** | interaction | chỉ khối Awards lỗi | một popup (trạng thái do F004 đưa vào); Thử lại tải lại awards `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:82-98` |
| **DEC-007** | interaction | cả hai khối lỗi | một popup duy nhất; Thử lại tải lại cả hai `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:82-98` |
| **DEC-007** | interaction | bấm Đóng, phần lỗi chưa có dữ liệu | popup ẩn; ba ô "--", ba dòng trống, gợi ý "Kéo xuống để tải lại" tại khối lỗi; kéo để làm mới (A7) tải lại `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:82-98` |
| **DEC-007** | interaction | bấm Đóng, phần lỗi đang có dữ liệu cũ (làm mới thất bại) | popup ẩn; dữ liệu cũ vẫn hiển thị, không có trạng thái trống, không có gợi ý `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:82-98` |

**Result** · không ghi gì. Thử lại đưa phần lỗi về Loading (chưa có dữ liệu: spinner thay nội dung) hoặc Refreshing (đang có dữ liệu: nội dung giữ nguyên) và đóng popup; Đóng đưa phần lỗi sang ErrorDismissed (chưa có dữ liệu) hoặc về Loaded với dữ liệu cũ (RefreshErrorPopup); một lần lỗi mới (sau Thử lại hoặc sau A7) mở popup lại.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:82-98` → `android/app/src/main/java/com/thanhdnv/saa/home/BlockState.kt:46-56` → `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/LoadErrorDialog.kt:15-26`

### 3.2 CAP-02 — Home Navigation Shell and Intro Content

#### A4 · Show "Coming soon" for unbuilt destinations
`—` → `ComingSoonSnackbar#show`
`FR-401` `FR-402` `BR-004` `DEC-003` `US005` · `SCR002_Home`

**Who** · Sunner đang xem Home
**FE** · Các điểm chạm còn lại: nút tìm kiếm và chuông ở header. ABOUT AWARD (A8), tab Awards và tab Kudos (A5), ABOUT KUDOS, "Chi tiết" của khối Kudos và phần S của nút nổi (A9), phần bút của nút nổi (mở màn Viết Kudo, F007 A1), cùng "Chi tiết" của thẻ giải (vùng Awards, thuộc F004), không còn vào đây vì đã có đích thật. Kết quả là một snackbar bản địa hoá "Sắp ra mắt" (VN) / "Coming soon" (EN) / bản JA do agent soạn.
**Request** · không có yêu cầu mạng
**BE** · `SignedInShellRoute` đọc chuỗi theo ngôn ngữ đang chọn ngay lúc bấm rồi gọi `ComingSoonSnackbar#show`; cờ `showing` đặt đồng bộ nên bấm lặp (kể cả trong cùng một khung hình) không xếp hàng thêm. Kế hoạch (F001): `ComingSoonSnackbar` được thay bằng một chỗ hiện toast chung của vỏ, dùng cho "Sắp ra mắt", Copy Link và lỗi thả tim (F005, F006); trên Home chỉ còn "Sắp ra mắt" dùng chỗ này, cách chỗ hiện chung xử lý một toast mới khi toast khác đang hiện đã chốt ở F001: toast mới khác chữ thay toast đang hiện, cùng chữ bỏ qua, không hàng đợi.
**Rule** · quyết định điểm chạm nào cho ra snackbar:

- **BR-004 — Chỉ có một snackbar "Sắp ra mắt" tại một thời điểm, bấm thêm khi đang hiện thì không tạo thêm; đổi ngôn ngữ không làm đổi chữ của snackbar đang hiện.** Snackbar hiện tại được thay hoặc giữ nguyên; không có hàng đợi. Giữ nguyên cho "Sắp ra mắt" trên Home; việc định lại quy tắc "bấm khi đang hiện thì bỏ qua" cho nhiều loại toast thuộc F001.

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-003** | interaction | chạm một trong các điểm chạm ở rung FE trên | snackbar "Sắp ra mắt", ở lại Home `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ComingSoonSnackbar.kt:15-39` |
| **DEC-003** | interaction | chạm một đích đã có (tab Profile, xem A5; ô chọn ngôn ngữ, thuộc F002) | không có snackbar; đích đó tự xử lý `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ComingSoonSnackbar.kt:15-39` |
| **DEC-003** | interaction | chạm ABOUT AWARD (A8) hoặc tab Awards (A5), nay là đích đã có | không có snackbar; chuyển sang Awards `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:56-60`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ShellTabMapping.kt:6-11` |
| **DEC-003** | interaction | chạm tab Kudos (A5), ABOUT KUDOS, "Chi tiết" của khối Kudos hoặc phần S của nút nổi (A9), nay là đích đã có | không có snackbar; chuyển sang Kudos TBD (draft) |

**Result** · không ghi gì. Người dùng thấy snackbar và vẫn ở Home.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ComingSoonSnackbar.kt:15-39` → `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:53-55`

---

#### A5 · Select a bottom tab
`—` → `SignedInShellViewModel#onTabSelected` (và `SignedInShellRoute` cho tab Awards, Kudos)
`FR-102` `FR-103` `FR-105` `FR-212` `DEC-005` `US006` · `SCR002_Home`

**Who** · Sunner đang xem Home
**FE** · Thanh tab dưới cố định gồm SAA 2025 (đang chọn), Awards, Kudos, Profile; thanh này dùng chung với màn Profile tạm của F001 (tab Profile đang chọn ở đó) và với màn Awards của F004 (tab Awards đang chọn ở đó) và màn Kudos của F005 (tab Kudos đang chọn ở đó). Nhãn tab giữ tiếng Anh ở cả ba ngôn ngữ.
**Request** · không có yêu cầu mạng
**BE** · `SignedInShellRoute` nhận tab được chạm; trong mã hiện tại tab Kudos không có đích trong `ShellTabMapping` nên chuyển cho A4; kế hoạch (F001): `ShellTabMapping` ánh xạ tab Kudos sang `SelectedTab.Kudos`, nên cả bốn tab (SAA 2025, Awards, Kudos, Profile) gọi `SignedInShellViewModel#onTabSelected` của lớp vỏ đã đăng nhập (F001) và không còn tab nào chuyển cho A4. Trạng thái tab đang chọn là `SelectedTab { Home, Awards, Profile }` trong mã hiện tại (kế hoạch F001 thêm `Kudos`; không lưu, về Home khi đăng nhập hoặc mở app); giải đang chọn của Awards nằm ở `AwardsViewModel` (F004) và vị trí cuộn là `awardsScroll` của vỏ, cả hai giữ khi đổi tab; vị trí cuộn, bộ lọc và trang carousel của Kudos cũng giữ khi đổi tab bằng thanh tab dưới (F001, F005); màn Awards do F004 và màn Kudos do F005 sở hữu. Hành vi Back do F001 giữ (Back trên Awards và trên Kudos về Home); chuyển tab không tải lại dữ liệu của Home (BR-007 ở A1).
**Rule** · quyết định kết quả theo tab:

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-005** | interaction | chạm tab SAA 2025 (đang chọn) | không có gì thay đổi `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:79-90` |
| **DEC-005** | interaction | chạm tab Kudos | chuyển sang màn Kudos (giữ vị trí cuộn, bộ lọc và trang carousel của Kudos nếu đã mở trong phiên; lần đầu thì ở đầu trang, dữ liệu do F005 tải riêng); không có snackbar TBD (draft) |
| **DEC-005** | interaction | chạm tab Awards | chuyển sang màn Awards (giữ giải đang chọn và vị trí cuộn của Awards nếu đã mở trong phiên; lần đầu thì giải đầu tiên); không có snackbar `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ShellTabMapping.kt:6-18` |
| **DEC-005** | interaction | chạm tab Profile | chuyển sang Profile tạm của F001 `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:79-90` |

**Result** · không ghi gì. Bốn kết quả như bảng trên; quay lại Home thì dữ liệu và vị trí cuộn như cũ.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:79-90` → `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/ShellBottomBar.kt:44-82`

---

#### A6 · Render static Home content
`—` → `HomeContent` (composable)
`FR-201` `FR-207` `FR-208` `FR-209` `FR-210` `FR-211` `FR-217` `DEC-004` `DEC-009` `US004` · `SCR002_Home`

**Who** · Sunner đang xem Home
**FE** · Phần luôn hiện không phụ thuộc mạng: logo SAA và nút tìm kiếm, chuông ở header (header ghim ở trên cùng, không cuộn theo nội dung — `FR-217`; đổi so với bản đã ship; header nhận mọi chạm trong vùng của nó nên một cú kéo hay cuộn phải bắt đầu bên dưới header, và được đo cùng một lượt bố cục với trang nên không chớp hay bị kẹp vị trí cuộn đã khôi phục); logo ROOT FURTHER, nhãn "Coming soon", nhãn DAYS / HOURS / MINUTES, hai nút ABOUT AWARD / ABOUT KUDOS (giữ tiếng Anh); đoạn chủ đề Root Further; khối Sun* Kudos (nhãn, tiêu đề, banner, "ĐIỂM MỚI CỦA SAA 2025", đoạn mô tả giữ nguyên văn thiết kế, nút Chi tiết); nút nổi chỉ có trên Home; thanh tab dưới. Vùng Awards (F004) và ô chọn ngôn ngữ (F002) chỉ là chỗ đặt, nội dung do feature kia định nghĩa.
**Request** · không có yêu cầu mạng; chữ lấy từ tài nguyên string theo ngôn ngữ đang chọn, ảnh lấy từ drawable đóng gói trong app
**BE** · không có logic phía máy chủ.
**Rule** · quyết định chấm đỏ của chuông (`DEC-004`) và nền của header ghim theo vị trí cuộn (`DEC-009`):

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-004** | render | cờ `hasUnread` của chuông là true | chấm đỏ trên chuông `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/ShellHeader.kt:36-92` |
| **DEC-004** | render | cờ `hasUnread` là false (giá trị hiện tại, chưa có hệ thống thông báo) | chuông không có chấm đỏ `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/ShellHeader.kt:36-92` |
| **DEC-009** | render | nội dung Home đang ở đầu trang (chưa cuộn lên dưới header) | header trong suốt đúng thiết kế, không có lớp nền phía sau `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/PinnedHeaderScreen.kt:112-133` |
| **DEC-009** | render | nội dung Home đã cuộn lên dưới header | lớp nền bán trong suốt (`SCRIM_ALPHA` 0,7, màu nền ứng dụng) hiện phía sau header từ thanh trạng thái trở xuống, liền với lớp phủ thanh trạng thái hiện có `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/PinnedHeaderScreen.kt:112-133` |

**Result** · không ghi gì. Home hiện đủ nội dung tĩnh kể cả khi mất mạng.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/HomeContent.kt:26-63` → `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/PinnedHeaderScreen.kt:32-133` → `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeUiMapper.kt:25-60`

---

#### A7 · Pull down to refresh Home
`—` → `HomeViewModel#onPullToRefresh`
`FR-217` `FR-403` `BR-008` `US007` · `SCR002_Home`

**Who** · Sunner đang xem Home
**FE** · Kéo xuống ở đầu vùng cuộn của Home hiện chỉ báo làm mới ngay dưới header ghim, không bị header che (`FR-217`); một cú kéo hay cuộn phải bắt đầu bên dưới header vì header nhận mọi chạm trong vùng của nó; trong lúc làm mới khi đã có dữ liệu, chỉ có chỉ báo này hiện ở đầu trang và nội dung của cả hai khối giữ nguyên; khi chưa có dữ liệu thì khối event hiện spinner như ở A1 và khối Awards hiện spinner của F004. Thao tác này thuộc feature này và không có trên Profile tạm.
**Request** · không có yêu cầu mạng của riêng handler này; gọi A1 và gọi tải lại phía F004
**BE** · `HomeViewModel#onPullToRefresh` bỏ qua nếu có khối đang tải (hoặc chưa vào lớp vỏ, hoặc phiên đã bị từ chối), nếu không thì tải lại cả hai khối.
**Rule** · quyết định kéo xuống làm gì:

- **BR-008 — Kéo để làm mới luôn tải lại cả khối event lẫn khối Awards, kể cả khối đang ổn; bỏ qua nếu đang có lần tải chạy.** Không phân biệt trạng thái trước đó (Loaded, ErrorDismissed); nếu lần làm mới thất bại khi đang có dữ liệu thì giữ dữ liệu cũ.

**Result** · không ghi gì. Cả hai khối về Loading rồi Loaded hoặc ErrorPopup (A1, A3).
**Source:** `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:82-86` → `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/PinnedHeaderScreen.kt:46-87` → `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeRoute.kt:40-52`

---

#### A8 · Open Awards from the ABOUT AWARD button
`—` → `SignedInShellTabBody` (`onTap` → `onOpenAwards(null)`) → `SignedInShellRoute#openAwards`
`FR-404` `BR-009` `DEC-008` `US008` · `SCR002_Home`

**Who** · Sunner đang xem Home
**FE** · Nút ABOUT AWARD trong hero Home (nhãn giữ tiếng Anh ở cả ba ngôn ngữ): chạm thì app chuyển sang tab Awards, giải đầu tiên được chọn, cuộn lên đầu; không còn snackbar "Sắp ra mắt". Home không đổi nội dung; màn đích là SCR004_Awards, do F004 sở hữu.
**Request** · không có yêu cầu mạng của riêng handler này; nếu đây là lần mở đầu tiên của tab Awards trong phiên thì lần tải riêng của Awards (F004) bắt đầu từ việc mở tab
**BE** · `SignedInShellTabBody` đổi `HomeTapTarget.AboutAward` thành `onOpenAwards(null)`; lambda `openAwards` của `SignedInShellRoute` gọi `AwardsViewModel#openAt(null)` (giải đầu tiên kèm yêu cầu cuộn lên đầu, nghĩa do F004 định) rồi `SignedInShellViewModel#onTabSelected(SelectedTab.Awards)` (F001). Không gọi `HomeViewModel`, không chạm `HomeState`, nên Home giữ nguyên dữ liệu và vị trí cuộn.
**Rule** · quyết định ABOUT AWARD luôn đặt gì và có tải gì:

- **BR-009 — ABOUT AWARD luôn đưa Sunner sang Awards với giải đầu tiên được chọn và cuộn lên đầu, kể cả khi Sunner đã chọn giải khác trước đó.** Giải đang chọn chỉ được giữ khi Sunner đổi tab bằng thanh tab dưới (A5), không giữ khi vào bằng ABOUT AWARD; Home không đổi.

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-008** | flow | tab Awards chưa được mở trong phiên này | sang Awards; Awards tự tải dữ liệu riêng (F004) rồi hiện giải đầu tiên ở đầu trang; Home không tải lại `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:56-60`, `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:62-76` |
| **DEC-008** | flow | tab Awards đã được mở và đang giữ dữ liệu (kể cả đang chọn giải khác) | sang Awards; giải đầu tiên được chọn, cuộn lên đầu, không tải lại `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:56-60`, `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:62-76` |

**Result** · không ghi gì ở DB. Người dùng thấy màn Awards ở giải đầu tiên, đầu trang; quay về Home (Back hoặc tab SAA 2025) thì dữ liệu và vị trí cuộn của Home như cũ.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:43` → `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:56-60` → `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:62-76`

---

#### A9 · Open Kudos from the S button, ABOUT KUDOS and the Kudos block's "Chi tiết"
`—` → `HomeFab` (phần S) / `HomeContent` (`onTap`) → `SignedInShellTabBody` → `SignedInShellRoute#openKudos` *(planned)*
`FR-405` `FR-406` `BR-010` `DEC-010` `US009` · `SCR002_Home` `SCR005_Kudos`

**Who** · Sunner đang xem Home
**FE** · Ba điểm chạm trên Home: phần S của nút nổi (nút nổi chỉ vẽ khi đang ở Home; phần bút mở màn Viết Kudo, F007 A1), nút ABOUT KUDOS trong hero (nhãn giữ tiếng Anh ở cả ba ngôn ngữ) và nút "Chi tiết" của khối Sun* Kudos. Chạm thì app chuyển sang tab Kudos, cuộn lên đầu và giữ nguyên bộ lọc Kudos đang chọn (nếu có); không còn snackbar "Sắp ra mắt". Home không đổi giao diện: cùng ba nút, cùng vị trí, cùng nhãn. Màn đích là SCR005_Kudos, do F005 sở hữu.
**Request** · không có yêu cầu mạng của riêng handler này; nếu đây là lần mở đầu tiên của tab Kudos trong phiên thì lần tải riêng của Kudos (F005) bắt đầu từ việc mở tab
**BE** · Mã hiện tại: phần S gọi `onKudosClick = showComingSoon` (`SignedInShellRoute.kt:96`); ABOUT KUDOS (`HomeTapTarget.AboutKudos`) và "Chi tiết" (`HomeTapTarget.KudosDetail`) cùng rơi vào `onComingSoon()` trong `SignedInShellTabBody` (`:43`). Kế hoạch: `SignedInShellTabBody` đổi cả hai giá trị enum đó thành `onOpenKudos()` và nút nổi nhận `openKudos` cho phần S; lambda `openKudos` của `SignedInShellRoute` (cùng kiểu `openAwards`, do F001 cung cấp) yêu cầu cuộn lên đầu (cách yêu cầu và vị trí cuộn Kudos do vỏ giữ, F001 định — TBD (draft)) rồi gọi `SignedInShellViewModel#onTabSelected(SelectedTab.Kudos)` (F001). Không gọi `HomeViewModel`, không chạm `HomeState`. `HomeTapTarget.FabPen` và `FabKudos` là giá trị enum không dùng ở đâu, bỏ qua.
**Rule** · quyết định lối vào Kudos từ Home luôn đặt gì và có tải gì:

- **BR-010 — Ba lối vào Kudos từ Home luôn đưa Sunner sang tab Kudos ở đầu trang, giữ bộ lọc Kudos đang chọn và không đụng tới dữ liệu của Home.** Khác với đổi tab bằng thanh tab dưới (giữ cả vị trí cuộn, A5), lối vào từ Home luôn cuộn lên đầu; bộ lọc hashtag và Phòng ban giữ như cũ; Home không tải lại, `HomeState` và popup của Home không đổi; lỗi hay làm mới trên Kudos do F005 xử lý (FR-406).

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-010** | flow | tab Kudos chưa được mở trong phiên này | sang Kudos; Kudos tự tải dữ liệu riêng (F005) rồi hiện ở đầu trang, chưa có bộ lọc; Home không tải lại TBD (draft) |
| **DEC-010** | flow | tab Kudos đã được mở và đang giữ dữ liệu (kể cả đang cuộn giữa trang hoặc đang có bộ lọc) | sang Kudos; cuộn lên đầu, bộ lọc giữ nguyên, không tải lại TBD (draft) |

**Result** · không ghi gì ở DB. Người dùng thấy màn Kudos ở đầu trang; quay về Home (Back hoặc tab SAA 2025) thì dữ liệu và vị trí cuộn của Home như cũ.
**Source:** TBD (draft)

### 3.3 Edge cases

| Action | Scenario | Behavior |
|---|---|---|
| A1 | Mất mạng, máy chủ lỗi, hoặc PostgREST từ chối (không phải 401) | Khối event sang ErrorPopup; popup qua A3; không tự thử lại |
| A1 | Bảng event không có dòng nào | Cùng xử lý như lỗi tải |
| A1 · A7 | Cold start: phiên đã lưu chưa nạp xong lúc tải | `awaitSessionReady` chờ tối đa 3 giây rồi tải bình thường. Quá hạn hoặc không còn phiên: không gửi yêu cầu, hai khối sang lỗi như mất mạng (popup chung A3, không phải hộp thoại phiên hết hạn) |
| A1 | Máy chủ trả 401 | `HomeViewModel` gọi `validateSession`: phiên bị từ chối thì chuyển vào hộp thoại phiên hết hạn của F001 (không popup, không trạng thái lỗi riêng); chưa xác nhận thì popup lỗi thường |
| A3 | Lỗi tải xảy ra khi Sunner đang ở Profile, hoặc khi hộp thoại xác nhận đăng xuất đang mở | Popup chỉ vẽ ở tab Home và nhường hộp thoại của F001; hiện khi quay lại Home |
| A1 · A7 | Kéo hoặc Thử lại khi đang có lần tải chạy | Bỏ qua, chỉ một lần tải tại một thời điểm |
| A1 | Cột ngôn ngữ đang chọn của một trường bị trống | Lùi về cột VN cho trường đó |
| A1 | Múi giờ máy khác UTC+7 | Ngày vẫn là ngày theo UTC+7 |
| A1 | Chuyển tab (Home, Profile, Awards, Kudos), hoặc quay lại từ nền | Không tải lại; dữ liệu và vị trí cuộn giữ nguyên |
| A2 | Giờ hiện tại bằng hoặc qua thời điểm bắt đầu | Ba ô 00, ẩn nhãn "Coming soon" |
| A2 | Số ngày còn lại lớn hơn 99 | Ô DAYS hiện đủ chữ số |
| A2 | App quay lại foreground sau thời gian dài ở nền | Tính lại từ giờ hiện tại, không tải lại dữ liệu |
| A2 | Đồng hồ máy bị chỉnh | Kết quả đi theo đồng hồ máy; chấp nhận (RISK-01 ở functional-spec) |
| A3 | Cả hai khối cùng lỗi | Một popup chung; Thử lại tải lại cả hai |
| A3 | Lỗi mới sau khi đã Đóng popup | Popup hiện lại |
| A7 · A3 | Làm mới (kéo hoặc Thử lại) thất bại khi đang có dữ liệu | Popup hiện; sau Đóng dữ liệu cũ vẫn hiển thị, không "--", không gợi ý |
| A7 | Đang làm mới khi đã có dữ liệu | Chỉ có chỉ báo kéo để làm mới ở đầu trang; nội dung giữ nguyên, không spinner thay nội dung |
| A6 · A7 | Cuộn Home khi header ghim | Header đứng yên ở trên cùng; trong suốt ở đầu trang, có lớp nền mờ khi nội dung đã cuộn lên dưới header (`DEC-009`); chỉ báo kéo để làm mới thấy được dưới header (`FR-217`) |
| A4 · A5 | Bấm liên tiếp nhiều đích chưa có | Một snackbar duy nhất, không xếp chồng |
| A4 | Đổi ngôn ngữ khi snackbar đang hiện | Snackbar giữ chữ cũ tới khi tự biến mất |
| A5 | Bấm tab SAA 2025 đang chọn | Không làm gì |
| A5 | Bấm tab Kudos | Sang Kudos, giữ vị trí cuộn, bộ lọc và trang carousel nếu đã mở trong phiên (F001, F005); không có snackbar |
| A8 | Bấm ABOUT AWARD khi chưa mở tab Awards trong phiên | Sang Awards; Awards tải riêng rồi hiện giải đầu tiên (F004); Home không tải lại |
| A8 | Bấm ABOUT AWARD khi Awards đang giữ giải khác | Đặt lại giải đầu tiên, cuộn lên đầu, không tải lại Awards |
| A8 · A1 · A3 | Awards tải lỗi hoặc làm mới lỗi | Popup và gợi ý của Awards do F004 xử lý; `HomeState` và popup của Home không đổi |
| A8 · A5 | Back hoặc tab SAA 2025 từ Awards | Về Home, dữ liệu và vị trí cuộn của Home như cũ (Back do F001 xử lý) |
| A9 | Bấm phần S, ABOUT KUDOS hoặc "Chi tiết" khi chưa mở tab Kudos trong phiên | Sang Kudos; Kudos tải riêng rồi hiện ở đầu trang (F005); Home không tải lại |
| A9 | Bấm một trong ba nút đó khi Kudos đang giữ cuộn giữa trang và có bộ lọc | Cuộn lên đầu, giữ bộ lọc, không tải lại Kudos |
| A9 · A1 · A3 | Kudos tải lỗi hoặc làm mới lỗi | Popup và gợi ý của Kudos do F005 xử lý; `HomeState` và popup của Home không đổi |
| A9 · A5 | Back hoặc tab SAA 2025 từ Kudos | Về Home, dữ liệu và vị trí cuộn của Home như cũ (Back do F001 xử lý) |
| A9 · A4 | Snackbar "Sắp ra mắt" đang hiện (bấm bút, tìm kiếm hoặc chuông) rồi bấm phần S | Sang Kudos; snackbar do vỏ giữ nên tự biến mất theo thời gian của nó (đã chốt, xem § 5.3 mục 9) |
| A0 | Back trên Home hoặc Profile | Thoát app hoặc về Home theo F001 (A0 — § 4.4) |
| A1-A7 | Người chưa đăng nhập tới được Home | Không xảy ra: app chỉ vào Home khi có phiên; nếu gọi thẳng thì chính sách chỉ đọc từ chối (A0 — § 4.4) |

## 4. Shared Foundation

### 4.1 Components

| Component | Responsibility | Used in | File |
|---|---|---|---|
| `HomeRoute` + `HomeContent` *(tên thiết kế `HomeScreen`)* | `HomeRoute` ghép `HomeViewModel` với `HomeContent` và popup lỗi; `HomeContent` dựng khung Home (vùng Awards và ô ngôn ngữ do F004 và F002 cắm vào), bọc vùng cuộn bằng `PinnedHeaderScreen` (header ghim, `PullToRefreshBox` bên trong) | A1-A7 | `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeRoute.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/HomeContent.kt` |
| `HomeViewModel` + `BlockLoader` | Giữ `HomeState` (hai khối `BlockState` cho event và awards), tự tải khi phiên chuyển sang `SignedIn`, tải lại khi kéo hoặc Thử lại, điều khiển popup lỗi chung, hỏi `validateSession` khi 401; `BlockLoader<S, T>` chờ `awaitSessionReady` trước mỗi lần tải và được `AwardsViewModel` (F004) dùng lại; Scope Activity nên sống qua chuyển tab | A1, A3, A7 | `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt`, `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt` |
| `EventRepository` / `SupabaseEventRepository` | Đọc bản ghi event qua supabase-kt, đúng một dòng, ánh xạ sang `EventRecord` | A1 | `android/app/src/main/java/com/thanhdnv/saa/event/EventRepository.kt`, `android/app/src/main/java/com/thanhdnv/saa/event/SupabaseEventRepository.kt` |
| `CountdownCalculator` | Hàm thuần tính ngày/giờ/phút còn lại; `minuteTicks` (`MinuteTicker`) phát giờ hiện tại mỗi phút | A2 | `android/app/src/main/java/com/thanhdnv/saa/home/CountdownCalculator.kt`, `android/app/src/main/java/com/thanhdnv/saa/home/MinuteTicker.kt` |
| `LoadErrorDialog` *(tên thiết kế `LoadErrorPopup`)* | Popup lỗi tải dùng chung cho event và awards của Home, nút Đóng và Thử lại; F004 có thể dùng lại thành phần giao diện này cho lần tải riêng của Awards | A3 | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/LoadErrorDialog.kt` |
| `PinnedHeaderScreen` | Khung trang dùng chung của Home và Awards: header ghim, trang cuộn bên dưới, chỉ báo kéo để làm mới ngay dưới header, lớp nền mờ của header khi đã cuộn (`SCRIM_ALPHA` dùng chung với `StatusBarScrim`); header nhận mọi chạm trong vùng của nó; đo header cùng lượt bố cục với trang | A6, A7 | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/PinnedHeaderScreen.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/StatusBarScrim.kt` |
| `HomeActionButton` | Nút nhãn + mũi tên ra ngoài (hai nút hero ABOUT AWARD / ABOUT KUDOS, "Chi tiết" của khối Kudos và của thẻ giải): ở kiểu Filled và Outlined (hero, khối Kudos) padding ngang danh nghĩa (12 / 10dp) chỉ co xuống sàn 4dp khi việc đó cho hiện đủ nhãn; ở cỡ chữ lớn mà nhãn vẫn không vừa thì giữ padding danh nghĩa và cắt nhãn bằng "…" | A6 | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/HomeActionButton.kt` |
| `SignedInShellRoute`, `ShellHeader`, `ShellBottomBar` *(tên thiết kế `HomeShell`)* | Header và thanh tab dưới dùng chung với Profile tạm của F001; chuyển tab; snackbar `ComingSoonSnackbar`; ABOUT AWARD chuyển sang Awards qua `openAwards` (A8); ABOUT KUDOS, "Chi tiết" của khối Kudos và phần S của nút nổi chuyển sang Kudos qua `openKudos` (A9, dự kiến; lambda do F001 cung cấp); `ComingSoonSnackbar` sẽ được thay bằng chỗ hiện toast chung của vỏ (F001); `ShellHeader`, `ShellBottomBar` và `KudosSection` được màn Awards của F004 dùng lại nguyên | A4, A5, A6, A8, A9 | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/ShellHeader.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/ShellBottomBar.kt` |
| `HomeFab`, `HomeHeroSection`, `KudosSection` | Ba điểm chạm lối vào Kudos: phần S của nút nổi, nút ABOUT KUDOS ở hero, nút "Chi tiết" của khối Kudos; phần bút của nút nổi vẫn là điểm chạm "Sắp ra mắt" | A4, A6, A9 | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/HomeFab.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/HomeHeroSection.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/KudosSection.kt` |

### 4.2 Data Model

```mermaid
erDiagram
    EVENT {
        uuid id
        timestamptz start_time
        text venue_vn
        text venue_en
        text venue_ja
        text livestream_note_vn
        text livestream_note_en
        text livestream_note_ja
    }
```

#### Key Entities

| Entity | Table | Key Columns | Purpose |
|--------|-------|-------------|---------|
| Event | `event` | `id` (khoá chính), `start_time` (timestamptz), `venue_vn` / `venue_en` / `venue_ja`, `livestream_note_vn` / `livestream_note_en` / `livestream_note_ja` — tên cột đã chốt trong migration | Đúng một dòng là sự kiện SAA 2025: thời điểm bắt đầu cho đếm ngược và ngày hiển thị, địa điểm và ghi chú tường thuật theo ba ngôn ngữ; chỉ đọc với người đã đăng nhập |

#### Polymorphic Behavior

N/A — no discriminator fields in Key Entities.

### 4.3 State Management

### Event block loading lifecycle (SM-001)
**kind:** ui
**Linked FR:** FR-206
**Source:** `android/app/src/main/java/com/thanhdnv/saa/home/BlockState.kt:4-56`

```mermaid
stateDiagram-v2
    [*] --> Loading : A1 vào lớp vỏ đã đăng nhập
    Loading --> Loaded : A1 đọc thành công
    Loading --> ErrorPopup : A1 lỗi hoặc không có dòng
    Loading --> [*] : A1 401 chuyển cho F001
    ErrorPopup --> Loading : A3 Thử lại
    ErrorPopup --> ErrorDismissed : A3 Đóng
    ErrorDismissed --> Loading : A7 kéo để làm mới
    Loaded --> Refreshing : A7 kéo để làm mới
    Refreshing --> Loaded : A1 đọc thành công
    Refreshing --> RefreshErrorPopup : A1 lỗi hoặc không có dòng
    RefreshErrorPopup --> Refreshing : A3 Thử lại
    RefreshErrorPopup --> Loaded : A3 Đóng, giữ dữ liệu cũ
```

Trong mã, `BlockState` có `Idle`, `Loading`, `Loaded(data, refreshing)`, `Failed(stale)`, `Dismissed` và `SessionRejected(stale)`: Refreshing = `Loaded(refreshing = true)`, ErrorPopup = `Failed(null)`, RefreshErrorPopup = `Failed(dữ liệu cũ)`, ErrorDismissed = `Dismissed`.

Loading, ErrorPopup và ErrorDismissed là các trạng thái khi chưa có dữ liệu (spinner thay nội dung, rồi "--" kèm gợi ý). Refreshing và RefreshErrorPopup là các trạng thái khi đã có dữ liệu: nội dung cũ giữ nguyên, chỉ có chỉ báo kéo để làm mới.

**Action transitions:** guard và tác dụng phụ của từng cạnh nằm ở rung **Result** của action nêu trên cạnh (A1 § 3.1, A3 § 3.1, A7 § 3.2) — không lặp lại ở đây. A2 chỉ chạy khi trạng thái là Loaded.

### 4.4 Shared Rules

Không có luật dùng chung cho ≥2 hành động (Bin 2): mỗi BR nằm inline ở hành động duy nhất dùng nó (Bin 1).

#### Bin 3 — cross-cutting, belongs to no single action

**A0 · FR-001 / FR-002 — event nằm trong đúng một bản ghi có dữ liệu mẫu sẵn.**
Bản ghi event gồm thời điểm bắt đầu cùng địa điểm và ghi chú tường thuật cho VN/EN/JA; bảng và chính sách do migration `20261202061510_create_event_table.sql` tạo; dữ liệu mẫu nằm ở `backend/supabase/seed.sql` (bắt đầu 2026-12-26 00:00 +07), nạp khi `supabase db reset` chứ không phải bởi migration; dòng EN/JA kèm comment SQL "pending native review". Là việc của backend, không thuộc hành động nào của app.
**Source:** `backend/supabase/seed.sql:16-26` → `backend/supabase/migrations/20261202061510_create_event_table.sql:5-20`

**A0 · FR-601 — chỉ người đã đăng nhập được đọc event, không ai ghi được từ app.**
Chính sách bảo mật hàng cho vai trò authenticated chỉ có quyền select trên bảng event; không có chính sách insert, update, delete, và quyền ghi qua API bị thu hồi (REVOKE); người ẩn danh đọc được 0 dòng. Áp cho mọi lần đọc từ A1; kiểm bằng test pgTAP (`event_rls.test.sql`, 23 test).
**Source:** `backend/supabase/migrations/20261202061510_create_event_table.sql:22-34` → `backend/supabase/tests/database/event_rls.test.sql:6-99`

**A0 · FR-101 / FR-104 — Home là màn đích sau đăng nhập và Back đi theo lớp vỏ.**
Lớp vỏ đã đăng nhập (F001) chọn giữa Login và Home theo trạng thái phiên, giữ trạng thái tab đang chọn (Home, Awards hoặc Profile trong mã hiện tại, kế hoạch F001 thêm Kudos; không lưu, về Home khi đăng nhập hoặc mở app) và xử lý Back: Back trên Profile về Home, Back trên Home thoát app; Back trên Awards và (kế hoạch) Back trên Kudos cũng về Home (cùng quy tắc với Profile). Feature này cung cấp màn Home làm đích, không sở hữu logic này. Kiểm tra phiên khi quay lại foreground cũng chạy ở lớp vỏ đó và không chạy khi chỉ chuyển tab.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:39-90` → `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellViewModel.kt:63-90`

### 4.5 Algorithms & Integrations

Không có ALG-###: phép tính đếm ngược đơn giản và đã nằm gọn trong BR-001 ở A2.

### Supabase PostgREST read of the single event row (INT-001)
**Linked FR:** FR-206
**Used in:** A1
**Source:** `android/app/src/main/java/com/thanhdnv/saa/event/SupabaseEventRepository.kt:12-20`
**Type:** api-call
**Target:** Supabase PostgREST, bảng `event` (local: base URL của Supabase local trong cấu hình build hiện có của app)
**Payload:** chọn các cột của bảng event, giới hạn hai dòng (`limit(2)`) để một dòng thứ hai bị phát hiện và coi là lỗi; không gửi dữ liệu người dùng ngoài phiên đăng nhập
**Failure handling:** 401 (`LoadResult.Unauthorized`) thì `HomeViewModel` gọi `validateSession`, phiên bị từ chối mới chuyển cho hộp thoại phiên hết hạn của F001; lỗi mạng, lỗi HTTP khác, 401 chưa xác nhận hoặc không có dòng nào chuyển khối event sang ErrorPopup; không tự thử lại, không có bộ nhớ đệm; người dùng tự Thử lại hoặc kéo để làm mới.

### 4.6 Configuration

```text
EVENT_START_TIME = 2026-12-26 00:00 +07    # giá trị mẫu của cột start_time trong backend/supabase/seed.sql (A0, A2)
DISPLAY_TIME_ZONE = UTC+7                   # múi giờ cố định dùng để xác định ngày sự kiện (A1)
COUNTDOWN_TICK = mỗi phút                   # nhịp cập nhật vì không hiển thị giây (A2)
SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY      # đã có, đọc từ android/local.properties (xem architecture.md)
```

**Client behavior:** see behavior-logic.md, permissions.md, architecture.md

## 5. Verification & Technical Notes

### 5.1 Technical Verification

- **SC-001** *(A2)* Hàm tính đếm ngược trả đúng ngày/giờ/phút cho các mốc: còn nhiều ngày, đúng 0, đã qua, ranh giới phút/giờ/ngày, nhiều hơn 99 ngày; viết unit test RED-first (covers FR-202, FR-203, BR-001, DEC-002)
- **SC-002** *(A1)* Với múi giờ máy khác UTC+7, ngày hiển thị vẫn là ngày theo UTC+7 và đúng định dạng VN, EN, JA; chọn cột ngôn ngữ đúng và lùi về VN khi thiếu; unit test RED-first (covers FR-204, FR-205, BR-002, BR-003)
- **SC-003** *(A1, A3, A7)* Khối event đi đúng Loading, Loaded, Refreshing, ErrorPopup, ErrorDismissed, RefreshErrorPopup; làm mới thất bại khi đang có dữ liệu thì giữ dữ liệu cũ; không có dòng nào coi là lỗi; 401 không vào popup mà chuyển cho F001; lần tải khi đang tải bị bỏ qua; unit test RED-first với nguồn dữ liệu giả lập ở ranh giới repository (covers FR-206, FR-214, FR-215, BR-005, BR-008, DEC-001, DEC-006, SM-001)
- **SC-004** *(A3)* Logic popup: một popup duy nhất khi cả hai khối lỗi; Thử lại chỉ tải lại phần lỗi; Đóng để lại trạng thái trống kèm gợi ý; lỗi mới hiện lại popup; unit test RED-first (covers FR-206, FR-215, BR-006, DEC-007)
- **SC-005** *(A1, A5)* Tải một lần khi vào lớp vỏ; chuyển tab (kể cả sang Awards hoặc Kudos rồi về Home) và quay lại từ nền không tải lại; kéo để làm mới tải lại cả hai khối của Home; unit test RED-first (covers FR-213, FR-403, BR-007)
- **SC-006** *(A0)* pgTAP: người đã đăng nhập select được đúng một dòng event; người ẩn danh đọc 0 dòng; insert, update, delete đều bị từ chối; dữ liệu mẫu có đủ ba ngôn ngữ (covers FR-001, FR-002, FR-601)
- **SC-007** *(A4, A5, A6)* Visual-contract: tester so ảnh chụp màn hình với MoMorph ở đầu trang, cuối trang (header đứng yên khi cuộn), trạng thái đang tải, popup lỗi, trạng thái sau khi Đóng và trạng thái đếm ngược 00; kiểm snackbar không xếp chồng và giữ chữ cũ khi đổi ngôn ngữ; phần bút của nút nổi, tìm kiếm và chuông vẫn ra snackbar; giao diện Home không đổi so với bản đã duyệt sau khi ba lối vào Kudos đổi đích (covers FR-201, FR-207 đến FR-212, FR-215, FR-401, FR-402)
- **SC-009** *(A5, A8, A1)* Unit test RED-first: ABOUT AWARD đổi tab sang Awards và yêu cầu giải đầu tiên cùng cuộn lên đầu, kể cả khi trước đó đang chọn giải khác (không phải lần giữ của đổi tab); tab Awards và tab Kudos không hiện snackbar; mở Awards, lỗi hay làm mới trên Awards không làm đổi `HomeState` và không bật popup của Home. Test E2E đường Home sang Awards sang đổi giải trên thiết bị A22 do F004 sở hữu (covers FR-105, FR-216, FR-404, BR-009, DEC-003, DEC-005, DEC-008)
- **SC-011** *(A9, A4)* Unit test RED-first: phần S của nút nổi, ABOUT KUDOS và "Chi tiết" của khối Kudos đều gọi `openKudos` đúng một lần và không gọi snackbar; phần bút, tìm kiếm và chuông vẫn ra snackbar; `openKudos` chọn tab Kudos, yêu cầu cuộn lên đầu và không đặt lại bộ lọc Kudos; không đụng `HomeState`; mở Kudos hay lỗi trên Kudos không bật popup của Home. Visual-contract: tester chụp thiết bị Home (không đổi) và Kudos mở ở đầu trang từ cả ba lối vào. Đường E2E Home sang Kudos sang lọc sang thả tim trên thiết bị A22 do F005 sở hữu, F003 cung cấp lối vào phần S (covers FR-405, FR-406, BR-010, DEC-003, DEC-010)
- **SC-008** *(A5)* E2E trên thiết bị A22: Home sang Profile tạm sang Đăng xuất, và Back từ Profile về Home (đường đi do F001 sở hữu, feature này cung cấp tab Profile) (covers FR-103, FR-104)
- **SC-010** *(A6, A7)* Visual-contract: tester chụp thiết bị khi cuộn Home — header đứng yên ở trên cùng, trong suốt ở đầu trang, lớp nền mờ phía sau khi đã cuộn và liền với lớp phủ thanh trạng thái; chỉ báo kéo để làm mới thấy được dưới header. Figma không vẽ trạng thái đã cuộn nên đối chiếu theo quyết định trong clarifications.md chứ không theo ảnh Figma; Profile không đổi (covers FR-209, FR-217, DEC-009)

#### US001 *(A1)*
**Independent Test:** Mở Home với dữ liệu mẫu và xác nhận ba dòng thông tin đúng nội dung, ngôn ngữ và định dạng ngày.
**Acceptance Scenarios:**
1. **Given** bản ghi event mẫu và ngôn ngữ VN, **When** Home tải xong, **Then** hiện "Âu Cơ Art Center", ngày 26/12/2026 và ghi chú tường thuật tiếng Việt.
2. **Given** múi giờ máy là UTC-5 và ngôn ngữ EN, **When** Home hiển thị ngày, **Then** là Dec 26, 2026.

#### US002 *(A2)*
**Independent Test:** Cho hàm tính đếm ngược nhiều mốc giờ giả lập; xác nhận từng ô và việc ẩn nhãn "Coming soon".
**Acceptance Scenarios:**
1. **Given** còn 24 ngày 3 giờ 15 phút, **When** tính, **Then** ba ô là 24, 03, 15.
2. **Given** giờ hiện tại đúng bằng thời điểm bắt đầu, **When** tính, **Then** ba ô là 00 và nhãn "Coming soon" ẩn.

#### US003 *(A1, A3)*
**Independent Test:** Giả lập lỗi đọc event, Thử lại thành công, Đóng popup, và lỗi 401.
**Acceptance Scenarios:**
1. **Given** lần đọc đầu lỗi, **When** Home mở, **Then** popup hiện với Đóng và Thử lại.
2. **Given** popup đang hiện, **When** bấm Đóng, **Then** ba ô "--", ba dòng trống và gợi ý "Kéo xuống để tải lại".
3. **Given** máy chủ trả 401, **When** Home tải, **Then** hộp thoại phiên hết hạn của F001 hiện và không có popup lỗi tải.

#### US004 *(A6)*
**Independent Test:** Mở Home khi không có mạng; xác nhận đoạn chủ đề và khối Kudos vẫn hiện.
**Acceptance Scenarios:**
1. **Given** không có mạng, **When** Home mở, **Then** đoạn Root Further và khối Kudos hiện đủ.
2. **Given** Home đã cuộn xuống, **When** nhìn lên đầu màn, **Then** header vẫn ghim ở trên cùng; ở đầu trang trong suốt, đã cuộn thì có lớp nền mờ phía sau.

#### US005 *(A4)*
**Independent Test:** Chạm lần lượt từng điểm chạm chưa có đích và chạm liên tiếp.
**Acceptance Scenarios:**
1. **Given** Home đang mở, **When** chạm phần bút của nút nổi, **Then** có một snackbar "Sắp ra mắt".
2. **Given** snackbar đang hiện, **When** chạm thêm một điểm chạm khác, **Then** vẫn chỉ có một snackbar.

#### US006 *(A5)*
**Independent Test:** Chạm từng tab trên Home và quay lại.
**Acceptance Scenarios:**
1. **Given** Home đang mở, **When** chạm tab SAA 2025, **Then** không có thay đổi nào.
2. **Given** Home đã cuộn giữa trang, **When** chạm tab Profile (hoặc Awards) rồi quay lại Home, **Then** dữ liệu và vị trí cuộn như cũ, không tải lại.
3. **Given** Home đang mở, **When** chạm tab Awards, **Then** sang màn Awards và không có snackbar; chạm tab Kudos thì sang màn Kudos và cũng không có snackbar.

#### US007 *(A7)*
**Independent Test:** Kéo xuống trên Home khi đã có dữ liệu và khi đang tải.
**Acceptance Scenarios:**
1. **Given** Home đã tải xong, **When** kéo xuống, **Then** cả hai khối tải lại.
2. **Given** một lần tải đang chạy, **When** kéo xuống, **Then** không có lần tải thứ hai.
3. **Given** Home ở đầu trang, **When** kéo xuống, **Then** chỉ báo làm mới hiện ngay dưới header ghim và thấy được.

#### US008 *(A8)*
**Independent Test:** Cho vỏ đã đăng nhập ở tab Home, chạm ABOUT AWARD, rồi lặp lại sau khi giải đang chọn của Awards đã đổi; kiểm tab đang chọn, giải đang chọn, cuộn và `HomeState`.
**Acceptance Scenarios:**
1. **Given** tab Awards chưa mở trong phiên, **When** chạm ABOUT AWARD, **Then** tab Awards đang chọn, giải đầu tiên được chọn, cuộn lên đầu, không có snackbar, `HomeState` không đổi.
2. **Given** Awards đang chọn giải thứ ba, **When** về Home rồi chạm ABOUT AWARD, **Then** giải đầu tiên được chọn và cuộn lên đầu.
3. **Given** lần tải riêng của Awards lỗi, **When** về Home, **Then** `HomeState` và popup của Home không đổi.

#### US009 *(A9)*
**Independent Test:** Cho vỏ đã đăng nhập ở tab Home, chạm lần lượt phần S của nút nổi, ABOUT KUDOS và "Chi tiết" của khối Kudos (mỗi lần từ Home), cả khi Kudos đã mở trong phiên và đang cuộn giữa trang với một bộ lọc; kiểm tab đang chọn, cuộn, bộ lọc, `HomeState` và snackbar.
**Acceptance Scenarios:**
1. **Given** tab Kudos chưa mở trong phiên, **When** chạm một trong ba nút, **Then** tab Kudos đang chọn, hiện ở đầu trang, không có snackbar, `HomeState` không đổi.
2. **Given** Kudos đang cuộn giữa trang và có bộ lọc, **When** về Home rồi chạm lại một trong ba nút, **Then** Kudos cuộn lên đầu và bộ lọc giữ nguyên.
3. **Given** Home đang mở, **When** chạm phần bút của nút nổi, tìm kiếm hoặc chuông, **Then** vẫn có snackbar "Sắp ra mắt" và ở lại Home.
4. **Given** lần tải riêng của Kudos lỗi, **When** về Home, **Then** `HomeState` và popup của Home không đổi.

### 5.2 Assumptions

- *(A1, A2)* Thời điểm bắt đầu dùng cho đếm ngược là cột `start_time` của bản ghi event (dữ liệu mẫu 2026-12-26 00:00 +07), không phải hằng số trong app; clarifications.md chỉ nói thẳng "đếm tới 2026-12-26 00:00 +07" và "event có thời điểm bắt đầu".
- *(A1)* Bảng event luôn đúng một dòng (đã quyết); không có cột đánh dấu sự kiện hiện hành (YAGNI), nên app lấy dòng duy nhất.
- *(A1, A2)* Khi popup lỗi đang mở mà chưa có dữ liệu, phần event bên dưới đã ở dạng trống như sau khi Đóng ("--" ở cả ba ô); suy luận từ clarifications.md, chưa có thiết kế.
- *(A1, A7)* Làm mới thất bại khi đang có dữ liệu thì giữ dữ liệu cũ (đã quyết); trạng thái trống kèm "Kéo xuống để tải lại" chỉ dùng khi chưa có dữ liệu.
- *(A2)* Đếm ngược dựa vào đồng hồ máy; không có đồng bộ giờ với máy chủ.
- *(A4, A6)* Mọi ảnh và logo của Home được xuất từ Figma vào drawable và đóng gói trong app; không dùng thư viện tải ảnh (theo cách làm đã chọn cho ảnh giải thưởng).
- *(A8)* "Giải đầu tiên" là giải đứng đầu danh sách theo thứ tự của F004 (`sort_order`); khi Awards chưa có dữ liệu, việc chọn giải đầu diễn ra khi lần tải riêng của Awards xong (do F004 định nghĩa, suy luận từ clarifications.md, chưa có mã).
- *(A8, A5)* Header, thanh tab dưới và khối Kudos được màn Awards dùng lại nguyên nên các đích chưa xây trong đó (tìm kiếm, chuông) cũng ra "Sắp ra mắt" như trên Home; tab Kudos mở Kudos (F001) và "Chi tiết" của khối Kudos trên Awards đổi đích sang Kudos (F004 sở hữu thay đổi này); suy luận từ clarifications.md, chưa có mã.
- *(A9)* Ba lối vào chỉ mở tab Kudos, không chọn bộ lọc hay vị trí đích nào khác (không có kiểu `openAt` như Awards); clarifications.md (Session 2026-12-09, sau Study) chỉ nói "scrolled to top, filters kept"; chưa có mã.
- *(A9)* Vị trí cuộn Kudos và cách yêu cầu cuộn lên đầu do vỏ giữ (F001), cùng kiểu `awardsScroll` / `openAwards`; suy luận từ Study, chưa có mã.
- *(A4, A9)* Trên Home chỉ "Sắp ra mắt" còn dùng chỗ hiện toast; Copy Link và lỗi thả tim chỉ có trên màn Kudos (F005, F006) nên hành vi A4 trong phạm vi Home không đổi; suy luận từ clarifications.md, chưa có mã.
- *(A3, A6)* EN/JA của chữ tĩnh, snackbar, popup lỗi, gợi ý "Kéo xuống để tải lại" và dữ liệu event do agent soạn, chờ người bản ngữ duyệt (đánh dấu TODO native review trong tài nguyên string).

### 5.3 Unresolved Questions

1. ~~**Ràng buộc một dòng cho bảng event** *(A1)*~~ **Đã chốt**: ràng buộc ở mức DB bằng chỉ mục duy nhất `event_single_row` trên `((true))`; app đọc `limit(2)` và yêu cầu đúng một dòng (0 hoặc 2 dòng là lỗi tải). pgTAP kiểm dòng thứ hai bị từ chối.
2. ~~**Cơ chế tick đếm ngược** *(A2)*~~ **Đã chốt**: `minuteTicks(clock)` phát giờ hiện tại ngay rồi ở mỗi ranh giới phút; `HomeViewModel.now` dùng `stateIn(WhileSubscribed(5 giây))` nên dừng khi UI dừng thu thập và có giá trị mới khi quay lại.
3. ~~**Phạm vi ViewModel giữ dữ liệu** *(A1, A5, A7)*~~ **Đã chốt**: `HomeViewModel` có scope Activity (lấy qua `viewModel(factory = HomeViewModel.Factory)` ở `MainActivity`), nên dữ liệu sống qua chuyển tab Home ↔ Profile; trạng thái cuộn của Home do `SignedInShellRoute` giữ.
4. ~~**Hợp đồng giữa F003 và F004 cho popup chung** *(A3, A7)*~~ **Đã chốt**: không có hợp đồng giữa hai ViewModel; `HomeViewModel` giữ cả hai khối dưới dạng `BlockState` trong `HomeState`, `showErrorPopup` là một cờ chung, Thử lại gọi `loadIfFailed` cho từng khối.
5. ~~**Tên cột và kiểu dữ liệu chính thức** *(A0)*~~ **Đã chốt** trong `backend/supabase/migrations/20261202061510_create_event_table.sql`: `id uuid`, `start_time timestamptz`, `venue_vn/en/ja`, `livestream_note_vn/en/ja`; hậu tố ngôn ngữ cùng quy ước với bảng `awards` (F004).
6. ~~**Cách snackbar không xếp chồng** *(A4)*~~ **Đã chốt**: giữ snackbar đang hiện; `ComingSoonSnackbar#show` bỏ qua lần bấm mới cho tới khi cái cũ biến mất.
7. ~~**Header Home cuộn cùng nội dung hay ghim** *(A6, A7)*~~ **Đã chốt, đổi so với bản đã ship** (clarifications.md, Session 2026-12-03 spec gaps, quyết định của người dùng; thay mặc định "(4) header cuộn cùng nội dung" của plan home-screen): ghim ở trên cùng, cả Home lẫn Awards; Profile không đổi (`FR-217`, `DEC-009`, functional § 3 D008). Cách dựng (xếp lớp header trên vùng cuộn, vị trí chỉ báo kéo để làm mới, cuộn tự động không bị header che) do planner quyết khi cài đặt; làm đồng bộ với Awards (F004).

8. ~~**Trang carousel Highlight khi vào Kudos từ Home** *(A9)*~~ **Đã chốt** (clarifications.md của plan kudos-screen, Session 2026-12-09 (spec gaps, Stage 1.5 Step 3); functional § 3 D010): giữ trang đã chọn; chỉ cuộn lên đầu, bộ lọc và trang carousel giữ nguyên.
9. ~~**Snackbar "Sắp ra mắt" đang hiện khi chuyển sang Kudos** *(A4, A9)*~~ **Đã chốt** (cùng phiên; functional § 3 D011): giữ; toast do vỏ giữ nên tự mất theo thời gian của nó, như hiện tại với ABOUT AWARD.

### 5.4 Source References

Đối chiếu với mã trên nhánh `feat/home-kudos` (2026-12-09, trước khi cài đặt delta Kudos; các dòng trích dẫn đã kiểm tra còn nằm trong file). Tên thiết kế → tên trong mã: `HomeViewModel#loadEvent` → `EventRepository#loadEvent` (do `BlockLoader` gọi), `onLoadErrorAction` → `onErrorRetry` / `onErrorClose`, `onUnbuiltDestinationTapped` → `ComingSoonSnackbar#show`, `HomeScreen` → `HomeRoute` + `HomeContent`, `HomeShell` → `SignedInShellRoute`, `LoadErrorPopup` → `LoadErrorDialog`, `onAboutAwardClick` → `SignedInShellRoute#openAwards`, `onOpenKudos` → `SignedInShellRoute#openKudos` (dự kiến, chưa có mã).

| Action | Symbol | Path | Purpose |
|---|---|---|---|
| A1 | `SupabaseEventRepository#loadEvent` | `android/app/src/main/java/com/thanhdnv/saa/event/SupabaseEventRepository.kt:12-43` | Đọc đúng một dòng `event`, chọn chữ VN/EN/JA |
| A1 | `LocalizedText#pick` | `android/app/src/main/java/com/thanhdnv/saa/content/LocalizedText.kt:6-25` | Lùi về VN khi cột ngôn ngữ trống |
| A1, A3, A7 | `HomeViewModel`, `BlockLoader`, `BlockState` | `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:37-123`, `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt:17-59` | Trạng thái hai khối, chờ phiên sẵn sàng, popup chung, tải lại |
| A2 | `CountdownCalculator#remaining` | `android/app/src/main/java/com/thanhdnv/saa/home/CountdownCalculator.kt:12-34` | Ngày/giờ/phút còn lại, về 00 khi tới giờ |
| A1, A2 | `EventDateFormatter` | `android/app/src/main/java/com/thanhdnv/saa/home/EventDateFormatter.kt:10-23` | Ngày theo UTC+7, định dạng theo ngôn ngữ |
| A4 | `ComingSoonSnackbar` | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ComingSoonSnackbar.kt:15-39` | Snackbar "Sắp ra mắt", không xếp chồng |
| A5, A6 | `SignedInShellRoute`, `ShellBottomBar` | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:39-133`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:21-67` | Tab, header, FAB, hộp thoại, thân từng tab |
| A5 | `BottomTab#destination` | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ShellTabMapping.kt:6-18` | `BottomTab.Kudos -> null` (chưa có đích; F001 đổi) |
| A9 | Điểm gọi hiện tại của ba lối vào (sẽ đổi sang `openKudos`) | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:91-99`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:43`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/HomeHeroSection.kt:51-56`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/HomeContent.kt:60`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/HomeFab.kt:34-53` | Phần S → `onKudosClick = showComingSoon`; ABOUT KUDOS và "Chi tiết" → `onComingSoon()` |
| A6, A7 | `HomeContent`, `HomeUiMapper` | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/HomeContent.kt:26-63`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/PinnedHeaderScreen.kt:32-133` | Khung Home, header ghim, kéo để làm mới, ánh xạ trạng thái sang UI |
| A0 | Bảng `event`, RLS, REVOKE | `backend/supabase/migrations/20261202061510_create_event_table.sql:5-34` | Schema và chính sách chỉ đọc |
| A0 | Dữ liệu mẫu | `backend/supabase/seed.sql:16-26` | Một dòng SAA 2025 (chỉ nạp khi `supabase db reset`) |
| A0 | pgTAP | `backend/supabase/tests/database/event_rls.test.sql:6-99` | 23 test: schema, RLS, ghi bị chặn, dòng duy nhất |

#### Data Flow

```text
Vào lớp vỏ đã đăng nhập, Thử lại hoặc kéo để làm mới -> HomeViewModel/BlockLoader -> awaitSessionReady -> EventRepository#loadEvent -> supabase-kt đọc event (PostgREST + phiên đăng nhập) -> bản ghi event -> chọn chữ theo ngôn ngữ, định dạng ngày UTC+7 theo ngôn ngữ -> khối event hiện
Lỗi (không phải 401) -> popup chung (A3) -> Thử lại: tải lại phần lỗi; Đóng: "--", dòng trống, gợi ý kéo xuống
Lỗi 401 -> hộp thoại phiên hết hạn của F001 (không popup)
Chạm phần S của nút nổi, ABOUT KUDOS hoặc "Chi tiết" của khối Kudos -> SignedInShellRoute#openKudos (cuộn đầu rồi onTabSelected(Kudos), bộ lọc giữ nguyên) -> màn Kudos của F005 (lần tải riêng, không qua HomeState); Home giữ nguyên dữ liệu và vị trí cuộn
Chạm ABOUT AWARD -> SignedInShellRoute#openAwards (AwardsViewModel#openAt(null) rồi onTabSelected(Awards): giải đầu tiên, cuộn đầu) -> màn Awards của F004 (lần tải riêng, không qua HomeState); Home giữ nguyên dữ liệu và vị trí cuộn
Bản ghi event (start_time) + giờ máy -> CountdownCalculator#remaining -> ngày, giờ, phút -> ba ô đếm ngược; về 0 thì ẩn nhãn "Coming soon"
```

### 5.5 Artifact References

| Artifact | File | Codes Used | Reviewed |
|----------|------|------------|----------|
| Architecture | [architecture.md](../../system/architecture.md) | TBD (draft) | [ ] |
| Feature List | [feature-list.md](../../generated/feature-list.md) | F003 | [x] |
| Entities | TBD (draft) | TBD (draft) | [ ] |
| Screens | [functional-spec.md § 6](./functional-spec.md#6-screens) | SCR002_Home, SCR005_Kudos | [ ] |
| User Stories | TBD (draft) | TBD (draft) | [ ] |
| Permissions Matrix | TBD (draft) | TBD (draft) | [ ] |
