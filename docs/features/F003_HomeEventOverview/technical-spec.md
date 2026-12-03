---
status: implemented
fcode: F003
authored_by: takumi
created: 2026-12-02
lang: vi
---

# F003_HomeEventOverview

## 1. Technical Overview

Feature dựng khung màn Home (`SCR002_Home`) cho Sunner đã đăng nhập trên app Android (Kotlin, Compose) và bảng `event` một dòng trên Supabase local. Khi Sunner vào lớp vỏ đã đăng nhập (F001), app đọc bản ghi event qua supabase-kt (PostgREST) cùng lúc với danh sách giải thưởng của F004; sau đó chỉ tải lại khi kéo để làm mới hoặc bấm Thử lại. Lỗi tải hiện trong một popup chung do feature này sở hữu (F004 đưa trạng thái tải của nó vào); lỗi phiên hết hạn (401) đi vào hộp thoại của F001 thay vì popup. Đếm ngược tính ở phía máy mỗi phút từ thời điểm bắt đầu; ngày hiển thị theo UTC+7 và theo định dạng của ngôn ngữ đang chọn. Phần còn lại của Home (đoạn chủ đề, khối Kudos, header, nút nổi, thanh tab dưới) là nội dung tĩnh trong tài nguyên string và drawable; vùng Awards (F004) và ô chọn ngôn ngữ (F002) do feature khác sở hữu; lớp vỏ, trạng thái tab đang chọn và nút Back thuộc F001. Mã nguồn đã có; tên handler bên dưới là tên thiết kế, ánh xạ sang tên trong mã ở § 5.4.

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
    end
    S --> A1
    S --> A2
    S --> A3
    S --> A4
    S --> A5
    S --> A6
    S --> A7
    A1 -->|read| T1[(event)]
    A2 -.->|dùng dữ liệu của A1| A1
    A3 -.->|Thử lại| A1
    A7 -.->|tải lại| A1
    A5 -.->|tab Awards, Kudos| A4
```

## 2. Action Index

| # | Action (handler) | Method · Path | Codes | Writes | Detail |
|---|---|---|---|---|---|
| **A0** | *cross-cutting — belongs to no single action* | — | FR-001, FR-002, FR-101, FR-104, FR-601 | — | § 4.4 |
| **A1** | `EventRepository#loadEvent` *(tên thiết kế `HomeViewModel#loadEvent`)* | `GET` `/rest/v1/event` | FR-201, FR-204, FR-205, FR-206, FR-213, FR-214, BR-002, BR-003, BR-005, BR-007, DEC-001, DEC-006, SM-001, INT-001, US001, US003 | — *(read-only)* | § 3.1 |
| **A2** | `CountdownCalculator#remaining` | — | FR-202, FR-203, BR-001, DEC-002, US002 | — *(no persistence)* | § 3.1 |
| **A3** | `HomeViewModel#onErrorRetry` / `HomeViewModel#onErrorClose` *(tên thiết kế `onLoadErrorAction`)* | — | FR-206, FR-215, BR-006, DEC-007, US003 | — *(no persistence)* | § 3.1 |
| **A4** | `ComingSoonSnackbar#show` *(tên thiết kế `onUnbuiltDestinationTapped`)* | — | FR-401, FR-402, BR-004, DEC-003, US005 | — *(no persistence)* | § 3.2 |
| **A5** | `SignedInShellViewModel#onTabSelected` *(tên thiết kế `HomeShell#onTabSelected`)* | — | FR-102, FR-103, FR-212, DEC-005, US006 | — *(no persistence)* | § 3.2 |
| **A6** | `HomeContent` *(tên thiết kế `HomeScreen#render`)* | — | FR-201, FR-207, FR-208, FR-209, FR-210, FR-211, DEC-004, US004 | — *(no persistence)* | § 3.2 |
| **A7** | `HomeViewModel#onPullToRefresh` | — | FR-403, BR-008, US007 | — *(no persistence)* | § 3.2 |

## 3. Actions

### 3.1 CAP-01 — Event Info and Countdown

#### A1 · Load event info for the hero block
`GET /rest/v1/event` → `EventRepository#loadEvent` (gọi bởi `BlockLoader` trong `HomeViewModel`)
`FR-201` `FR-204` `FR-205` `FR-206` `FR-213` `FR-214` `BR-002` `BR-003` `BR-005` `BR-007` `DEC-001` `DEC-006` `SM-001` `INT-001` `US001` `US003` · `SCR002_Home`

**Who** · Sunner có phiên hợp lệ; bảng chỉ đọc được khi đã đăng nhập *(gate A0 — § 4.4)*
**FE** · Khối event trong hero của `SCR002_Home` (ba ô đếm ngược, dòng Thời gian, dòng Địa điểm, ghi chú tường thuật): khi chưa có dữ liệu và đang tải thì spinner thay hàng ba ô và ba dòng (logo và nhãn "Coming soon" ở lại); khi đã có dữ liệu và đang làm mới thì nội dung giữ nguyên, chỉ có chỉ báo kéo để làm mới ở đầu trang; tải xong thì hiện nội dung mới; khi lỗi và chưa có dữ liệu thì hàng ba ô hiện "--" và ba dòng để trống cùng popup do A3 điều khiển; khi lỗi mà đang có dữ liệu thì popup hiện và dữ liệu cũ vẫn hiển thị. Phần chữ tĩnh của Home không đổi theo trạng thái này.
**Request** · không có tham số từ người dùng; SDK đính kèm phiên đăng nhập hiện tại và chỉ lấy một bản ghi
**BE** · supabase-kt đọc bảng `event` qua PostgREST; chính sách chỉ đọc cho người đã đăng nhập chạy ở phía Supabase *(A0)*. Ghép chữ và định dạng ngày theo ngôn ngữ đang chọn ngay ở phía app, không gọi lại máy chủ khi đổi ngôn ngữ. Handler này được gọi khi vào lớp vỏ đã đăng nhập, khi A3 Thử lại và khi A7 kéo để làm mới.
**Rule** · quyết định lúc nào tải, khối event hiện gì và lỗi đi đâu:

- **BR-007 — Dữ liệu tải khi vào lớp vỏ đã đăng nhập, rồi chỉ khi kéo để làm mới hoặc Thử lại; không tải lại khi chuyển tab hay khi quay lại từ nền.** Dữ liệu và vị trí cuộn nằm ở trạng thái gắn với lớp vỏ của F001 nên giữ nguyên khi chuyển Home và Profile.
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
| **DEC-006** | flow | máy chủ trả 401 **và** `AuthRepository#validateSession` xác nhận phiên bị từ chối | hộp thoại phiên hết hạn của F001; không có popup lỗi tải, khối event không hiện lỗi riêng `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:111-116` |
| **DEC-006** | flow | mọi lỗi khác (mạng, máy chủ, không có dòng), kể cả 401 mà phiên chưa bị xác nhận là từ chối | popup lỗi tải qua A3 `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:111-116` |

**Result** · read-only — không ghi gì xuống DB. Người dùng thấy khối event ở một trong các trạng thái của `SM-001` (vòng đời khối event: Loading, Loaded, Refreshing, ErrorPopup, ErrorDismissed, RefreshErrorPopup — § 4.3); `INT-001` là lần đọc bảng event qua PostgREST (§ 4.5): lỗi hoặc rỗng chuyển sang ErrorPopup (chưa có dữ liệu) hoặc RefreshErrorPopup (đang có dữ liệu cũ), 401 chuyển cho F001, không tự thử lại và không có bộ nhớ đệm.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/event/SupabaseEventRepository.kt:11-36` → `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt:26-39`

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
**BE** · `HomeViewModel#onErrorRetry` chỉ tải lại các khối đang ở `BlockState.Failed` (`loadIfFailed`); `onErrorClose` đưa khối lỗi về trống kèm gợi ý (chưa có dữ liệu) hoặc giữ dữ liệu cũ (đang làm mới). Hai khối cùng lỗi thì chỉ một popup (`HomeState.showErrorPopup`): popup chỉ mở khi có khối lỗi và không còn khối nào đang tải hoặc đang làm mới, nên một khối lỗi sớm sẽ chờ khối kia xong rồi mới hiện một popup chung. Popup `LoadErrorDialog` chỉ vẽ ở tab Home và nhường hộp thoại phiên hết hạn và hộp thoại xác nhận đăng xuất (`errorPopupAllowed` trong `SignedInShellRoute`).
**Rule** · quyết định popup gồm gì và mỗi nút làm gì:

- **BR-006 — Chỉ một popup lỗi cho cả hai khối; Thử lại chỉ tải lại phần đã lỗi; Đóng để phần lỗi trống kèm gợi ý kéo xuống; lỗi mới hiện lại popup.** Hai khối cùng lỗi thì gộp vào một popup, không hiện hai lần liên tiếp.

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-007** | interaction | chỉ khối event lỗi | một popup; Thử lại tải lại event; Đóng ẩn popup `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:82-91` |
| **DEC-007** | interaction | chỉ khối Awards lỗi | một popup (trạng thái do F004 đưa vào); Thử lại tải lại awards `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:82-91` |
| **DEC-007** | interaction | cả hai khối lỗi | một popup duy nhất; Thử lại tải lại cả hai `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:82-91` |
| **DEC-007** | interaction | bấm Đóng, phần lỗi chưa có dữ liệu | popup ẩn; ba ô "--", ba dòng trống, gợi ý "Kéo xuống để tải lại" tại khối lỗi; kéo để làm mới (A7) tải lại `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:82-91` |
| **DEC-007** | interaction | bấm Đóng, phần lỗi đang có dữ liệu cũ (làm mới thất bại) | popup ẩn; dữ liệu cũ vẫn hiển thị, không có trạng thái trống, không có gợi ý `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:82-91` |

**Result** · không ghi gì. Thử lại đưa phần lỗi về Loading (chưa có dữ liệu: spinner thay nội dung) hoặc Refreshing (đang có dữ liệu: nội dung giữ nguyên) và đóng popup; Đóng đưa phần lỗi sang ErrorDismissed (chưa có dữ liệu) hoặc về Loaded với dữ liệu cũ (RefreshErrorPopup); một lần lỗi mới (sau Thử lại hoặc sau A7) mở popup lại.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:82-91` → `android/app/src/main/java/com/thanhdnv/saa/home/BlockState.kt:46-56` → `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/LoadErrorDialog.kt:15-26`

### 3.2 CAP-02 — Home Navigation Shell and Intro Content

#### A4 · Show "Coming soon" for unbuilt destinations
`—` → `ComingSoonSnackbar#show`
`FR-401` `FR-402` `BR-004` `DEC-003` `US005` · `SCR002_Home`

**Who** · Sunner đang xem Home
**FE** · Các điểm chạm: ABOUT AWARD, ABOUT KUDOS, Chi tiết của khối Kudos, Chi tiết của thẻ giải (vùng Awards, F004 chỉ gọi lại cơ chế này), hai phần của nút nổi, nút tìm kiếm và chuông ở header; tab Awards và Kudos đi qua A5 rồi vào đây. Kết quả là một snackbar bản địa hoá "Sắp ra mắt" (VN) / "Coming soon" (EN) / bản JA do agent soạn.
**Request** · không có yêu cầu mạng
**BE** · `SignedInShellRoute` đọc chuỗi theo ngôn ngữ đang chọn ngay lúc bấm rồi gọi `ComingSoonSnackbar#show`; cờ `showing` đặt đồng bộ nên bấm lặp (kể cả trong cùng một khung hình) không xếp hàng thêm.
**Rule** · quyết định điểm chạm nào cho ra snackbar:

- **BR-004 — Chỉ có một snackbar "Sắp ra mắt" tại một thời điểm, bấm thêm khi đang hiện thì không tạo thêm; đổi ngôn ngữ không làm đổi chữ của snackbar đang hiện.** Snackbar hiện tại được thay hoặc giữ nguyên; không có hàng đợi.

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-003** | interaction | chạm một trong các điểm chạm ở rung FE trên | snackbar "Sắp ra mắt", ở lại Home `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ComingSoonSnackbar.kt:15-39` |
| **DEC-003** | interaction | chạm một đích đã có (tab Profile, xem A5; ô chọn ngôn ngữ, thuộc F002) | không có snackbar; đích đó tự xử lý `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ComingSoonSnackbar.kt:15-39` |

**Result** · không ghi gì. Người dùng thấy snackbar và vẫn ở Home.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ComingSoonSnackbar.kt:15-39` → `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:51-53`

---

#### A5 · Select a bottom tab
`—` → `SignedInShellViewModel#onTabSelected` (và `SignedInShellRoute` cho tab Awards, Kudos)
`FR-102` `FR-103` `FR-212` `DEC-005` `US006` · `SCR002_Home`

**Who** · Sunner đang xem Home
**FE** · Thanh tab dưới cố định gồm SAA 2025 (đang chọn), Awards, Kudos, Profile; thanh này dùng chung với màn Profile tạm của F001 (tab Profile đang chọn ở đó). Nhãn tab giữ tiếng Anh ở cả ba ngôn ngữ.
**Request** · không có yêu cầu mạng
**BE** · `SignedInShellRoute` nhận tab được chạm; tab Awards và Kudos chuyển cho A4; tab Profile và SAA 2025 gọi `SignedInShellViewModel#onTabSelected` của lớp vỏ đã đăng nhập (F001). Trạng thái tab đang chọn (Home hoặc Profile, không lưu, về Home khi đăng nhập hoặc mở app) và hành vi Back do F001 giữ; chuyển tab không tải lại dữ liệu (BR-007 ở A1).
**Rule** · quyết định kết quả theo tab:

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-005** | interaction | chạm tab SAA 2025 (đang chọn) | không có gì thay đổi `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:72-85` |
| **DEC-005** | interaction | chạm tab Awards hoặc Kudos | snackbar "Sắp ra mắt" (qua A4) `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:72-85` |
| **DEC-005** | interaction | chạm tab Profile | chuyển sang Profile tạm của F001 `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:72-85` |

**Result** · không ghi gì. Ba kết quả như bảng trên; quay lại Home thì dữ liệu và vị trí cuộn như cũ.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:72-85` → `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/ShellBottomBar.kt:44-82`

---

#### A6 · Render static Home content
`—` → `HomeContent` (composable)
`FR-201` `FR-207` `FR-208` `FR-209` `FR-210` `FR-211` `DEC-004` `US004` · `SCR002_Home`

**Who** · Sunner đang xem Home
**FE** · Phần luôn hiện không phụ thuộc mạng: logo SAA và nút tìm kiếm, chuông ở header (header cuộn cùng nội dung); logo ROOT FURTHER, nhãn "Coming soon", nhãn DAYS / HOURS / MINUTES, hai nút ABOUT AWARD / ABOUT KUDOS (giữ tiếng Anh); đoạn chủ đề Root Further; khối Sun* Kudos (nhãn, tiêu đề, banner, "ĐIỂM MỚI CỦA SAA 2025", đoạn mô tả giữ nguyên văn thiết kế, nút Chi tiết); nút nổi chỉ có trên Home; thanh tab dưới. Vùng Awards (F004) và ô chọn ngôn ngữ (F002) chỉ là chỗ đặt, nội dung do feature kia định nghĩa.
**Request** · không có yêu cầu mạng; chữ lấy từ tài nguyên string theo ngôn ngữ đang chọn, ảnh lấy từ drawable đóng gói trong app
**BE** · không có logic phía máy chủ.
**Rule** · quyết định chấm đỏ của chuông:

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-004** | render | cờ `hasUnread` của chuông là true | chấm đỏ trên chuông `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/ShellHeader.kt:36-92` |
| **DEC-004** | render | cờ `hasUnread` là false (giá trị hiện tại, chưa có hệ thống thông báo) | chuông không có chấm đỏ `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/ShellHeader.kt:36-92` |

**Result** · không ghi gì. Home hiện đủ nội dung tĩnh kể cả khi mất mạng.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/HomeContent.kt:38-90` → `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeUiMapper.kt:25-60`

---

#### A7 · Pull down to refresh Home
`—` → `HomeViewModel#onPullToRefresh`
`FR-403` `BR-008` `US007` · `SCR002_Home`

**Who** · Sunner đang xem Home
**FE** · Kéo xuống ở đầu vùng cuộn của Home hiện chỉ báo làm mới; trong lúc làm mới khi đã có dữ liệu, chỉ có chỉ báo này hiện ở đầu trang và nội dung của cả hai khối giữ nguyên; khi chưa có dữ liệu thì khối event hiện spinner như ở A1 và khối Awards hiện spinner của F004. Thao tác này thuộc feature này và không có trên Profile tạm.
**Request** · không có yêu cầu mạng của riêng handler này; gọi A1 và gọi tải lại phía F004
**BE** · `HomeViewModel#onPullToRefresh` bỏ qua nếu có khối đang tải (hoặc chưa vào lớp vỏ, hoặc phiên đã bị từ chối), nếu không thì tải lại cả hai khối.
**Rule** · quyết định kéo xuống làm gì:

- **BR-008 — Kéo để làm mới luôn tải lại cả khối event lẫn khối Awards, kể cả khối đang ổn; bỏ qua nếu đang có lần tải chạy.** Không phân biệt trạng thái trước đó (Loaded, ErrorDismissed); nếu lần làm mới thất bại khi đang có dữ liệu thì giữ dữ liệu cũ.

**Result** · không ghi gì. Cả hai khối về Loading rồi Loaded hoặc ErrorPopup (A1, A3).
**Source:** `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:76-80` → `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeRoute.kt:40-52`

### 3.3 Edge cases

| Action | Scenario | Behavior |
|---|---|---|
| A1 | Mất mạng, máy chủ lỗi, hoặc PostgREST từ chối (không phải 401) | Khối event sang ErrorPopup; popup qua A3; không tự thử lại |
| A1 | Bảng event không có dòng nào | Cùng xử lý như lỗi tải |
| A1 | Máy chủ trả 401 | `HomeViewModel` gọi `validateSession`: phiên bị từ chối thì chuyển vào hộp thoại phiên hết hạn của F001 (không popup, không trạng thái lỗi riêng); chưa xác nhận thì popup lỗi thường |
| A3 | Lỗi tải xảy ra khi Sunner đang ở Profile, hoặc khi hộp thoại xác nhận đăng xuất đang mở | Popup chỉ vẽ ở tab Home và nhường hộp thoại của F001; hiện khi quay lại Home |
| A1 · A7 | Kéo hoặc Thử lại khi đang có lần tải chạy | Bỏ qua, chỉ một lần tải tại một thời điểm |
| A1 | Cột ngôn ngữ đang chọn của một trường bị trống | Lùi về cột VN cho trường đó |
| A1 | Múi giờ máy khác UTC+7 | Ngày vẫn là ngày theo UTC+7 |
| A1 | Chuyển tab Home và Profile, hoặc quay lại từ nền | Không tải lại; dữ liệu và vị trí cuộn giữ nguyên |
| A2 | Giờ hiện tại bằng hoặc qua thời điểm bắt đầu | Ba ô 00, ẩn nhãn "Coming soon" |
| A2 | Số ngày còn lại lớn hơn 99 | Ô DAYS hiện đủ chữ số |
| A2 | App quay lại foreground sau thời gian dài ở nền | Tính lại từ giờ hiện tại, không tải lại dữ liệu |
| A2 | Đồng hồ máy bị chỉnh | Kết quả đi theo đồng hồ máy; chấp nhận (RISK-01 ở functional-spec) |
| A3 | Cả hai khối cùng lỗi | Một popup chung; Thử lại tải lại cả hai |
| A3 | Lỗi mới sau khi đã Đóng popup | Popup hiện lại |
| A7 · A3 | Làm mới (kéo hoặc Thử lại) thất bại khi đang có dữ liệu | Popup hiện; sau Đóng dữ liệu cũ vẫn hiển thị, không "--", không gợi ý |
| A7 | Đang làm mới khi đã có dữ liệu | Chỉ có chỉ báo kéo để làm mới ở đầu trang; nội dung giữ nguyên, không spinner thay nội dung |
| A4 · A5 | Bấm liên tiếp nhiều đích chưa có | Một snackbar duy nhất, không xếp chồng |
| A4 | Đổi ngôn ngữ khi snackbar đang hiện | Snackbar giữ chữ cũ tới khi tự biến mất |
| A5 | Bấm tab SAA 2025 đang chọn | Không làm gì |
| A0 | Back trên Home hoặc Profile | Thoát app hoặc về Home theo F001 (A0 — § 4.4) |
| A1-A7 | Người chưa đăng nhập tới được Home | Không xảy ra: app chỉ vào Home khi có phiên; nếu gọi thẳng thì chính sách chỉ đọc từ chối (A0 — § 4.4) |

## 4. Shared Foundation

### 4.1 Components

| Component | Responsibility | Used in | File |
|---|---|---|---|
| `HomeRoute` + `HomeContent` *(tên thiết kế `HomeScreen`)* | `HomeRoute` ghép `HomeViewModel` với `HomeContent` và popup lỗi; `HomeContent` dựng khung Home (vùng Awards và ô ngôn ngữ do F004 và F002 cắm vào), bọc vùng cuộn bằng `PullToRefreshBox` | A1-A7 | `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeRoute.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/HomeContent.kt` |
| `HomeViewModel` + `BlockLoader` | Giữ `HomeState` (hai khối `BlockState` cho event và awards), tự tải khi phiên chuyển sang `SignedIn`, tải lại khi kéo hoặc Thử lại, điều khiển popup lỗi chung, hỏi `validateSession` khi 401; Scope Activity nên sống qua chuyển tab | A1, A3, A7 | `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt`, `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt` |
| `EventRepository` / `SupabaseEventRepository` | Đọc bản ghi event qua supabase-kt, đúng một dòng, ánh xạ sang `EventRecord` | A1 | `android/app/src/main/java/com/thanhdnv/saa/event/EventRepository.kt`, `android/app/src/main/java/com/thanhdnv/saa/event/SupabaseEventRepository.kt` |
| `CountdownCalculator` | Hàm thuần tính ngày/giờ/phút còn lại; `minuteTicks` (`MinuteTicker`) phát giờ hiện tại mỗi phút | A2 | `android/app/src/main/java/com/thanhdnv/saa/home/CountdownCalculator.kt`, `android/app/src/main/java/com/thanhdnv/saa/home/MinuteTicker.kt` |
| `LoadErrorDialog` *(tên thiết kế `LoadErrorPopup`)* | Popup lỗi tải dùng chung cho event và awards, nút Đóng và Thử lại | A3 | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/LoadErrorDialog.kt` |
| `SignedInShellRoute`, `ShellHeader`, `ShellBottomBar` *(tên thiết kế `HomeShell`)* | Header và thanh tab dưới dùng chung với Profile tạm của F001; chuyển tab; snackbar `ComingSoonSnackbar` | A4, A5, A6 | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/ShellHeader.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/ShellBottomBar.kt` |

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
**Source:** `backend/supabase/seed.sql:11-21` → `backend/supabase/migrations/20261202061510_create_event_table.sql:5-20`

**A0 · FR-601 — chỉ người đã đăng nhập được đọc event, không ai ghi được từ app.**
Chính sách bảo mật hàng cho vai trò authenticated chỉ có quyền select trên bảng event; không có chính sách insert, update, delete, và quyền ghi qua API bị thu hồi (REVOKE); người ẩn danh đọc được 0 dòng. Áp cho mọi lần đọc từ A1; kiểm bằng test pgTAP (`event_rls.test.sql`, 23 test).
**Source:** `backend/supabase/migrations/20261202061510_create_event_table.sql:22-34` → `backend/supabase/tests/database/event_rls.test.sql:6-99`

**A0 · FR-101 / FR-104 — Home là màn đích sau đăng nhập và Back đi theo lớp vỏ.**
Lớp vỏ đã đăng nhập (F001) chọn giữa Login và Home theo trạng thái phiên, giữ trạng thái tab đang chọn (Home hoặc Profile, không lưu, về Home khi đăng nhập hoặc mở app) và xử lý Back: Back trên Profile về Home, Back trên Home thoát app. Feature này cung cấp màn Home làm đích, không sở hữu logic này. Kiểm tra phiên khi quay lại foreground cũng chạy ở lớp vỏ đó và không chạy khi chỉ chuyển tab.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:40-85` → `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellViewModel.kt:63-90`

### 4.5 Algorithms & Integrations

Không có ALG-###: phép tính đếm ngược đơn giản và đã nằm gọn trong BR-001 ở A2.

### Supabase PostgREST read of the single event row (INT-001)
**Linked FR:** FR-206
**Used in:** A1
**Source:** `android/app/src/main/java/com/thanhdnv/saa/event/SupabaseEventRepository.kt:11-18`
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
- **SC-005** *(A1, A5)* Tải một lần khi vào lớp vỏ; chuyển tab và quay lại từ nền không tải lại; kéo để làm mới tải lại cả hai khối; unit test RED-first (covers FR-213, FR-403, BR-007)
- **SC-006** *(A0)* pgTAP: người đã đăng nhập select được đúng một dòng event; người ẩn danh đọc 0 dòng; insert, update, delete đều bị từ chối; dữ liệu mẫu có đủ ba ngôn ngữ (covers FR-001, FR-002, FR-601)
- **SC-007** *(A4, A5, A6)* Visual-contract: tester so ảnh chụp màn hình với MoMorph ở đầu trang, cuối trang, trạng thái đang tải, popup lỗi, trạng thái sau khi Đóng và trạng thái đếm ngược 00; kiểm snackbar không xếp chồng và giữ chữ cũ khi đổi ngôn ngữ (covers FR-201, FR-207 đến FR-212, FR-215, FR-401, FR-402)
- **SC-008** *(A5)* E2E trên thiết bị A22: Home sang Profile tạm sang Đăng xuất, và Back từ Profile về Home (đường đi do F001 sở hữu, feature này cung cấp tab Profile) (covers FR-103, FR-104)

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

#### US005 *(A4)*
**Independent Test:** Chạm lần lượt từng điểm chạm chưa có đích và chạm liên tiếp.
**Acceptance Scenarios:**
1. **Given** Home đang mở, **When** chạm ABOUT AWARD, **Then** có một snackbar "Sắp ra mắt".
2. **Given** snackbar đang hiện, **When** chạm thêm một điểm chạm khác, **Then** vẫn chỉ có một snackbar.

#### US006 *(A5)*
**Independent Test:** Chạm từng tab trên Home và quay lại.
**Acceptance Scenarios:**
1. **Given** Home đang mở, **When** chạm tab SAA 2025, **Then** không có thay đổi nào.
2. **Given** Home đã cuộn giữa trang, **When** chạm tab Profile rồi quay lại Home, **Then** dữ liệu và vị trí cuộn như cũ, không tải lại.

#### US007 *(A7)*
**Independent Test:** Kéo xuống trên Home khi đã có dữ liệu và khi đang tải.
**Acceptance Scenarios:**
1. **Given** Home đã tải xong, **When** kéo xuống, **Then** cả hai khối tải lại.
2. **Given** một lần tải đang chạy, **When** kéo xuống, **Then** không có lần tải thứ hai.

### 5.2 Assumptions

- *(A1, A2)* Thời điểm bắt đầu dùng cho đếm ngược là cột `start_time` của bản ghi event (dữ liệu mẫu 2026-12-26 00:00 +07), không phải hằng số trong app; clarifications.md chỉ nói thẳng "đếm tới 2026-12-26 00:00 +07" và "event có thời điểm bắt đầu".
- *(A1)* Bảng event luôn đúng một dòng (đã quyết); không có cột đánh dấu sự kiện hiện hành (YAGNI), nên app lấy dòng duy nhất.
- *(A1, A2)* Khi popup lỗi đang mở mà chưa có dữ liệu, phần event bên dưới đã ở dạng trống như sau khi Đóng ("--" ở cả ba ô); suy luận từ clarifications.md, chưa có thiết kế.
- *(A1, A7)* Làm mới thất bại khi đang có dữ liệu thì giữ dữ liệu cũ (đã quyết); trạng thái trống kèm "Kéo xuống để tải lại" chỉ dùng khi chưa có dữ liệu.
- *(A2)* Đếm ngược dựa vào đồng hồ máy; không có đồng bộ giờ với máy chủ.
- *(A4, A6)* Mọi ảnh và logo của Home được xuất từ Figma vào drawable và đóng gói trong app; không dùng thư viện tải ảnh (theo cách làm đã chọn cho ảnh giải thưởng).
- *(A3, A6)* EN/JA của chữ tĩnh, snackbar, popup lỗi, gợi ý "Kéo xuống để tải lại" và dữ liệu event do agent soạn, chờ người bản ngữ duyệt (đánh dấu TODO native review trong tài nguyên string).

### 5.3 Unresolved Questions

1. ~~**Ràng buộc một dòng cho bảng event** *(A1)*~~ **Đã chốt**: ràng buộc ở mức DB bằng chỉ mục duy nhất `event_single_row` trên `((true))`; app đọc `limit(2)` và yêu cầu đúng một dòng (0 hoặc 2 dòng là lỗi tải). pgTAP kiểm dòng thứ hai bị từ chối.
2. ~~**Cơ chế tick đếm ngược** *(A2)*~~ **Đã chốt**: `minuteTicks(clock)` phát giờ hiện tại ngay rồi ở mỗi ranh giới phút; `HomeViewModel.now` dùng `stateIn(WhileSubscribed(5 giây))` nên dừng khi UI dừng thu thập và có giá trị mới khi quay lại.
3. ~~**Phạm vi ViewModel giữ dữ liệu** *(A1, A5, A7)*~~ **Đã chốt**: `HomeViewModel` có scope Activity (lấy qua `viewModel(factory = HomeViewModel.Factory)` ở `MainActivity`), nên dữ liệu sống qua chuyển tab Home ↔ Profile; trạng thái cuộn của Home do `SignedInShellRoute` giữ.
4. ~~**Hợp đồng giữa F003 và F004 cho popup chung** *(A3, A7)*~~ **Đã chốt**: không có hợp đồng giữa hai ViewModel; `HomeViewModel` giữ cả hai khối dưới dạng `BlockState` trong `HomeState`, `showErrorPopup` là một cờ chung, Thử lại gọi `loadIfFailed` cho từng khối.
5. ~~**Tên cột và kiểu dữ liệu chính thức** *(A0)*~~ **Đã chốt** trong `backend/supabase/migrations/20261202061510_create_event_table.sql`: `id uuid`, `start_time timestamptz`, `venue_vn/en/ja`, `livestream_note_vn/en/ja`; hậu tố ngôn ngữ cùng quy ước với bảng `awards` (F004).
6. ~~**Cách snackbar không xếp chồng** *(A4)*~~ **Đã chốt**: giữ snackbar đang hiện; `ComingSoonSnackbar#show` bỏ qua lần bấm mới cho tới khi cái cũ biến mất.

### 5.4 Source References

Đối chiếu với mã trên nhánh `feat/home-saa` (2026-12-02). Tên thiết kế → tên trong mã: `HomeViewModel#loadEvent` → `EventRepository#loadEvent` (do `BlockLoader` gọi), `onLoadErrorAction` → `onErrorRetry` / `onErrorClose`, `onUnbuiltDestinationTapped` → `ComingSoonSnackbar#show`, `HomeScreen` → `HomeRoute` + `HomeContent`, `HomeShell` → `SignedInShellRoute`, `LoadErrorPopup` → `LoadErrorDialog`.

| Action | Symbol | Path | Purpose |
|---|---|---|---|
| A1 | `SupabaseEventRepository#loadEvent` | `android/app/src/main/java/com/thanhdnv/saa/event/SupabaseEventRepository.kt:11-36` | Đọc đúng một dòng `event`, chọn chữ VN/EN/JA |
| A1 | `LocalizedText#pick` | `android/app/src/main/java/com/thanhdnv/saa/content/LocalizedText.kt:6-25` | Lùi về VN khi cột ngôn ngữ trống |
| A1, A3, A7 | `HomeViewModel`, `BlockLoader`, `BlockState` | `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:39-116` | Trạng thái hai khối, popup chung, tải lại |
| A2 | `CountdownCalculator#remaining` | `android/app/src/main/java/com/thanhdnv/saa/home/CountdownCalculator.kt:12-34` | Ngày/giờ/phút còn lại, về 00 khi tới giờ |
| A1, A2 | `EventDateFormatter` | `android/app/src/main/java/com/thanhdnv/saa/home/EventDateFormatter.kt:10-23` | Ngày theo UTC+7, định dạng theo ngôn ngữ |
| A4 | `ComingSoonSnackbar` | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/ComingSoonSnackbar.kt:15-39` | Snackbar "Sắp ra mắt", không xếp chồng |
| A5, A6 | `SignedInShellRoute`, `ShellBottomBar` | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:40-133` | Tab, header, FAB, hộp thoại |
| A6, A7 | `HomeContent`, `HomeUiMapper` | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/HomeContent.kt:38-90` | Khung Home, kéo để làm mới, ánh xạ trạng thái sang UI |
| A0 | Bảng `event`, RLS, REVOKE | `backend/supabase/migrations/20261202061510_create_event_table.sql:5-34` | Schema và chính sách chỉ đọc |
| A0 | Dữ liệu mẫu | `backend/supabase/seed.sql:11-21` | Một dòng SAA 2025 (chỉ nạp khi `supabase db reset`) |
| A0 | pgTAP | `backend/supabase/tests/database/event_rls.test.sql:6-99` | 23 test: schema, RLS, ghi bị chặn, dòng duy nhất |

#### Data Flow

```text
Vào lớp vỏ đã đăng nhập, Thử lại hoặc kéo để làm mới -> HomeViewModel/BlockLoader -> EventRepository#loadEvent -> supabase-kt đọc event (PostgREST + phiên đăng nhập) -> bản ghi event -> chọn chữ theo ngôn ngữ, định dạng ngày UTC+7 theo ngôn ngữ -> khối event hiện
Lỗi (không phải 401) -> popup chung (A3) -> Thử lại: tải lại phần lỗi; Đóng: "--", dòng trống, gợi ý kéo xuống
Lỗi 401 -> hộp thoại phiên hết hạn của F001 (không popup)
Bản ghi event (start_time) + giờ máy -> CountdownCalculator#remaining -> ngày, giờ, phút -> ba ô đếm ngược; về 0 thì ẩn nhãn "Coming soon"
```

### 5.5 Artifact References

| Artifact | File | Codes Used | Reviewed |
|----------|------|------------|----------|
| Architecture | [architecture.md](../../system/architecture.md) | TBD (draft) | [ ] |
| Feature List | [feature-list.md](../../generated/feature-list.md) | F003 | [x] |
| Entities | TBD (draft) | TBD (draft) | [ ] |
| Screens | [functional-spec.md § 6](./functional-spec.md#6-screens) | SCR002_Home | [ ] |
| User Stories | TBD (draft) | TBD (draft) | [ ] |
| Permissions Matrix | TBD (draft) | TBD (draft) | [ ] |
