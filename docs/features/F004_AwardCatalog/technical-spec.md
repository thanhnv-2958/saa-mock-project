---
status: implemented
fcode: F004
authored_by: takumi
created: 2026-12-02
lang: vi
---

# F004_AwardCatalog

## 1. Technical Overview

Feature chạy trên app Android (Kotlin + Jetpack Compose) và backend Supabase local. Khi Sunner vào lớp vỏ đã đăng nhập (sau đăng nhập hoặc mở app), vùng Awards đọc bảng `awards` (6 giải thưởng seed sẵn) từ Supabase qua supabase-kt, chọn tên và mô tả theo ngôn ngữ đang dùng (thiếu thì lùi về VN), tra ảnh đóng gói trong app theo image key rồi vẽ danh sách thẻ cuộn ngang. Dữ liệu tải một lần cho mỗi lần vào lớp vỏ, tải lại khi kéo để làm mới trên Home hoặc khi bấm Thử lại; chuyển tab Home và Profile giữ nguyên dữ liệu. Feature chỉ sở hữu vùng Awards (item 4, 4.1, 4.2 của MoMorph Home); khung màn Home, thao tác kéo để làm mới, popup lỗi chung và cơ chế snackbar thuộc F003_HomeEventOverview; lớp vỏ đã đăng nhập, lệnh tải đầu tiên và xử lý lỗi 401 thuộc F001_SunnerAuthentication; ngôn ngữ đang chọn thuộc F002_DisplayLanguage.

**Tên trong mã:** không có `AwardListViewModel` hay `AwardListStateReducer`. Hai khối Home (event và awards) dùng chung `HomeViewModel`, `BlockLoader` và `BlockState` của F003; F004 chỉ thêm `AwardRepository`, bộ ánh xạ thẻ và vùng giao diện. Bảng ánh xạ tên thiết kế sang tên trong mã ở § 5.4.

## 2. Action Index

| # | Action (handler) | Method · Path | Codes | Writes | Detail |
|---|---|---|---|---|---|
| **A0** | *cross-cutting — belongs to no single action* | — | FR-001, FR-002, FR-003, FR-601, BR-004 | — | § 4.4 |
| **A1** | `AwardRepository#loadAwards` *(tên thiết kế `AwardListViewModel#loadAwards`; do `BlockLoader` của `HomeViewModel` gọi)* | `GET` `.../rest/v1/awards` | FR-101, FR-201, FR-202, FR-402, FR-403, FR-404, FR-405, FR-407, FR-602, BR-003, DEC-001, SM-001, US001, US002 | — *(read-only)* | § 3.1 |
| **A2** | `HomeViewModel#onPullToRefresh` / `onErrorRetry` *(tên thiết kế `AwardListViewModel#reload`)* | — | FR-403, FR-407, SM-001, US002 | — *(read-only)* | § 3.1 |
| **A3** | `HomeViewModel#onErrorClose` *(tên thiết kế `AwardListViewModel#dismissError`)* | — | FR-206, FR-403, SM-001, US002 | — *(read-only)* | § 3.1 |
| **A4** | `HomeUiMapper#toUi` + `AwardImageResolver#resolve` *(tên thiết kế `AwardCardMapper#toCardUi`)* | — | FR-203, FR-204, FR-205, FR-207, FR-406, BR-001, BR-002, US001 | — *(read-only)* | § 3.1 |
| **A5** | `AwardCard` (tham số `onDetailClick`) | — | FR-401, US003 | — *(read-only)* | § 3.1 |

## 3. Actions

### 3.1 CAP-01 — Duyệt hệ thống giải thưởng trên Home

#### A1 · Tải danh sách giải thưởng khi vào lớp vỏ đã đăng nhập
`GET .../rest/v1/awards` → `AwardRepository#loadAwards` (gọi bởi `BlockLoader` trong `HomeViewModel`)
`FR-101` `FR-201` `FR-202` `FR-402` `FR-403` `FR-404` `FR-405` `FR-407` `FR-602` `BR-003` `DEC-001` `SM-001` `US001` `US002` · `SCR002/REG002`

**Who** · Sunner đã đăng nhập; lệnh tải do lớp vỏ đã đăng nhập của F001 phát một lần khi vào lớp vỏ (sau đăng nhập hoặc mở app) *(gate A0 — § 4.4)*
**FE** · Vùng Awards là một vùng của Home, nằm giữa đoạn Root Further và khối Kudos; dữ liệu đã tải khi Sunner tới Home và vẫn giữ khi chuyển tab Home ↔ Profile (`FR-101`: vùng thuộc Home; `FR-407`: tải một lần mỗi lần vào lớp vỏ, không tải lại khi chuyển tab hay khi app về foreground). Header vùng gồm nhãn "Sun* Annual Awards 2025" và tiêu đề "Hệ thống giải thưởng" (MoMorph item 4.1) là chữ tĩnh trong string resources, chỉ để đọc, luôn hiện cả khi đang tải hoặc lỗi (`FR-201`). Dưới header là danh sách thẻ cuộn ngang (MoMorph item 4.2) theo thứ tự `BR-003` (`FR-202`); phần danh sách vẽ theo `DEC-001`. Lỗi tải không hiện trong vùng này mà qua popup chung của F003 (`FR-403`).
**Request** · `select` = mọi cột của `awards` · `order` = `sort_order` tăng dần · kèm phiên đăng nhập của Sunner
**BE** · `BlockLoader` (trong `HomeViewModel`) đưa khối awards sang `Loading`, gọi `AwardRepository#loadAwards` (`INT-001`: đọc bảng `awards` từ Supabase qua supabase-kt, § 4.5) rồi áp các phép chuyển thuần của `BlockState` (`started`, `failed`, `sessionRejected`, `closed`) để quy kết quả về `Success` (`Loaded`), `Empty` (`Loaded` với danh sách rỗng), `Error` (`Failed` chưa có dữ liệu), `RefreshFailed` (`Failed` có dữ liệu cũ) hoặc `SessionRejected`. 401 chỉ thành `SessionRejected` khi `AuthRepository#validateSession` xác nhận phiên bị từ chối (xem `FR-602`); không thì là `Error`/`RefreshFailed` thường. Một dòng lỗi (tên hoặc mô tả VN trống) làm hỏng cả lần tải. Không có cache offline: dữ liệu chỉ nằm trong bộ nhớ của lớp vỏ, không lưu ra máy (`FR-405`). `HomeState.showErrorPopup` đọc cả hai khối để mở popup chung của F003 và gọi lại A2.
**Rule**
- **BR-003 — Thẻ xếp theo cột thứ tự tăng dần.** Thứ tự do dữ liệu quyết định, app không tự sắp lại; 6 giải seed theo đúng thứ tự Top Talent, Top Project, Top Project Leader, Best Manager, Signature 2025 - Creator, MVP.
- `FR-602` khi Supabase trả 401 và `validateSession` xác nhận phiên hết hạn hoặc bị thu hồi, kết quả quy về `SessionRejected`: không hiện popup lỗi và vùng này không hiện lỗi riêng; luồng chuyển cho hộp thoại phiên hết hạn của F001 (chỉ nút OK → xoá phiên → về Login).
- `DEC-001` quyết định vùng danh sách hiện gì: spinner khi đang tải (`FR-402`), dòng "Chưa có giải thưởng" khi rỗng và đây không phải lỗi (`FR-404`), vùng rỗng khi lỗi lần tải đầu trong lúc popup của F003 đang mở rồi gợi ý "Kéo xuống để tải lại" sau khi Đóng (`FR-206`), còn khi tải lại lỗi lúc đã có dữ liệu thì giữ danh sách cũ (`FR-403`, `FR-407`):

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-001** | render | `SM-001` đang ở `Loading` | Spinner thay cho danh sách; header vẫn hiện `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |
| **DEC-001** | render | `SM-001` ở `Success` (có ít nhất 1 giải) | Danh sách thẻ cuộn ngang (chi tiết thẻ: A4) `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |
| **DEC-001** | render | `SM-001` ở `Empty` (0 giải, không phải lỗi) | Dòng "Chưa có giải thưởng" ngay trong vùng; không popup `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |
| **DEC-001** | render | `SM-001` ở `Error` (chưa có dữ liệu; popup của F003 đang mở) | Vùng danh sách rỗng; popup chung có "Đóng" và "Thử lại" `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |
| **DEC-001** | render | `SM-001` ở `Refreshing` (đã có dữ liệu, đang kéo để làm mới) | Danh sách cũ vẫn hiện nguyên; chỉ có chỉ báo kéo để làm mới của F003 ở đầu trang, không spinner thay danh sách `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |
| **DEC-001** | render | `SM-001` ở `RefreshFailed` (tải lại lỗi, popup của F003 đang mở) | Danh sách cũ vẫn hiện; popup chung có "Đóng" và "Thử lại"; không trạng thái rỗng, không gợi ý `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |
| **DEC-001** | render | `SM-001` ở `ErrorDismissed` (chưa có dữ liệu, đã bấm "Đóng", A3) | Vùng danh sách rỗng kèm gợi ý nhỏ "Kéo xuống để tải lại" (VN/EN/JA) `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |
| **DEC-001** | render | `SM-001` ở `SessionRejected` | Không thêm gì; hộp thoại phiên hết hạn của F001 hiện lên `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |

**Result** · read-only — **không ghi dữ liệu**. Người dùng thấy danh sách giải theo `US001` (xem hệ thống giải thưởng) hoặc đúng trạng thái tải/lỗi/rỗng theo `US002` (thấy trạng thái tải danh sách).
**Source:** TBD (draft)

<!-- No diagram: below threshold — một lần đọc, một bảng, không ghi; phần rẽ nhánh nằm trong bảng DEC-001 và SM-001 (§ 4.3). -->

---

#### A2 · Tải lại danh sách (Thử lại hoặc kéo để làm mới)
`—` → `HomeViewModel#onPullToRefresh` / `HomeViewModel#onErrorRetry`
`FR-403` `FR-407` `SM-001` `US002` · `SCR002/REG002`

**Who** · Sunner đang ở Home; lệnh do F003 phát — từ nút "Thử lại" của popup lỗi chung hoặc từ thao tác kéo để làm mới *(gate A0 — § 4.4)*
**FE** · F003 sở hữu popup lỗi và thao tác kéo để làm mới; F004 không vẽ nút Thử lại riêng. Khi cả khối event và khối giải thưởng cùng lỗi, F003 hiện một popup chung (`FR-403`); khi chỉ giải thưởng lỗi, popup chỉ nói về phần này. Kéo để làm mới tải lại cả hai khối, kể cả khối đang không lỗi (`FR-407`: tải lại khi kéo để làm mới hoặc bấm Thử lại).
**BE** · `HomeViewModel#onPullToRefresh` (cả hai khối) và `onErrorRetry` (chỉ khối đang `Failed`) đưa `SM-001` sang `Refreshing` nếu đang có dữ liệu (`Success`) hoặc `RefreshFailed` được thử lại, ngược lại sang `Loading`, rồi chạy lại đúng luồng A1 (cùng `INT-001`, § 4.5). Khi `Refreshing`, danh sách cũ giữ nguyên trên màn; thành công thì thay bằng dữ liệu mới, lỗi thì quay về dữ liệu cũ kèm popup của F003 (`RefreshFailed`). Thử lại từ popup chỉ gọi hàm này khi chính phần giải thưởng đang lỗi; phần không lỗi không bị tải lại (`FR-403`).
**Rule** · Chấp nhận khi `SM-001` ở `Error`, `ErrorDismissed`, `RefreshFailed`, `Success` hoặc `Empty`; bỏ qua khi đang `Loading` hoặc `Refreshing` để kéo liên tục không sinh nhiều lần tải. Mỗi lần tải lại là một lần tải mới, không giữ kết quả lỗi trước đó.
**Result** · read-only — **không ghi dữ liệu**. Thành công thì người dùng thấy danh sách (hoặc dòng rỗng); thất bại thì popup lỗi hiện lại — đúng `US002` (thấy trạng thái tải, lỗi, tải lại).
**Source:** TBD (draft)

<!-- No diagram: below threshold — chỉ quay lại luồng A1. -->

---

#### A3 · Đóng popup lỗi
`—` → `HomeViewModel#onErrorClose`
`FR-206` `FR-403` `SM-001` `US002` · `SCR002/REG002`

**Who** · Sunner đang thấy popup lỗi tải của F003 *(gate A0 — § 4.4)*
**FE** · Bấm "Đóng" trên popup thì popup tắt. Nếu chưa có dữ liệu, vùng danh sách vẫn rỗng và hiện gợi ý nhỏ "Kéo xuống để tải lại" (VN/EN/JA) ngay trong vùng (`FR-206`); nếu đã có dữ liệu (tải lại lỗi), danh sách cũ vẫn hiện, không rỗng và không gợi ý. Gợi ý này thuộc F004 vì nằm ở khối giải thưởng; popup thuộc F003 (`FR-403`).
**BE** · `HomeViewModel#onErrorClose` đưa `SM-001` từ `Error` sang `ErrorDismissed` (chưa có dữ liệu, hiện gợi ý) hoặc từ `RefreshFailed` về `Success` (đã có dữ liệu, danh sách cũ vẫn hiện, không gợi ý); nếu popup chung còn phần lỗi khác (event) thì F003 giữ popup cho phần đó.
**Rule** · Chỉ chấp nhận khi `SM-001` đang ở `Error` hoặc `RefreshFailed`. Gợi ý "Kéo xuống để tải lại" chỉ hiện khi chưa có dữ liệu (`ErrorDismissed`); sau `RefreshFailed` Sunner thấy lại danh sách cũ, không trạng thái rỗng. Ở `ErrorDismissed`, kéo để làm mới (A2) là cách duy nhất tải lại; nếu lần tải lại lỗi tiếp thì popup hiện lại.
**Result** · read-only — **không ghi dữ liệu**; người dùng thấy vùng rỗng kèm gợi ý, đúng `US002` (biết cách tải lại sau khi đóng popup).
**Source:** TBD (draft)

<!-- No diagram: below threshold — một chuyển trạng thái UI. -->

---

#### A4 · Dựng thẻ giải theo ngôn ngữ và ảnh
`—` → `HomeUiMapper#toUi` (nhánh awards) và `AwardImageResolver#resolve`
`FR-203` `FR-204` `FR-205` `FR-207` `FR-406` `BR-001` `BR-002` `US001` · `SCR002/REG002`

**Who** · Sunner đã đăng nhập đang xem vùng Awards; chạy mỗi khi có dữ liệu mới hoặc khi ngôn ngữ đổi *(gate A0 — § 4.4)*
**FE** · Mỗi thẻ (MoMorph item 4.2) gồm ảnh giải, tên giải, mô tả đầy đủ cắt đúng 3 dòng và thêm dấu "…" khi dài hơn, và link "Chi tiết ↗" (`FR-203`). Cả 6 giải dùng cùng một component thẻ. TalkBack đọc link là "Chi tiết" kèm tên giải đang hiển thị, ví dụ "Chi tiết Top Talent" (`FR-207`). Khi ngôn ngữ đổi, mọi thẻ vẽ lại ngay bằng dữ liệu đã tải, không gọi mạng (`FR-406`).
**Request** · param `language` *(một trong `VN` \| `EN` \| `JA`, lấy từ F002)* · các cột `name_*`, `description_*`, `image_key` của một dòng `awards`
**BE** · `HomeUiMapper#toUi` là hàm thuần (nhánh awards: `LocalizedText#pick` chọn tên và mô tả, `AwardImageResolver#resolve` tra ảnh, khoá thẻ trùng được đánh hậu tố `#2`, `#3`): chọn tên và mô tả theo `BR-001`, tra ảnh theo `BR-002`, dựng nhãn trợ năng từ tên đã chọn, trả về dữ liệu cho một thẻ. Dữ liệu mô tả giữ nguyên độ dài; việc cắt 3 dòng chỉ do tầng hiển thị.
**Rule**
- **BR-001 — Mỗi trường chọn theo ngôn ngữ đang dùng, thiếu thì lùi về VN.** Áp dụng riêng cho từng trường (tên, mô tả): trường của ngôn ngữ đang chọn bị `null` hoặc rỗng sau khi cắt khoảng trắng thì lấy bản VN của đúng trường đó; trường kia vẫn theo ngôn ngữ đang chọn (`FR-205`).
- **BR-002 — Ảnh tra theo image key trong ánh xạ đóng gói sẵn trong app, key lạ dùng nền giải thưởng chung.** Key `null`, rỗng hoặc không có trong ánh xạ đều ra nền chung; không có thư viện tải ảnh (`FR-204`).
**Result** · read-only — **không ghi dữ liệu**. Người dùng thấy đủ thẻ theo `US001` (xem hệ thống giải thưởng bằng ngôn ngữ mình chọn).
**Source:** TBD (draft)

<!-- No diagram: below threshold — hàm thuần, không ghi, không bất đồng bộ. -->

---

#### A5 · Bấm "Chi tiết" trên thẻ giải
`—` → `AwardCard` (`onDetailClick`)
`FR-401` `US003` · `SCR002/REG002`

**Who** · Sunner đã đăng nhập đang ở Home *(gate A0 — § 4.4)*
**FE** · Link "Chi tiết ↗" ở chân mỗi thẻ (`FR-401`: bấm thì hiện snackbar "Sắp ra mắt", ở lại Home). Màn Award Detail chưa tồn tại nên không có đích điều hướng.
**BE** · `AwardCard` gọi `onDetailClick`, mà `SignedInShellRoute` nối vào `ComingSoonSnackbar#show`; nó chỉ gửi yêu cầu hiện snackbar "Sắp ra mắt" (VN/EN/JA) tới cơ chế snackbar dùng chung do F003_HomeEventOverview sở hữu; F004 không tự dựng snackbar.
**Rule** · Không điều hướng. Bấm lặp không xếp chồng snackbar — hành vi này do cơ chế chung của F003 bảo đảm, không lặp lại ở đây.
**Result** · read-only — **không ghi dữ liệu**; người dùng thấy snackbar và vẫn ở Home, đúng `US003` (bấm "Chi tiết" thấy thông báo sắp ra mắt).
**Source:** TBD (draft)

<!-- No diagram: below threshold — một sự kiện UI, không ghi bảng nào. -->

### 3.2 Edge cases

| Action | Scenario | Behavior |
|---|---|---|
| A1 | Mất mạng hoặc máy chủ lỗi khi tải | `SM-001` sang `Error`; popup chung của F003 hiện, vùng danh sách rỗng, header vẫn hiện |
| A1 | Bảng `awards` không có dòng nào | `SM-001` sang `Empty`; hiện "Chưa có giải thưởng" trong vùng, không popup |
| A1 | Supabase trả 401 khi tải | `validateSession` xác nhận phiên bị từ chối: `SM-001` sang `SessionRejected`, không popup, không lỗi riêng, hộp thoại phiên hết hạn của F001 (OK → xoá phiên → Login). Chưa xác nhận: `Error` / `RefreshFailed` thường |
| A1 | Cả event và awards cùng lỗi | F003 hiện một popup chung; mỗi khối giữ `SM-001`/trạng thái riêng |
| A1 | Chuyển tab Home ↔ Profile | Không tải lại; dữ liệu và vị trí cuộn giữ nguyên (`FR-407`) |
| A1 | App về foreground | Không tải lại (`FR-407`); chỉ F001 kiểm tra phiên |
| A1 | Đổi ngôn ngữ khi đang `Loading` hoặc lỗi | Chữ tĩnh và popup đổi ngay; khi tải xong thẻ theo ngôn ngữ đang chọn |
| A2 | Kéo để làm mới hoặc Thử lại khi đang `Loading` hoặc `Refreshing` | Bỏ qua, không sinh thêm lần tải |
| A2 | Kéo để làm mới khi đang có dữ liệu | `Refreshing`: danh sách cũ vẫn hiện, chỉ có chỉ báo kéo để làm mới của F003; không spinner thay danh sách |
| A2 | Kéo để làm mới khi đang có dữ liệu nhưng lần tải lại lỗi | `RefreshFailed`: popup của F003 hiện, danh sách cũ vẫn hiện; sau "Đóng" danh sách cũ vẫn ở đó, không trạng thái rỗng, không gợi ý; "Thử lại" chạy `Refreshing` lần nữa |
| A2 | Thử lại khi chỉ khối event lỗi | Không gọi A2; khối giải thưởng không bị tải lại |
| A3 | Bấm "Đóng" rồi kéo để làm mới lỗi lần nữa | Popup hiện lại; nếu chưa có dữ liệu thì sau "Đóng" vẫn có gợi ý, nếu đã có dữ liệu thì danh sách cũ vẫn hiện |
| A4 | Tên hoặc mô tả EN/JA thiếu một trường | Trường thiếu lùi về VN, trường còn lại theo ngôn ngữ đang chọn (`BR-001`) |
| A4 | Image key không có trong app hoặc rỗng | Dùng nền giải thưởng chung (`BR-002`) |
| A4 | Mô tả dài hơn 3 dòng, hoặc ngắn hơn 3 dòng | Dài thì cắt + "…"; ngắn thì hiện đủ, không thêm dấu "…" |
| A5 | Bấm "Chi tiết" liên tiếp | Một snackbar, không xếp chồng (cơ chế F003) |
| A1-A5 | Gọi khi chưa đăng nhập | Không xảy ra từ UI (Home chỉ mở sau đăng nhập); nếu gọi thẳng API thì `anon` đọc được 0 dòng, ghi bị chặn (A0 § 4.4) |

## 4. Shared Foundation

### 4.1 Components

| Component | Responsibility | Used in | File |
|---|---|---|---|
| `AwardsSection` | Vùng Awards trên Home: header tĩnh, danh sách cuộn ngang, dòng rỗng và gợi ý "Kéo xuống để tải lại" | A1, A3 | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt` |
| `AwardCard` | Một thẻ giải: ảnh, tên, mô tả cắt 3 dòng, link "Chi tiết ↗" kèm nhãn trợ năng | A4, A5 | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardCard.kt` |
| `HomeViewModel` + `BlockLoader` *(thay `AwardListViewModel`)* | Giữ khối awards trong `HomeState`, gọi `INT-001`, nhận lệnh tải lại và đóng lỗi; dùng chung với khối event của F003 | A1, A2, A3 | `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt`, `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt` |
| `BlockState` *(thay `AwardListStateReducer`)* | Các phép chuyển thuần (`started`, `failed`, `sessionRejected`, `closed`) của trạng thái một khối | A1, A2, A3 | `android/app/src/main/java/com/thanhdnv/saa/home/BlockState.kt` |
| `AwardRepository` / `SupabaseAwardRepository` | Đọc bảng `awards` qua supabase-kt (`INT-001`), sắp theo `sort_order` | A1, A2 | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardRepository.kt`, `android/app/src/main/java/com/thanhdnv/saa/awards/SupabaseAwardRepository.kt` |
| `HomeUiMapper` + `AwardImageResolver` *(thay `AwardCardMapper`)* | Hàm thuần chọn trường theo ngôn ngữ, tra ảnh theo image key; nhãn trợ năng dựng ở `AwardCard` từ tên đã chọn | A4 | `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeUiMapper.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/AwardImageResolver.kt` |
| Migration `awards` + `seed.sql` | Migration tạo bảng, bật RLS, thu hồi quyền ghi; `seed.sql` nạp 6 giải khi `supabase db reset` | A0 | `backend/supabase/migrations/20261202061513_create_awards_table.sql`, `backend/supabase/seed.sql` |

### 4.2 Data Model

#### Key Entities

| Entity | Table | Key Columns | Purpose |
|--------|-------|-------------|---------|
| `Award` (`AwardRecord`) | `awards` | `id`; `image_key`; `sort_order`; `name_vn`, `name_en`, `name_ja`; `description_vn`, `description_en`, `description_ja` | Một giải thưởng: tên và mô tả ba ngôn ngữ, image key để tra ảnh, thứ tự hiển thị. Hậu tố `_vn/_en/_ja` cùng quy ước với bảng `event` của F003 (ví dụ `venue_vn`). Bản VN bắt buộc có (nền cho `BR-001`); EN/JA có thể trống. Không có cột số lượng hay giá trị giải (`FR-003`) |

**Seed 6 giải (`FR-002`)** — thứ tự cố định theo `sort_order`; `image_key` đã chốt trong `backend/supabase/seed.sql` và `AwardImageResolver` (6 key khớp nhau):

| sort_order | image_key | name_vn |
|---|---|---|
| 1 | `top_talent` | Top Talent |
| 2 | `top_project` | Top Project |
| 3 | `top_project_leader` | Top Project Leader |
| 4 | `best_manager` | Best Manager |
| 5 | `signature_2025_creator` | Signature 2025 - Creator |
| 6 | `mvp` | MVP (Most Valuable Person) |

Tên giải thứ 6 giữ đúng như màn award MVP trong Figma (`MVP (Most Valuable Person)`), không rút gọn thành "MVP"; clarifications chỉ gọi tắt là "MVP". `name_vn` và `description_vn` lấy nguyên văn từ `plans/261202-1026-home-screen/momorph/award-texts-from-figma.md` (mô tả dài của từng giải; Top Talent từ màn web `zFYDgyj_pD`, 5 giải còn lại từ các màn award iOS), chỉ cắt khoảng trắng đầu/cuối và gộp khoảng trắng đôi; không chép lại nội dung ở đây (DRY). Tagline ngắn của web Homepage không dùng (trùng placeholder). `name_en/ja` và `description_en/ja` do agent soạn; mỗi dòng seed mang chú thích SQL "pending native review" cho phần EN/JA để dễ tìm khi người bản ngữ duyệt.

#### Polymorphic Behavior

N/A — no discriminator fields in Key Entities.

### 4.3 State Management

### Trạng thái tải danh sách giải thưởng gồm Loading, Success, Empty, Error, ErrorDismissed, Refreshing, RefreshFailed, SessionRejected (SM-001)
**kind:** ui
**Linked FR:** FR-402
**Source:** `android/app/src/main/java/com/thanhdnv/saa/home/BlockState.kt:4-56`

```mermaid
stateDiagram-v2
    [*] --> Loading : A1 vào lớp vỏ đã đăng nhập
    Loading --> Success : A1 có ít nhất 1 giải
    Loading --> Empty : A1 không có giải nào
    Loading --> Error : A1 lỗi tải
    Loading --> SessionRejected : A1 Supabase trả 401
    Error --> ErrorDismissed : A3 bấm Đóng
    Error --> Loading : A2 bấm Thử lại
    Success --> Refreshing : A2 kéo để làm mới
    Refreshing --> Success : A2 tải lại thành công
    Refreshing --> RefreshFailed : A2 tải lại lỗi
    RefreshFailed --> Success : A3 bấm Đóng
    RefreshFailed --> Refreshing : A2 bấm Thử lại
```

Trong mã: `Loading` = `BlockState.Loading`, `Success` = `Loaded`, `Empty` = `Loaded` với danh sách rỗng (UI `AwardsBlockUi.NoAwards`), `Error` = `Failed(null)`, `ErrorDismissed` = `Dismissed`, `Refreshing` = `Loaded(refreshing = true)`, `RefreshFailed` = `Failed(dữ liệu cũ)`, `SessionRejected` = `SessionRejected`.

**Action transitions:** guard và hệ quả của từng cạnh nằm ở Rule/Result của action ghi trên cạnh (§ 3.1) — không lặp lại ở đây. `FR-403` (popup lỗi do F003 hiện; gợi ý sau "Đóng"), `FR-404` (dòng rỗng) và `FR-602` (401 chuyển cho F001) là phần hiển thị hoặc định tuyến của các trạng thái tương ứng, nằm trong bảng `DEC-001` và Rule của A1. `Refreshing` và `RefreshFailed` chỉ xảy ra khi đã có dữ liệu: danh sách cũ luôn hiện, chỉ chỉ báo kéo để làm mới của F003 và popup lỗi thay đổi. Để sơ đồ gọn, các cạnh sau không vẽ nhưng vẫn đúng: `ErrorDismissed` và `Empty` sang `Loading` khi A2 kéo để làm mới (chưa có dữ liệu thì dùng spinner), `Refreshing` sang `SessionRejected` khi Supabase trả 401. `SessionRejected` là trạng thái cuối: F001 xoá phiên và đưa về Login.

### 4.4 Shared Rules

#### Bin 3 — cross-cutting, belongs to no single action

**A0 · FR-001 / FR-002 / FR-003 — Dữ liệu giải thưởng nằm trong bảng `awards`, seed đúng 6 giải, không lưu số lượng và giá trị giải.**
Nền dữ liệu cho cả A1 và A4, không thuộc riêng action nào: bảng lưu tên và mô tả VN/EN/JA, image key, thứ tự (`FR-001`); `backend/supabase/seed.sql` seed đúng 6 giải theo thứ tự ở § 4.2 (nạp khi `supabase db reset`, không phải bởi migration; migration chỉ tạo bảng, RLS và quyền), phần EN/JA kèm chú thích SQL "pending native review" (`FR-002`); số lượng và giá trị giải không có cột nào (`FR-003`, YAGNI — thêm cùng màn Award Detail).
**Source:** `backend/supabase/migrations/20261202061513_create_awards_table.sql:7-17` → `backend/supabase/seed.sql:23-61`

**A0 · FR-601 / BR-004 — Chỉ người đã đăng nhập đọc được `awards`; người chưa đăng nhập đọc 0 dòng; không ai ghi được qua API.**
Áp dụng cho mọi action của feature. Hai lớp chặn ghi: bật RLS với duy nhất một chính sách đọc cho vai trò đã đăng nhập (không có chính sách ghi nào), và thu hồi (REVOKE) quyền INSERT/UPDATE/DELETE của `anon` và `authenticated` trên bảng (`BR-004`). Người chưa đăng nhập (`anon`) vẫn gửi được truy vấn đọc nhưng nhận 0 dòng vì không có chính sách cho vai trò này (`FR-601`). Seed chạy bằng quyền chủ bảng khi `db reset`, không đi qua API.
**Source:** `backend/supabase/migrations/20261202061513_create_awards_table.sql:19-34` → `backend/supabase/tests/database/awards_rls.test.sql:6-117`
```text
bat RLS tren awards
chinh sach doc: cho phep SELECT, vai tro authenticated, dieu kien luon dung
khong co chinh sach INSERT / UPDATE / DELETE cho vai tro nao
REVOKE INSERT, UPDATE, DELETE tren awards khoi anon va authenticated
anon: SELECT tra ve 0 dong (khong co chinh sach)
```

### 4.5 Algorithms & Integrations

### Đọc danh sách giải thưởng từ Supabase bằng supabase-kt (INT-001)
**Linked FR:** FR-405
**Used in:** A1 → A2
**Source:** `android/app/src/main/java/com/thanhdnv/saa/awards/SupabaseAwardRepository.kt:11-18` → `android/app/src/main/java/com/thanhdnv/saa/auth/SupabaseClientFactory.kt:35-45`
**Type:** api-call
**Target:** Supabase PostgREST, bảng `awards` (local stack)
**Payload:** không có thân yêu cầu; truy vấn lấy mọi cột, sắp theo `sort_order` tăng dần; xác thực bằng phiên của Sunner đang đăng nhập
**Failure handling:** không tự thử lại. Trả 401 thì `HomeViewModel` gọi `validateSession`; phiên bị từ chối mới sang `SessionRejected` và chuyển cho hộp thoại phiên hết hạn của F001 (`FR-602`); mọi lỗi khác (mạng, máy chủ) đưa `SM-001` sang `Error` (chưa có dữ liệu) hoặc `RefreshFailed` (đã có dữ liệu, giữ danh sách cũ) và popup chung của F003 hiện, người dùng bấm Thử lại (A2) hoặc kéo để làm mới. Thời gian chờ theo mặc định của SDK, giá trị cụ thể TBD.

### 4.6 Configuration

```text
FALLBACK_LANGUAGE = VN            # ngôn ngữ dùng khi thiếu bản dịch của một trường (A4)
DESCRIPTION_MAX_LINES = 3         # số dòng mô tả hiển thị trước khi cắt bằng "…" (A4)
```

**Client behavior:** see behavior-logic.md, permissions.md, architecture.md

## 5. Verification & Technical Notes

### 5.1 Technical Verification

Theo clarifications: phần UI theo `visual-contract` (tester so ảnh chụp với Figma); logic thuần viết unit test RED-first; RLS kiểm bằng pgTAP.

- **SC-001** *(A4)* Chọn trường theo ngôn ngữ: ngôn ngữ đang chọn có giá trị thì dùng; `null`/rỗng thì lùi về VN theo từng trường độc lập; nhãn trợ năng của link là "Chi tiết" + tên đang hiển thị (unit test RED-first) (covers FR-205, FR-207, BR-001)
- **SC-002** *(A4)* Ánh xạ image key: 6 key đã biết ra đúng ảnh; key lạ, `null`, rỗng ra nền chung (unit test RED-first) (covers FR-204, BR-002)
- **SC-003** *(A1, A2, A3)* Quy trạng thái danh sách: vào lớp vỏ → `Loading`; có dòng → `Success`; không dòng → `Empty` (không phải lỗi); lỗi → `Error`; 401 → `SessionRejected` (không popup); `Error` + đóng → `ErrorDismissed`; thử lại hoặc kéo để làm mới khi chưa có dữ liệu → `Loading`; kéo để làm mới khi đã có dữ liệu → `Refreshing` (danh sách cũ giữ nguyên), lỗi → `RefreshFailed`, đóng → `Success` (không rỗng, không gợi ý); tải lại khi đang `Loading` hoặc `Refreshing` bị bỏ qua (unit test RED-first) (covers FR-402, FR-403, FR-404, FR-206, FR-407, FR-602, DEC-001, SM-001)
- **SC-004** *(A0)* pgTAP: `anon` đọc được 0 dòng; người đã đăng nhập đọc đủ 6 dòng đúng thứ tự `sort_order`; không vai trò nào thêm/sửa/xoá được qua API (bị chặn bởi RLS và REVOKE) (covers FR-002, FR-601, BR-004, BR-003)
- **SC-005** *(A1, A4)* Visual: ảnh chụp vùng Awards (header, thẻ, mô tả cắt 3 dòng + "…", link "Chi tiết ↗", dòng rỗng và gợi ý sau "Đóng") so với Figma, do tester đánh giá (covers FR-201, FR-202, FR-203)
- **SC-006** *(A5)* Bấm "Chi tiết" hiện snackbar "Sắp ra mắt", không rời Home (covers FR-401)

#### US001 *(A1, A4)*

**Independent Test:** Đăng nhập, mở Home, cuộn tới vùng Awards; đổi ngôn ngữ từ header và quan sát tên, mô tả các thẻ.

**Acceptance Scenarios:**

1. **Given** Sunner đã đăng nhập, **When** Home mở và tải xong, **Then** thấy header vùng và 6 thẻ cuộn ngang theo thứ tự seed, mỗi thẻ có ảnh, tên, mô tả cắt 3 dòng và "Chi tiết ↗".
2. **Given** Home đang ở VN, **When** chọn EN, **Then** tên và mô tả các thẻ đổi sang EN ngay, không có spinner; trường EN thiếu thì hiện VN.

#### US002 *(A1, A2, A3)*

**Independent Test:** Tắt mạng rồi vào lớp vỏ đã đăng nhập để thấy popup lỗi; bấm Đóng để thấy gợi ý; bật mạng và kéo để làm mới hoặc bấm Thử lại. Khi đã có danh sách, tắt mạng rồi kéo để làm mới để thấy danh sách cũ giữ nguyên cùng popup lỗi. Dùng cơ sở dữ liệu rỗng để thấy trạng thái rỗng.

**Acceptance Scenarios:**

1. **Given** đang tải, **When** chưa có kết quả, **Then** vùng danh sách hiện spinner, header vẫn hiện.
2. **Given** tải lỗi và popup đang hiện, **When** bấm Thử lại và mạng đã có, **Then** spinner rồi danh sách thẻ.
3. **Given** tải lần đầu lỗi (chưa có dữ liệu), **When** bấm Đóng, **Then** vùng danh sách rỗng kèm "Kéo xuống để tải lại"; kéo để làm mới thì tải lại.
4. **Given** danh sách đang hiện dữ liệu, **When** kéo để làm mới và lần tải lỗi, **Then** danh sách cũ vẫn hiện trong lúc tải, popup lỗi hiện, và sau "Đóng" danh sách cũ vẫn ở đó, không rỗng, không gợi ý.
5. **Given** bảng `awards` không có dòng, **When** tải xong, **Then** hiện "Chưa có giải thưởng" trong vùng, không popup.
6. **Given** phiên đã hết hạn, **When** Supabase trả 401 lúc tải, **Then** chỉ hiện hộp thoại phiên hết hạn của F001, không popup lỗi.

#### US003 *(A5)*

**Independent Test:** Bấm "Chi tiết" trên một thẻ, rồi bấm liên tiếp nhiều lần.

**Acceptance Scenarios:**

1. **Given** danh sách đã hiện, **When** bấm "Chi tiết" của một thẻ, **Then** hiện snackbar "Sắp ra mắt" và vẫn ở Home.

### 5.2 Assumptions

- *(A1)* Cả ba ngôn ngữ lấy về trong một lần đọc nên đổi ngôn ngữ không cần tải lại (`FR-406`); đây là hệ quả của quyết định lưu VN/EN/JA trong cùng một dòng.
- *(A1)* Lệnh tải đầu tiên và việc giữ dữ liệu khi chuyển tab do lớp vỏ đã đăng nhập của F001 bảo đảm (`HomeViewModel` có scope Activity nên sống suốt lớp vỏ); F004 chỉ cung cấp `AwardRepository` và phần ánh xạ giao diện.
- *(A4)* "Nền giải thưởng chung" là hình nền thẻ giải trong Figma (layer `MM_MEDIA_Award BG`) xuất ra drawable; clarifications chỉ nói "generic award background".
- *(A4)* Tên giải EN/JA có thể giữ nguyên dạng Latin vì tên là danh từ riêng tiếng Anh; quyết khi soạn bản nháp, chờ người bản ngữ duyệt.
- *(A0)* Tên cột và image key đã chốt trong migration và `seed.sql`; tên component đã đối chiếu với mã ở § 5.4. Dữ liệu Figma nhập từ MoMorph V1, chưa đối chiếu lại với Figma (xem clarifications.md: cảnh báo design data).

### 5.3 Unresolved Questions

1. ~~**Nơi đặt seed** *(A0)*~~ **Đã chốt**: `backend/supabase/seed.sql` (`config.jsonc` trỏ `sql_paths` tới đó), nạp khi `supabase db reset`; migration chỉ tạo bảng, RLS và quyền. Hệ quả: `supabase db push` không nạp dữ liệu, nên môi trường ngoài local cần cách nạp riêng (còn mở, xem plan.md).
2. ~~**Plugin Postgrest của supabase-kt** *(A1)*~~ **Đã chốt**: `postgrest-kt` theo BOM supabase 3.9.0 (`android/gradle/libs.versions.toml`), cài bằng `install(Postgrest)` ở `SupabaseClientFactory`, dùng chung `SupabaseClient` với Auth.
3. ~~**Image key và danh sách drawable** *(A4)*~~ **Đã chốt**: 6 key `top_talent`, `top_project`, `top_project_leader`, `best_manager`, `signature_2025_creator`, `mvp` ánh xạ tới drawable `award_<key>` trong `AwardImageResolver`; key lạ dùng `award_generic`.
4. ~~**Giao diện lập trình giữa F004 và popup chung của F003** *(A1, A2, A3)*~~ **Đã chốt**: một `HomeViewModel` giữ cả hai khối dưới dạng `BlockState`; `HomeState.showErrorPopup` là cờ chung; không có lệnh tải lại riêng cho F004.

### 5.4 Source References

Đối chiếu với mã trên nhánh `feat/home-saa` (2026-12-02).

| Action | Symbol | Path | Purpose |
|---|---|---|---|
| A1 | `SupabaseAwardRepository#loadAwards` | `android/app/src/main/java/com/thanhdnv/saa/awards/SupabaseAwardRepository.kt:11-36` | Đọc `awards` sắp theo `sort_order`, 401 → `Unauthorized` |
| A1 | `LocalizedText#pick` | `android/app/src/main/java/com/thanhdnv/saa/content/LocalizedText.kt:6-25` | Chọn trường theo ngôn ngữ, lùi về VN |
| A1, A2, A3 | `BlockLoader`, `BlockState` | `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt:14-55` | Chuyển trạng thái khối awards |
| A2, A3 | `HomeViewModel#onPullToRefresh`, `onErrorRetry`, `onErrorClose` | `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:76-91` | Tải lại và đóng lỗi |
| A4 | `HomeUiMapper#toUi` | `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeUiMapper.kt:25-91` | Dựng thẻ, khoá thẻ không trùng |
| A4 | `AwardImageResolver#resolve` | `android/app/src/main/java/com/thanhdnv/saa/ui/home/AwardImageResolver.kt:11-23` | image key → drawable, mặc định `award_generic` |
| A1, A3 | `AwardsSection` | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:21-52` | Header, danh sách ngang, dòng rỗng, gợi ý |
| A4, A5 | `AwardCard` | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardCard.kt:27-60` | Thẻ, mô tả 3 dòng, link "Chi tiết" |
| A0 | Bảng `awards`, RLS, REVOKE | `backend/supabase/migrations/20261202061513_create_awards_table.sql:7-34` | Schema và chính sách chỉ đọc |
| A0 | Dữ liệu mẫu | `backend/supabase/seed.sql:23-61` | 6 giải (chỉ nạp khi `supabase db reset`) |
| A0 | pgTAP | `backend/supabase/tests/database/awards_rls.test.sql:6-117` | 25 test |

Tên thiết kế → tên trong mã: `AwardListViewModel` → `HomeViewModel` + `BlockLoader`, `AwardListStateReducer` → `BlockState`, `AwardCardMapper` → `HomeUiMapper` + `AwardImageResolver`.

#### Data Flow

```text
Vào lớp vỏ đã đăng nhập -> HomeViewModel/BlockLoader -> AwardRepository#loadAwards (INT-001, sắp sort_order) -> BlockState -> Success | Empty | Error | SessionRejected (derived from § 3, A1)
Success + ngôn ngữ đang chọn -> HomeUiMapper#toUi + AwardImageResolver (chọn trường, tra ảnh; nhãn trợ năng dựng ở AwardCard) -> thẻ trên màn (derived from § 3, A4)
Error + popup F003 -> Thử lại -> HomeViewModel#onErrorRetry -> Loading -> lại như dòng đầu (derived from § 3, A2)
Error + Đóng -> HomeViewModel#onErrorClose -> ErrorDismissed; kéo để làm mới -> onPullToRefresh (derived from § 3, A3)
Success + kéo để làm mới -> onPullToRefresh -> Refreshing (danh sách cũ giữ) -> Success | RefreshFailed; RefreshFailed + Đóng -> Success (derived from § 3, A2, A3)
```

### 5.5 Artifact References

| Artifact | File | Codes Used | Reviewed |
|----------|------|------------|----------|
| System Overview | TBD (draft) | TBD (draft) | [ ] |
| Architecture | TBD (draft) | TBD (draft) | [ ] |
| Feature List | [feature-list.md](../../generated/feature-list.md) | F004 | [x] |
| Entities | TBD (draft) | TBD (draft) | [ ] |
| Screens | [functional-spec.md § 6](./functional-spec.md#6-screens) | SCR002/REG002 | [ ] |
| Permissions Matrix | TBD (draft) | TBD (draft) | [ ] |
| User Stories | [functional-spec.md § 7](./functional-spec.md#7-user-stories) | US001, US002, US003 | [x] |
