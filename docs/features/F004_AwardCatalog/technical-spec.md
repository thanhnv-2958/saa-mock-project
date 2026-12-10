---
status: implemented
fcode: F004
authored_by: takumi
created: 2026-12-09
lang: vi
---

# F004_AwardCatalog

## 1. Technical Overview

Feature chạy trên app Android (Kotlin + Jetpack Compose) và backend Supabase local. Bản này mở rộng từ vùng thẻ giải trên Home sang một màn Awards đầy đủ (tab Awards của vỏ đã đăng nhập): Sunner chọn 1 trong 6 giải ở ô chọn (popup menu), rồi xem ảnh, tên, mô tả giữ ngắt đoạn, số lượng 2 chữ số kèm đơn vị và 1..n dòng giá trị. Dữ liệu đọc từ bảng `awards` (thêm cột số lượng và đơn vị 3 ngôn ngữ) kèm bảng con mới `award_prizes` qua supabase-kt; tên, mô tả, đơn vị, ghi chú chọn theo ngôn ngữ đang dùng (thiếu thì lùi về VN), tiền và số lượng định dạng theo ngôn ngữ.

Home và Awards tải RIÊNG, mỗi tab một lần tải của mình (clarifications.md, hai câu cuối của Session 2026-12-03, thay cho câu "dùng chung một lần tải"): Home giữ nguyên lần tải event + awards khi vào vỏ; Awards có lần tải awards riêng ở lần mở tab đầu tiên trong phiên (tab Awards, ABOUT AWARD hoặc "Chi tiết" trên thẻ), với spinner, popup Đóng/Thử lại, gợi ý "Kéo xuống để tải lại", kéo để làm mới và trạng thái rỗng của riêng nó. Lỗi `event` không bao giờ hiện popup trên Awards. Đăng xuất làm cả hai về trạng thái chưa tải.

Feature sở hữu: vùng Awards trên Home (`SCR002/REG002`), khung màn Awards mới (bare ref `SCR004_Awards`, mã `SCR###` cấp lúc promote), các cột và bảng dữ liệu giải, quy tắc chọn giải, định dạng số lượng và tiền, và việc thẻ Home hiển thị `\n` thành khoảng trắng. Không thuộc feature: màn Kudos và lệnh mở tab Kudos `openKudos` (F005_KudosBoard, F001_SunnerAuthentication); tab Awards, nút Back, vòng đời giữ lựa chọn và vị trí cuộn trong phiên, kiểm tra phiên và xử lý 401 (F001_SunnerAuthentication); nút ABOUT AWARD, header/thanh tab dùng chung, khối Kudos, popup lỗi, snackbar "Sắp ra mắt" (F003_HomeEventOverview); ô chọn ngôn ngữ trên header Awards (F002_DisplayLanguage, vùng `SCR004_Awards` của F002).

**Thay đổi so với bản đã ship (quyết định cũ bị thay):** (1) "số lượng và giá trị không lưu, thêm cùng màn Award Detail" (FR-003) đổi thành: lưu bằng cột `awards.quantity`, `awards.quantity_unit_*` và bảng `award_prizes`, hiện trên màn Awards, vẫn không hiện trên Home. (2) "Chi tiết" trên thẻ Home không còn hiện snackbar "Sắp ra mắt" mà mở Awards với đúng giải đó (FR-401, US003). (3) Câu "một lần tải dùng chung với Home" ở feature-list.md và ở các spec F001/F003 nháp đã bị thay bằng tải riêng. (4) Header chung ghim ở trên cùng Awards (và Home, F003) thay cho "cuộn cùng nội dung" (`FR-218`, functional § 3 D012; lệch thiết kế đã chấp nhận).

**Thay đổi của plan kudos-screen (2026-12-09, clarifications.md của plan này, Session 2026-12-09 sau Study, và hàng F004 của feature-list.md):** nút "Chi tiết ↗" của khối Kudos tĩnh trên màn Awards không còn hiện snackbar "Sắp ra mắt" mà mở tab Kudos (`FR-412`, A12) qua lệnh `openKudos` của vỏ (F001 cung cấp, cùng kiểu `openAwards`): cuộn Kudos lên đầu trang, giữ nguyên bộ lọc Kudos và trang carousel Highlight đang có (toast đang hiện tự mất theo thời gian của nó). Đây là delta duy nhất của F004 trong plan này: dữ liệu Awards, việc chọn giải, định dạng và giao diện không đổi; khối `KudosSection` và chữ ký `AwardsBody`/`AwardsRoute` không đổi, chỉ giá trị F001/vỏ truyền vào `onKudosDetailClick` đổi. Màn Kudos, lần tải đầu của nó và quy tắc giữ trạng thái Kudos trong phiên thuộc F005_KudosBoard và F001_SunnerAuthentication, F004 không sở hữu.

**Tên trong mã:** phần đã ship không có `AwardListViewModel` hay `AwardListStateReducer`; khối awards của Home dùng `HomeViewModel`, `BlockLoader`, `BlockState` của F003 và `AwardRepository`. Phần màn Awards đã có mã: `AwardsViewModel`, `AwardsSelection`, `AwardsUiMapper`, `AwardDetailFormatter`, `AwardsRoute` + `AwardsBody` (không có `AwardsScreen`; ô chọn là `AwardsSelector`). Bảng ánh xạ tên thiết kế sang tên trong mã ở § 5.4.

## 2. Action Index

| # | Action (handler) | Method · Path | Codes | Writes | Detail |
|---|---|---|---|---|---|
| **A0** | *cross-cutting — belongs to no single action* | — | FR-001, FR-002, FR-003, FR-004, FR-005, FR-006, FR-007, FR-601, BR-004 | — | § 4.4 |
| **A1** | `AwardRepository#loadAwards` *(tên thiết kế `AwardListViewModel#loadAwards`; do `BlockLoader` của `HomeViewModel` gọi)* | `GET` `.../rest/v1/awards` | FR-101, FR-201, FR-202, FR-402, FR-403, FR-404, FR-405, FR-407, FR-602, BR-003, DEC-001, SM-001, US001, US002 | — *(read-only)* | § 3.1 |
| **A2** | `HomeViewModel#onPullToRefresh` / `onErrorRetry` *(tên thiết kế `AwardListViewModel#reload`)* | — | FR-403, FR-407, SM-001, US002 | — *(read-only)* | § 3.1 |
| **A3** | `HomeViewModel#onErrorClose` *(tên thiết kế `AwardListViewModel#dismissError`)* | — | FR-206, FR-403, SM-001, US002 | — *(read-only)* | § 3.1 |
| **A4** | `HomeUiMapper#toUi` + `AwardImageResolver#resolve` *(tên thiết kế `AwardCardMapper#toCardUi`)* | — | FR-203, FR-204, FR-205, FR-207, FR-215, FR-406, BR-001, BR-002, BR-009, US001 | — *(read-only)* | § 3.1 |
| **A5** | `AwardCard` (tham số `onDetailClick`) | — | FR-401, US003 | — *(read-only)* | § 3.2 |
| **A6** | `AwardsSelection#openAt` *(gọi qua `AwardsViewModel#openAt`)* | — | FR-102, FR-401, BR-008, US003, US006 | — *(read-only)* | § 3.2 |
| **A7** | `AwardsViewModel#onOpened` *(tên thiết kế `loadOnFirstOpen`)* | `GET` `.../rest/v1/awards` (kèm `award_prizes`) | FR-216, FR-408, FR-409, FR-411, FR-602, BR-003, DEC-002, SM-001, US007 | — *(read-only)* | § 3.3 |
| **A8** | `AwardsViewModel#onPullToRefresh` / `onErrorRetry` | — | FR-218, FR-409, FR-410, SM-001, US007 | — *(read-only)* | § 3.3 |
| **A9** | `AwardsViewModel#onErrorClose` | — | FR-206, FR-409, SM-001, US007 | — *(read-only)* | § 3.3 |
| **A10** | `AwardsSelection#select` *(gọi qua `AwardsViewModel#onAwardSelected`)* | — | FR-209, FR-210, BR-008, US004 | — *(read-only)* | § 3.3 |
| **A11** | `AwardsUiMapper#toUi` + `AwardDetailFormatter` | — | FR-208, FR-211, FR-212, FR-213, FR-217, FR-218, FR-406, BR-001, BR-002, BR-005, BR-006, BR-007, ALG-001, US005 | — *(read-only)* | § 3.3 |
| **A12** | `AwardsBody` — khối Kudos tĩnh (`KudosSection`), tham số `onKudosDetailClick` (nối sang `openKudos` — *planned*) | — | FR-214, FR-412, US005 | — *(read-only)* | § 3.3 |

## 3. Actions

### 3.1 CAP-01 — Duyệt hệ thống giải thưởng trên Home

#### A1 · Tải danh sách giải thưởng khi vào lớp vỏ đã đăng nhập
`GET .../rest/v1/awards` → `AwardRepository#loadAwards` (gọi bởi `BlockLoader` trong `HomeViewModel`)
`FR-101` `FR-201` `FR-202` `FR-402` `FR-403` `FR-404` `FR-405` `FR-407` `FR-602` `BR-003` `DEC-001` `SM-001` `US001` `US002` · `SCR002/REG002`

**Who** · Sunner đã đăng nhập; lệnh tải do lớp vỏ đã đăng nhập của F001 phát một lần khi vào lớp vỏ (sau đăng nhập hoặc mở app) *(gate A0 — § 4.4)*
**FE** · Vùng Awards là một vùng của Home, nằm giữa đoạn Root Further và khối Kudos; dữ liệu đã tải khi Sunner tới Home và vẫn giữ khi chuyển tab (`FR-101`: vùng thuộc Home; `FR-407`: Home tải một lần mỗi lần vào lớp vỏ, không tải lại khi chuyển tab hay khi app về foreground). Header vùng gồm nhãn "Sun* Annual Awards 2025" và tiêu đề "Hệ thống giải thưởng" (MoMorph item 4.1) là chữ tĩnh, chỉ để đọc, luôn hiện cả khi đang tải hoặc lỗi (`FR-201`). Dưới header là danh sách thẻ cuộn ngang (MoMorph item 4.2) theo thứ tự `BR-003` (`FR-202`); phần danh sách vẽ theo `DEC-001`. Lỗi tải không hiện trong vùng này mà qua popup chung của F003 (`FR-403`). Home KHÔNG dùng lần tải của tab Awards và ngược lại (tải riêng, § 1).
**Request** · `select` = mọi cột của `awards` · `order` = `sort_order` tăng dần · kèm phiên đăng nhập của Sunner. Bản ghi trả về (`AwardRecord`) mang thêm `id`, số lượng, đơn vị và dòng giá trị từ `award_prizes` (select lồng `*, award_prizes(*)`) để Awards dùng chung một `AwardRepository#loadAwards`; Home bỏ qua các trường mới này, giao diện Home không đổi (xem § 5.3 mục 6).
**BE** · `BlockLoader` (trong `HomeViewModel`) đưa khối awards sang `Loading`, chờ `AuthRepository#awaitSessionReady` (tối đa 3 giây) rồi mới gọi `AwardRepository#loadAwards` (`INT-001`: đọc bảng `awards` từ Supabase qua supabase-kt, § 4.5) rồi áp các phép chuyển thuần của `BlockState` (`started`, `failed`, `sessionRejected`, `closed`) để quy kết quả về `Success` (`Loaded`), `Empty` (`Loaded` với danh sách rỗng), `Error` (`Failed` chưa có dữ liệu), `RefreshFailed` (`Failed` có dữ liệu cũ) hoặc `SessionRejected`. 401 chỉ thành `SessionRejected` khi `AuthRepository#validateSession` xác nhận phiên bị từ chối (xem `FR-602`); không thì là `Error`/`RefreshFailed` thường. Một dòng lỗi (tên hoặc mô tả VN trống) làm hỏng cả lần tải. Nếu `awaitSessionReady` trả `false` (không còn phiên, hoặc quá 3 giây vẫn chưa nạp xong phiên) thì yêu cầu KHÔNG được gửi và lần tải thất bại như lỗi mạng (popup Đóng/Thử lại): gửi đi lúc đó thì PostgREST coi là `anon` và trả `200 []`, bị hiểu nhầm thành bảng rỗng (lỗi cold start, sửa ở `BlockLoader`). Không có cache offline: dữ liệu chỉ nằm trong bộ nhớ của lớp vỏ, không lưu ra máy (`FR-405`). `HomeState.showErrorPopup` đọc cả hai khối để mở popup chung của F003 và gọi lại A2.
**Rule**
- `BR-003` thẻ xếp theo cột thứ tự tăng dần: thứ tự do dữ liệu quyết định, app không tự sắp lại; 6 giải seed theo đúng thứ tự Top Talent, Top Project, Top Project Leader, Best Manager, Signature 2025 - Creator, MVP (Bin 2, § 4.4).
- `FR-602` khi Supabase trả 401 và `validateSession` xác nhận phiên hết hạn hoặc bị thu hồi, kết quả quy về `SessionRejected`: không hiện popup lỗi và vùng này không hiện lỗi riêng; luồng chuyển cho hộp thoại phiên hết hạn của F001 (chỉ nút OK → xoá phiên → về Login).
- `DEC-001` quyết định vùng danh sách hiện gì: spinner khi đang tải (`FR-402`), dòng "Chưa có giải thưởng" khi rỗng và đây không phải lỗi (`FR-404`), vùng rỗng khi lỗi lần tải đầu trong lúc popup của F003 đang mở rồi gợi ý "Kéo xuống để tải lại" sau khi Đóng (`FR-206`), còn khi tải lại lỗi lúc đã có dữ liệu thì giữ danh sách cũ (`FR-403`, `FR-407`):

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-001** | render | `SM-001` đang ở `Loading` | Spinner thay cho danh sách; header vẫn hiện | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |
| **DEC-001** | render | `SM-001` ở `Success` (có ít nhất 1 giải) | Danh sách thẻ cuộn ngang (chi tiết thẻ: A4) | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |
| **DEC-001** | render | `SM-001` ở `Empty` (0 giải, không phải lỗi) | Dòng "Chưa có giải thưởng" ngay trong vùng; không popup | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |
| **DEC-001** | render | `SM-001` ở `Error` (chưa có dữ liệu; popup của F003 đang mở) | Vùng danh sách rỗng; popup chung có "Đóng" và "Thử lại" | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |
| **DEC-001** | render | `SM-001` ở `Refreshing` (đã có dữ liệu, đang kéo để làm mới) | Danh sách cũ vẫn hiện nguyên; chỉ có chỉ báo kéo để làm mới của F003 ở đầu trang, không spinner thay danh sách | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |
| **DEC-001** | render | `SM-001` ở `RefreshFailed` (tải lại lỗi, popup của F003 đang mở) | Danh sách cũ vẫn hiện; popup chung có "Đóng" và "Thử lại"; không trạng thái rỗng, không gợi ý | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |
| **DEC-001** | render | `SM-001` ở `ErrorDismissed` (chưa có dữ liệu, đã bấm "Đóng", A3) | Vùng danh sách rỗng kèm gợi ý nhỏ "Kéo xuống để tải lại" (VN/EN/JA) | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |
| **DEC-001** | render | `SM-001` ở `SessionRejected` | Không thêm gì; hộp thoại phiên hết hạn của F001 hiện lên | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:33-50` |

**Result** · read-only — **không ghi dữ liệu**. Người dùng thấy danh sách giải theo `US001` (xem hệ thống giải thưởng) hoặc đúng trạng thái tải/lỗi/rỗng theo `US002` (thấy trạng thái tải danh sách).
**Source:** `android/app/src/main/java/com/thanhdnv/saa/awards/SupabaseAwardRepository.kt:12-21` → `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt:30-44`

<!-- No diagram: below threshold — một lần đọc, một bảng, không ghi; phần rẽ nhánh nằm trong bảng DEC-001 và SM-001 (§ 4.3). -->

---

#### A2 · Tải lại danh sách (Thử lại hoặc kéo để làm mới)
`—` → `HomeViewModel#onPullToRefresh` / `HomeViewModel#onErrorRetry`
`FR-403` `FR-407` `SM-001` `US002` · `SCR002/REG002`

**Who** · Sunner đang ở Home; lệnh do F003 phát — từ nút "Thử lại" của popup lỗi chung hoặc từ thao tác kéo để làm mới *(gate A0 — § 4.4)*
**FE** · F003 sở hữu popup lỗi và thao tác kéo để làm mới; F004 không vẽ nút Thử lại riêng. Khi cả khối event và khối giải thưởng cùng lỗi, F003 hiện một popup chung (`FR-403`); khi chỉ giải thưởng lỗi, popup chỉ nói về phần này. Kéo để làm mới trên Home tải lại cả hai khối của Home, kể cả khối đang không lỗi (`FR-407`: tải lại khi kéo để làm mới hoặc bấm Thử lại); nó không đụng tới lần tải của tab Awards.
**BE** · `HomeViewModel#onPullToRefresh` (cả hai khối) và `onErrorRetry` (chỉ khối đang `Failed`) đưa `SM-001` sang `Refreshing` nếu đang có dữ liệu (`Success`) hoặc `RefreshFailed` được thử lại, ngược lại sang `Loading`, rồi chạy lại đúng luồng A1 (cùng `INT-001`, § 4.5). Khi `Refreshing`, danh sách cũ giữ nguyên trên màn; thành công thì thay bằng dữ liệu mới, lỗi thì quay về dữ liệu cũ kèm popup của F003 (`RefreshFailed`). Thử lại từ popup chỉ gọi hàm này khi chính phần giải thưởng đang lỗi; phần không lỗi không bị tải lại (`FR-403`).
**Rule** · Chấp nhận khi `SM-001` ở `Error`, `ErrorDismissed`, `RefreshFailed`, `Success` hoặc `Empty`; bỏ qua khi đang `Loading` hoặc `Refreshing` để kéo liên tục không sinh nhiều lần tải. Mỗi lần tải lại là một lần tải mới, không giữ kết quả lỗi trước đó.
**Result** · read-only — **không ghi dữ liệu**. Thành công thì người dùng thấy danh sách (hoặc dòng rỗng); thất bại thì popup lỗi hiện lại — đúng `US002` (thấy trạng thái tải, lỗi, tải lại).
**Source:** `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:82-92`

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
**Source:** `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:94-98`

<!-- No diagram: below threshold — một chuyển trạng thái UI. -->

---

#### A4 · Dựng thẻ giải trên Home theo ngôn ngữ và ảnh
`—` → `HomeUiMapper#toUi` (nhánh awards) và `AwardImageResolver#resolve`
`FR-203` `FR-204` `FR-205` `FR-207` `FR-215` `FR-406` `BR-001` `BR-002` `BR-009` `US001` · `SCR002/REG002`

**Who** · Sunner đã đăng nhập đang xem vùng Awards trên Home; chạy mỗi khi có dữ liệu mới hoặc khi ngôn ngữ đổi *(gate A0 — § 4.4)*
**FE** · Mỗi thẻ (MoMorph item 4.2) gồm ảnh giải, tên giải, mô tả đầy đủ cắt đúng 3 dòng và thêm dấu "…" khi dài hơn, và link "Chi tiết ↗" (`FR-203`). Cả 6 giải dùng cùng một component thẻ. TalkBack đọc link là "Chi tiết" kèm tên giải đang hiển thị, ví dụ "Chi tiết Top Talent" (`FR-207`). Khi ngôn ngữ đổi, mọi thẻ vẽ lại ngay bằng dữ liệu đã tải, không gọi mạng (`FR-406`). Mô tả giờ có thể chứa `\n` (`FR-006`): thẻ Home đổi mỗi cụm xuống dòng (`\n`, `\r\n`, kèm khoảng trắng đệm hai bên) thành đúng một khoảng trắng và cắt khoảng trắng đầu/cuối, để giao diện Home đã duyệt không đổi (`FR-215`).
**Request** · param `language` *(một trong `VN` \| `EN` \| `JA`, lấy từ F002)* · các cột `name_*`, `description_*`, `image_key` của một dòng `awards`
**BE** · `HomeUiMapper#toUi` là hàm thuần (nhánh awards: `LocalizedText#pick` chọn tên và mô tả, `AwardImageResolver#resolve` tra ảnh, khoá thẻ là `AwardRecord.id`): chọn tên và mô tả theo `BR-001`, tra ảnh theo `BR-002`, dựng nhãn trợ năng từ tên đã chọn, trả về dữ liệu cho một thẻ. Dữ liệu mô tả giữ nguyên độ dài; việc cắt 3 dòng chỉ do tầng hiển thị. Bước thay các cụm xuống dòng bằng đúng một khoảng trắng (regex `\s*[\r\n]+\s*`, rồi `trim()`) nằm ở hàm thuần này, nên màn Awards (A11) dùng cùng dữ liệu mà không bị ảnh hưởng.
**Rule**
- `BR-001` mỗi trường chọn theo ngôn ngữ đang dùng, thiếu thì lùi về VN: áp riêng cho từng trường (tên, mô tả): trường của ngôn ngữ đang chọn bị `null` hoặc rỗng sau khi cắt khoảng trắng thì lấy bản VN của đúng trường đó; trường kia vẫn theo ngôn ngữ đang chọn (`FR-205`) (Bin 2, § 4.4).
- `BR-002` ảnh tra theo image key trong ánh xạ đóng gói sẵn trong app, key lạ dùng nền giải thưởng chung: key `null`, rỗng hoặc không có trong ánh xạ đều ra nền chung; không có thư viện tải ảnh (`FR-204`) (Bin 2, § 4.4).
- **BR-009 — Thẻ Home hiện mô tả với mỗi cụm `\n` hoặc `\n\n` thành một khoảng trắng; màn Awards giữ nguyên ngắt đoạn (`\n` xuống dòng, `\n\n` dòng trống).** Chỉ là phép biến đổi hiển thị ở tầng ánh xạ của Home: dữ liệu trong DB và bản ghi trong bộ nhớ vẫn giữ `\n` và `\n\n`, nên một nguồn dữ liệu phục vụ cả hai màn (`FR-215`).
**Result** · read-only — **không ghi dữ liệu**. Người dùng thấy đủ thẻ theo `US001` (xem hệ thống giải thưởng bằng ngôn ngữ mình chọn) và thẻ Home trông như bản đã duyệt.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeUiMapper.kt:64-84`

<!-- No diagram: below threshold — hàm thuần, không ghi, không bất đồng bộ. -->

### 3.2 CAP-02 — Mở màn Awards đúng giải từ điểm vào

#### A5 · Bấm "Chi tiết" trên thẻ giải
`—` → `AwardCard` (`onDetailClick`)
`FR-401` `US003` · `SCR002/REG002`

**Who** · Sunner đã đăng nhập đang ở Home, danh sách thẻ đã hiện *(gate A0 — § 4.4)*
**FE** · Link "Chi tiết ↗" ở chân mỗi thẻ. **Thay đổi:** bản đã ship hiện snackbar "Sắp ra mắt" và ở lại Home; bản này mở màn Awards với đúng giải của thẻ được bấm (`FR-401`). Link vẫn nằm ở thẻ (vùng `SCR002/REG002` của F004); việc chuyển sang tab Awards do vỏ của F001 thực hiện.
**BE** · `AwardCard` gọi `onDetailClick`; `SignedInShellTabBody` nối lệnh này vào `onOpenAwards` với id giải của thẻ (`AwardCardUi.key = AwardRecord.id`; không dùng `image_key` vì không duy nhất). `SignedInShellRoute` (`openAwards`) gọi `AwardsViewModel#openAt(awardId)` (A6) rồi `SignedInShellViewModel#onTabSelected(SelectedTab.Awards)`; link này không còn gọi `ComingSoonSnackbar#show`.
**Rule** · Không dùng snackbar nữa cho link này; "Chi tiết" của khối Kudos trên Awards cũng không còn snackbar mà mở tab Kudos (`FR-412`, A12; "Chi tiết" của khối Kudos trên Home do F003 nối cùng lệnh). Bấm liên tiếp chỉ mở Awards một lần vì tab đã đổi.
**Result** · read-only — **không ghi dữ liệu**; người dùng sang màn Awards, đang chọn giải vừa bấm và đã cuộn lên đầu, đúng `US003`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:43-44` → `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:56-60`

<!-- No diagram: below threshold — một sự kiện UI, không ghi bảng nào. -->

---

#### A6 · Đặt giải đang chọn khi mở Awards từ một điểm vào
`—` → `AwardsViewModel#openAt` → `AwardsSelection#openAt`
`FR-102` `FR-401` `BR-008` `US003` `US006` · `SCR004_Awards`

**Who** · Sunner đã đăng nhập vừa mở màn Awards từ tab Awards (F001), nút ABOUT AWARD (F003) hoặc "Chi tiết" trên thẻ giải (A5) *(gate A0 — § 4.4)*
**FE** · Vào từ tab Awards hoặc ABOUT AWARD thì thấy giải đầu tiên (`FR-102`); vào từ "Chi tiết" trên thẻ thì thấy đúng giải của thẻ (`FR-401`). Cả hai cách đều cuộn màn lên đầu. Quay lại Awards bằng thanh tab (không qua điểm vào nào ở trên) thì giữ giải và vị trí cuộn như lần trước trong phiên: việc giữ này do vỏ của F001 bảo đảm, F004 chỉ định nghĩa nghĩa của lựa chọn.
**BE** · `AwardsViewModel#openAt(awardId)` gọi hàm thuần `AwardsSelection#openAt(awardId)` (id `null` = giải đầu): đặt giải đang chọn theo `BR-008`, kèm yêu cầu cuộn lên đầu (`AwardsScrollTarget.Top`) cho lần vẽ kế tiếp. Nếu dữ liệu Awards đã có trên màn thì id được đối chiếu ngay (`AwardsSelection#reconciled`): id không còn trong dữ liệu thì lùi về giải đầu và cuộn lên đầu, nên lần làm mới sau không nhảy tới id đó. Nếu dữ liệu chưa tải xong lúc mở (lần mở đầu), id được giữ lại và đối chiếu khi dữ liệu tới (A7); trong lúc đó màn hiện trạng thái tải (`DEC-002`). Bấm tab Awards không đi qua `openAt`: giải và vị trí cuộn đang có được giữ nguyên.
**Rule**
- `BR-008` giải đang chọn xác định bằng id giải, mặc định giải đầu theo thứ tự hiển thị, giữ nguyên khi đổi ngôn ngữ và lùi về giải đầu và cuộn lên đầu nếu id không còn trong dữ liệu (kể cả id đích của "Chi tiết"): không chọn theo tên vì tên đổi theo ngôn ngữ (Bin 2, § 4.4).
**Result** · read-only — **không ghi dữ liệu** (lựa chọn chỉ ở bộ nhớ, không lưu bền; đăng xuất hoặc khởi động lại app thì về giải đầu — vòng đời thuộc F001). Người dùng thấy đúng giải mình muốn, đúng `US003` và `US006`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsSelection.kt:13-14` → `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:68-76`

<!-- No diagram: below threshold — hàm thuần, một nhánh theo có/không có id. -->

### 3.3 CAP-03 — Chọn giải và xem chi tiết trên màn Awards

#### A7 · Tải danh sách giải cho màn Awards ở lần mở tab đầu tiên
`GET .../rest/v1/awards` (kèm `award_prizes`) → `AwardsViewModel#onOpened`
`FR-216` `FR-408` `FR-409` `FR-411` `FR-602` `BR-003` `DEC-002` `SM-001` `US007` · `SCR004_Awards`

**Who** · Sunner đã đăng nhập; lệnh do vỏ của F001 phát khi tab Awards trở thành tab đang chọn, kể cả khi vào từ ABOUT AWARD hoặc "Chi tiết" *(gate A0 — § 4.4)*
**FE** · Lần mở tab đầu tiên trong phiên thì màn hiện spinner thay cho ô chọn và nội dung chi tiết (cả hai ẩn; header chung, banner, tiêu đề màn và khối Kudos vẫn hiện — `FR-216`), rồi ô chọn kèm nội dung giải đang chọn. Khi tải lỗi chưa có dữ liệu hoặc rỗng thì ô chọn và nội dung chi tiết cũng ẩn. Các lần chuyển tab sau không tải lại, dữ liệu và giải đang chọn giữ nguyên (`FR-408`); tải lại chỉ bằng kéo để làm mới hoặc Thử lại (A8). Lỗi lần tải đầu mở popup Đóng/Thử lại như Home (`FR-409`); rỗng thì "Chưa có giải thưởng" (`FR-411`).
**Request** · `select` = mọi cột của `awards` kèm `award_prizes` lồng qua khoá ngoại (cột của `award_prizes` sắp theo `sort_order`) · `order` = `sort_order` tăng dần · kèm phiên đăng nhập.
**BE** · `AwardsViewModel` (phạm vi Activity như `HomeViewModel`, độc lập với nó) giữ một khối `BlockState<danh sách giải>` riêng, bắt đầu ở `Idle`; `onOpened` (`AwardsRoute` gọi trong `LaunchedEffect`) chỉ tải khi khối còn `Idle` và phiên đang `SignedIn` (idempotent: mở lại tab không sinh lần tải mới), đưa sang `Loading`, chờ `AuthRepository#awaitSessionReady` (tối đa 3 giây; `false` thì không gửi yêu cầu và lần tải thất bại như lỗi mạng) rồi gọi `AwardRepository#loadAwards` (`INT-001`) và quy kết quả về `Success`/`Empty`/`Error`/`SessionRejected` bằng `BlockLoader` (dùng chung với Home) và các phép chuyển thuần của `BlockState` (`SM-001`). 401 hỏi `AuthRepository#validateSession` như Home; chỉ phiên bị từ chối mới sang `SessionRejected`. Khi `SignedOut`, `reset()` huỷ yêu cầu đang chạy và đưa cả khối lẫn giải đang chọn về trạng thái đầu (`Idle`; lần mở đầu của phiên sau tải lại); `Rejected` thì giữ nguyên cả hai trong lúc hộp thoại của F001 hiện. Lỗi của khối event không đi vào đây: popup của Awards chỉ đọc khối này (`FR-409`). Một dòng lỗi (tên, mô tả, đơn vị hoặc ghi chú VN trống) làm hỏng cả lần tải, cùng quy ước với Home (`SupabaseAwardRepository` ném lỗi khi chữ VN trống).
**Rule**
- `BR-003` thứ tự do dữ liệu quyết định (cột thứ tự tăng dần, cả `awards` lẫn `award_prizes`), app không tự sắp lại (Bin 2, § 4.4).
- `FR-602` 401 được `validateSession` xác nhận thì `SessionRejected`: không popup, không lỗi riêng, hộp thoại phiên hết hạn của F001 hiện lên.
- `DEC-002` quyết định màn hiện gì theo `SM-001` (header màn, khối Kudos và thanh tab luôn hiện; phần giữa đổi theo trạng thái):

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-002** | render | `SM-001` ở `Idle` hoặc `Loading` | Spinner thay cho ô chọn và nội dung giải; header màn và khối Kudos vẫn hiện | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:25-58`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:57-92` |
| **DEC-002** | render | `SM-001` ở `Success` (có ít nhất 1 giải) | Ô chọn kèm nội dung của giải đang chọn (A11) | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:25-58`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:57-92` |
| **DEC-002** | render | `SM-001` ở `Empty` (0 giải, không phải lỗi) | Ô chọn và nội dung giải ẩn; dòng "Chưa có giải thưởng"; không popup | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:25-58`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:57-92` |
| **DEC-002** | render | `SM-001` ở `Error` (chưa có dữ liệu; popup đang mở) | Ô chọn và nội dung giải ẩn, phần giữa trống; popup Đóng/Thử lại (cùng component với Home) | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:25-58`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:57-92` |
| **DEC-002** | render | `SM-001` ở `ErrorDismissed` (chưa có dữ liệu, đã Đóng) | Ô chọn và nội dung giải ẩn; phần giữa trống kèm gợi ý "Kéo xuống để tải lại" | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:25-58`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:57-92` |
| **DEC-002** | render | `SM-001` ở `Refreshing` | Nội dung cũ vẫn hiện; chỉ có chỉ báo kéo để làm mới | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:25-58`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:57-92` |
| **DEC-002** | render | `SM-001` ở `RefreshFailed` | Nội dung cũ vẫn hiện; popup Đóng/Thử lại; không rỗng, không gợi ý | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:25-58`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:57-92` |
| **DEC-002** | render | `SM-001` ở `SessionRejected` | Không thêm gì; hộp thoại phiên hết hạn của F001 hiện lên | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:25-58`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:57-92` |

**Result** · read-only — **không ghi dữ liệu**. Người dùng thấy nội dung giải hoặc đúng trạng thái tải/lỗi/rỗng, đúng `US007`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:62-66` → `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt:30-44` → `android/app/src/main/java/com/thanhdnv/saa/awards/SupabaseAwardRepository.kt:12-21`

<!-- No diagram: below threshold — một lần đọc, không ghi; rẽ nhánh nằm trong bảng DEC-002 và SM-001 (§ 4.3). -->

---

#### A8 · Tải lại awards trên màn Awards (Thử lại hoặc kéo để làm mới)
`—` → `AwardsViewModel#onPullToRefresh` / `AwardsViewModel#onErrorRetry`
`FR-218` `FR-409` `FR-410` `SM-001` `US007` · `SCR004_Awards`

**Who** · Sunner đang ở màn Awards; lệnh từ nút "Thử lại" của popup lỗi hoặc thao tác kéo để làm mới *(gate A0 — § 4.4)*
**FE** · Kéo xuống ở đầu màn Awards thì tải lại danh sách giải; chỉ báo kéo để làm mới hiện ở đầu trang, nội dung cũ vẫn hiện (`FR-410`); chỉ báo nằm ngay dưới header ghim nên vẫn thấy được (`FR-218`). "Thử lại" trên popup tải lại khi lần tải của Awards đang lỗi (`FR-409`). Cả hai chỉ liên quan tới lần tải của Awards: Home không bị tải lại và lỗi event không xuất hiện ở đây.
**BE** · Như A2 nhưng trên khối của `AwardsViewModel`: `onPullToRefresh` đưa `SM-001` sang `Refreshing` nếu đang có dữ liệu hoặc `Loading` nếu không, rồi chạy lại đúng luồng A7 (cùng `INT-001`); `onErrorRetry` chỉ chạy khi khối đang `Failed`.
**Rule** · Chấp nhận khi `SM-001` ở `Error`, `ErrorDismissed`, `RefreshFailed`, `Success` hoặc `Empty`; bỏ qua khi đang `Idle`, `Loading`, `Refreshing` hoặc `SessionRejected`. Giải đang chọn giữ nguyên qua lần tải lại nếu id còn trong dữ liệu mới; không còn thì về giải đầu và cuộn lên đầu (`BR-008`).
**Result** · read-only — **không ghi dữ liệu**. Thành công thì nội dung mới; lỗi thì popup hiện lại, nội dung cũ (nếu có) vẫn ở đó, đúng `US007`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:82-90`

<!-- No diagram: below threshold — quay lại luồng A7. -->

---

#### A9 · Đóng popup lỗi của màn Awards
`—` → `AwardsViewModel#onErrorClose`
`FR-206` `FR-409` `SM-001` `US007` · `SCR004_Awards`

**Who** · Sunner đang thấy popup lỗi tải trên màn Awards *(gate A0 — § 4.4)*
**FE** · Bấm "Đóng" thì popup tắt. Chưa có dữ liệu thì phần giữa của màn trống kèm gợi ý "Kéo xuống để tải lại" (cùng chuỗi với Home, `FR-206`); đã có dữ liệu (tải lại lỗi) thì nội dung cũ vẫn hiện, không rỗng, không gợi ý.
**BE** · `AwardsViewModel#onErrorClose` áp `BlockState#closed` như `HomeViewModel#onErrorClose`: `Error` sang `ErrorDismissed`, `RefreshFailed` về `Success`.
**Rule** · Chỉ chấp nhận khi `SM-001` ở `Error` hoặc `RefreshFailed`. Ở `ErrorDismissed`, kéo để làm mới (A8) là cách duy nhất tải lại.
**Result** · read-only — **không ghi dữ liệu**; người dùng biết cách tải lại sau khi đóng popup, đúng `US007`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:92-93`

<!-- No diagram: below threshold — một chuyển trạng thái UI. -->

---

#### A10 · Chọn một giải từ ô chọn
`—` → `AwardsViewModel#onAwardSelected` → `AwardsSelection#select`
`FR-209` `FR-210` `BR-008` `US004` · `SCR004_Awards`

**Who** · Sunner đã đăng nhập đang xem màn Awards khi dữ liệu đã có *(gate A0 — § 4.4)*
**FE** · Ô chọn hiện tên giải đang chọn (đúng ngôn ngữ) kèm mũi tên xuống (`FR-209`). Bấm ô thì popup menu bật ngay dưới ô, cùng kiểu `LanguageSelector` (nền tối, viền vàng nhạt, mục đang chọn được tô sáng), liệt kê 6 tên giải theo thứ tự hiển thị. Chọn một mục thì menu đóng, nội dung đổi sang giải đó và màn cuộn tới khối ảnh giải; chạm ra ngoài menu thì đóng, không đổi gì (`FR-210`). Không có thiết kế cho danh sách mở ra, nên kiểu theo `LanguageSelector` là quyết định của clarifications.
**BE** · `AwardsSelection#select` nhận id giải và trả lựa chọn mới theo `BR-008`; kèm cờ cuộn tới khối ảnh giải cho lần vẽ kế tiếp. Không gọi mạng.
**Rule**
- `BR-008` giải đang chọn xác định bằng id giải, mặc định giải đầu, giữ qua đổi ngôn ngữ và lùi về giải đầu nếu id không còn trong dữ liệu: chọn lại đúng giải đang chọn vẫn đóng menu và cuộn tới khối ảnh giải (Bin 2, § 4.4).
**Result** · read-only — **không ghi dữ liệu** (lựa chọn chỉ ở bộ nhớ). Người dùng thấy nội dung của giải vừa chọn, đúng `US004`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsSelection.kt:16-17` → `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:78` → `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsSelector.kt:49-114`

<!-- No diagram: below threshold — một sự kiện UI, một hàm thuần. -->

---

#### A11 · Dựng nội dung chi tiết của giải đang chọn theo ngôn ngữ
`—` → `AwardsUiMapper#toUi` + `AwardDetailFormatter`
`FR-208` `FR-211` `FR-212` `FR-213` `FR-217` `FR-218` `FR-406` `BR-001` `BR-002` `BR-005` `BR-006` `BR-007` `ALG-001` `US005` · `SCR004_Awards`

**Who** · Sunner đã đăng nhập đang xem màn Awards; chạy mỗi khi có dữ liệu mới, đổi giải đang chọn hoặc đổi ngôn ngữ *(gate A0 — § 4.4)*
**FE** · Từ trên xuống: header màn tĩnh "Sun* Annual Awards 2025" / "Hệ thống giải thưởng SAA 2025" (`FR-208`); ô chọn (A10); ảnh giải trong khung vuông viền vàng, căn giữa; hàng tên giải (biểu tượng mục tiêu + tên, vàng đậm); mô tả giữ ngắt đoạn (`FR-211`); nhãn "Số lượng giải thưởng" kèm số 2 chữ số và đơn vị (`FR-212`); nhãn "Giá trị giải thưởng" kèm 1..n dòng, mỗi dòng gồm số tiền định dạng theo ngôn ngữ và ghi chú (`FR-213`); cuối cùng là khối Kudos (A12). Header chung (logo, ô chọn ngôn ngữ, tìm kiếm, chuông) ghim ở trên cùng, không nằm trong cột cuộn: trong suốt ở đầu trang, đã cuộn thì có lớp nền mờ phía sau (hành vi do F003 định nghĩa); các lần cuộn tự động không để header che nội dung đích (`FR-218`). Khối giá trị ẩn cả nhãn lẫn dòng nếu giải không có dòng `award_prizes` (`FR-217`). Đổi ngôn ngữ thì mọi chữ vẽ lại ngay bằng dữ liệu đã tải, không gọi mạng, giải đang chọn giữ nguyên (`FR-406`).
**Request** · param `language` *(`VN` \| `EN` \| `JA`, từ F002)* · giải đang chọn (từ A6/A10) · các cột `name_*`, `description_*`, `image_key`, `quantity`, `quantity_unit_*` của `awards` và `amount_vnd`, `note_*`, `sort_order` của `award_prizes`
**BE** · Hàm thuần: chọn tên, mô tả, đơn vị, ghi chú theo `BR-001`; tra ảnh theo `BR-002`; mô tả giữ nguyên `\n` (xuống dòng) và `\n\n` (dòng trống) như trong dữ liệu; số lượng và tiền qua `AwardDetailFormatter` (`ALG-001`); dòng giá trị theo `BR-007`. Trả về dữ liệu cho một khối chi tiết và danh sách mục của popup (id + tên đã chọn ngôn ngữ).
**Rule**
- `BR-001` mỗi trường (tên, mô tả, đơn vị, ghi chú) chọn theo ngôn ngữ đang dùng, thiếu thì lùi về VN: áp riêng cho từng trường; trường của ngôn ngữ đang chọn bị `null` hoặc rỗng sau khi cắt khoảng trắng thì lấy bản VN của đúng trường đó (Bin 2, § 4.4).
- `BR-002` ảnh tra theo image key trong ánh xạ đóng gói trong app, key lạ dùng nền giải thưởng chung (Bin 2, § 4.4).
- **BR-005 — Số lượng luôn hiện tối thiểu 2 chữ số.** 1 thành "01", 2 thành "02", 10 thành "10"; đơn vị đi sau số, chọn theo ngôn ngữ (`FR-212`).
- **BR-006 — Tiền hiện theo ngôn ngữ đang dùng, từ số nguyên VND trong DB.** VN: "15.000.000 VNĐ"; EN và JA: "15,000,000 VND"; ghi chú của dòng (ví dụ "cho giải cá nhân") đi sau số tiền và chọn theo ngôn ngữ (`FR-213`).
- **BR-007 — Số dòng giá trị bằng số dòng `award_prizes` của giải, theo thứ tự cột thứ tự tăng dần.** Giải có 1 dòng hiện 1 khối giá trị; Signature 2025 - Creator có 2 dòng (cá nhân 5.000.000, tập thể 8.000.000) hiện 2 khối. Giải không có dòng nào: ẩn cả khối "Giá trị giải thưởng" (nhãn và dòng), không phải lỗi (`FR-217`, functional § 3 D007).
**Result** · read-only — **không ghi dữ liệu**. Người dùng thấy đủ thông tin của giải bằng ngôn ngữ mình chọn, đúng `US005`.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:25-58` → `android/app/src/main/java/com/thanhdnv/saa/awards/AwardDetailFormatter.kt:5-29` → `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardDetailContent.kt:43-79`

<!-- No diagram: below threshold — hàm thuần, không ghi, không bất đồng bộ. -->

---

#### A12 · Khối Sun* Kudos tĩnh ở cuối màn Awards
`—` → `AwardsBody`: dùng lại `KudosSection`, tham số `onKudosDetailClick`
`FR-214` `FR-412` `US005` · `SCR004_Awards`

**Who** · Sunner đã đăng nhập đang ở màn Awards, ở bất kỳ trạng thái tải nào *(gate A0 — § 4.4)*
**FE** · Cuối màn luôn có khối "Phong trào ghi nhận" / "Sun* Kudos", ảnh banner, đoạn "ĐIỂM MỚI CỦA SAA 2025" và nút "Chi tiết ↗" (`FR-214`). Bấm nút thì sang tab Kudos ở đầu trang, bộ lọc Kudos và trang carousel Highlight đang có giữ nguyên, không snackbar mới (`FR-412`). **Thay đổi:** bản đã ship hiện snackbar "Sắp ra mắt" và ở lại Awards. Nội dung khối giống hệt khối Kudos của Home vì dùng lại cùng component, không có logic riêng và không phụ thuộc dữ liệu tải.
**BE** · `AwardsBody` gọi `KudosSection` của F003 (`android/app/src/main/java/com/thanhdnv/saa/ui/home/components/KudosSection.kt:27-42` — cũng đang dùng cho Home) và `SignedInShellTabBody` hiện nối `onKudosDetailClick = onComingSoon` (`android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:54`). Kế hoạch *(planned)*: `SignedInShellTabBody` nối `onKudosDetailClick` vào lambda `onOpenKudos` (tên thiết kế; vỏ của F001 gọi `SignedInShellRoute#openKudos`, cùng kiểu `openAwards`; F003 nối cùng lệnh cho ba lối vào trên Home); `AwardsBody`, `AwardsRoute` và `KudosSection` không đổi chữ ký. F004 không tự dựng khối, snackbar hay điều hướng.
**Rule** · Chỉ chuyển tab một chiều sang Kudos qua `openKudos`: cuộn Kudos lên đầu, giữ bộ lọc và trang carousel (cách đặt lại vị trí cuộn và giữ bộ lọc do vỏ của F001 định; màn đích và lần tải đầu của Kudos do F005_KudosBoard). Không còn snackbar nào trên Awards từ khối này. Bấm lặp chỉ mở Kudos một lần vì tab đã đổi. Khối hiện ở mọi trạng thái tải của Awards (`FR-214`) nên nút bấm được cả khi Awards đang tải, lỗi hoặc rỗng và không đụng tới `AwardsState`.
**Result** · read-only — **không ghi dữ liệu của F004**; người dùng thấy khối Kudos ở cuối Awards và khi bấm thì sang tab Kudos ở đầu trang; quay lại tab Awards bằng thanh tab thì giải đang chọn, dữ liệu và vị trí cuộn như cũ (F001 giữ theo phiên), đúng `US005` (xem trọn màn Awards).
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:93-95` → `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:48-56`

<!-- No diagram: below threshold — dùng lại component, một sự kiện UI. -->

### 3.4 Edge cases

| Action | Scenario | Behavior |
|---|---|---|
| A1 | Mất mạng hoặc máy chủ lỗi khi tải | `SM-001` sang `Error`; popup chung của F003 hiện, vùng danh sách rỗng, header vẫn hiện |
| A1 | Bảng `awards` không có dòng nào | `SM-001` sang `Empty`; hiện "Chưa có giải thưởng" trong vùng, không popup |
| A1 | Supabase trả 401 khi tải | `validateSession` xác nhận phiên bị từ chối: `SM-001` sang `SessionRejected`, không popup, không lỗi riêng, hộp thoại phiên hết hạn của F001 (OK → xoá phiên → Login). Chưa xác nhận: `Error` / `RefreshFailed` thường |
| A1 | Cả event và awards cùng lỗi | F003 hiện một popup chung; mỗi khối giữ `SM-001`/trạng thái riêng |
| A1 | Chuyển tab Home ↔ Profile ↔ Awards | Home không tải lại; dữ liệu và vị trí cuộn giữ nguyên (`FR-407`); tab Awards tải riêng ở lần mở đầu (A7) |
| A1 | App về foreground | Không tải lại (`FR-407`); chỉ F001 kiểm tra phiên |
| A1 | Đổi ngôn ngữ khi đang `Loading` hoặc lỗi | Chữ tĩnh và popup đổi ngay; khi tải xong thẻ theo ngôn ngữ đang chọn |
| A1 · A7 | Cold start: phiên đã lưu chưa nạp xong lúc tải | `awaitSessionReady` chờ tối đa 3 giây rồi tải bình thường. Quá 3 giây hoặc không còn phiên: không gửi yêu cầu, lần tải thất bại như lỗi mạng (popup Đóng/Thử lại); không hiện nhầm "Chưa có giải thưởng" từ phản hồi `200 []` của vai trò `anon` |
| A2 | Kéo để làm mới hoặc Thử lại khi đang `Loading` hoặc `Refreshing` | Bỏ qua, không sinh thêm lần tải |
| A2 | Kéo để làm mới khi đang có dữ liệu | `Refreshing`: danh sách cũ vẫn hiện, chỉ có chỉ báo kéo để làm mới của F003; không spinner thay danh sách |
| A2 | Kéo để làm mới khi đang có dữ liệu nhưng lần tải lại lỗi | `RefreshFailed`: popup của F003 hiện, danh sách cũ vẫn hiện; sau "Đóng" danh sách cũ vẫn ở đó, không trạng thái rỗng, không gợi ý; "Thử lại" chạy `Refreshing` lần nữa |
| A2 | Thử lại khi chỉ khối event lỗi | Không gọi A2; khối giải thưởng không bị tải lại |
| A3 | Bấm "Đóng" rồi kéo để làm mới lỗi lần nữa | Popup hiện lại; nếu chưa có dữ liệu thì sau "Đóng" vẫn có gợi ý, nếu đã có dữ liệu thì danh sách cũ vẫn hiện |
| A4 | Tên hoặc mô tả EN/JA thiếu một trường | Trường thiếu lùi về VN, trường còn lại theo ngôn ngữ đang chọn (`BR-001`) |
| A4 | Image key không có trong app hoặc rỗng | Dùng nền giải thưởng chung (`BR-002`) |
| A4 | Mô tả dài hơn 3 dòng, hoặc ngắn hơn 3 dòng | Dài thì cắt + "…"; ngắn thì hiện đủ, không thêm dấu "…" |
| A4 | Mô tả có `\n` hoặc `\n\n` | Thẻ Home thay mỗi cụm bằng đúng một khoảng trắng, không thêm dòng trống (`BR-009`) |
| A5 · A6 | Bấm "Chi tiết" khi dữ liệu Awards chưa tải (lần mở tab đầu) | Chuyển sang Awards; id được giữ, màn hiện spinner rồi giải đúng id khi tải xong |
| A5 · A6 | Bấm "Chi tiết" khi giải đang chọn trên Awards khác | Đặt giải của thẻ và cuộn lên đầu, bỏ vị trí cuộn cũ |
| A5 | Bấm "Chi tiết" liên tiếp | Mở Awards một lần (tab đã đổi) |
| A6 | Id điểm vào không còn trong dữ liệu Awards | Lùi về giải đầu và cuộn lên đầu (`BR-008`) |
| A7 | Tải lỗi riêng của event trong lúc Awards tải ổn | Không popup trên Awards (event không liên quan màn này) |
| A7 | Mở tab Awards lần nữa sau khi đã tải | Không tải lại; giữ dữ liệu |
| A7 | Chưa có dữ liệu (đang tải, lỗi, rỗng) | Ô chọn và nội dung giải ẩn; header chung, banner, tiêu đề màn và khối Kudos vẫn hiện (`FR-216`) |
| A7 | Đăng xuất rồi đăng nhập lại | Khối về `Idle`; lần mở Awards đầu của phiên mới tải lại |
| A7 | Một dòng `award_prizes` hoặc `awards` có chữ VN trống | DB từ chối từ đầu (`FR-007`) nên không tới được app; nếu vẫn tới (dữ liệu tạo ngoài migration) thì cả lần tải lỗi (`Error`), như Home |
| A7 | Bảng `award_prizes` thiếu chính sách đọc hoặc khoá ngoại | Select lồng trả về giải không có dòng giá trị (RLS) hoặc lỗi; SC-010 chặn bằng pgTAP |
| A8 | Kéo để làm mới hoặc Thử lại khi đang `Loading` hoặc `Refreshing` | Bỏ qua |
| A8 | Làm mới xong, giải đang chọn bị xoá khỏi dữ liệu | Lùi về giải đầu theo `sort_order` và cuộn lên đầu (`BR-008`) |
| A9 | Bấm "Đóng" rồi kéo để làm mới lỗi lần nữa | Popup hiện lại; có dữ liệu thì nội dung cũ vẫn hiện |
| A10 | Chọn lại đúng giải đang chọn | Menu đóng, màn vẫn cuộn tới khối ảnh giải |
| A10 | Chạm ra ngoài menu hoặc Back hệ thống khi menu mở | Menu đóng, lựa chọn giữ nguyên (Back khi menu mở chỉ đóng menu; Back khi menu đóng do F001) |
| A10 | Đổi ngôn ngữ khi menu mở | Nhãn mục và ô chọn đổi ngôn ngữ ngay; lựa chọn giữ nguyên |
| A11 | Giải 1 dòng giá trị / 2 dòng giá trị | Hiện 1 / 2 khối "Giá trị giải thưởng" theo `BR-007` |
| A11 | Số lượng từ 100 trở lên | Hiện đủ chữ số (2 chữ số là tối thiểu, `BR-005`; `AwardDetailFormatter#quantity`) |
| A11 | Giải không có dòng `award_prizes` | Ẩn cả khối "Giá trị giải thưởng" (nhãn và dòng); không lỗi, không popup (`FR-217`) |
| A11 | Tên hoặc mô tả hoặc đơn vị hoặc ghi chú EN/JA thiếu | Từng trường lùi về VN (`BR-001`) |
| A11 | Image key lạ | Nền giải thưởng chung (`BR-002`) |
| A8 · A11 | Cuộn khi header ghim | Header đứng yên ở trên cùng; trong suốt ở đầu trang, có lớp nền mờ khi nội dung đã cuộn lên dưới header; chỉ báo kéo để làm mới thấy được dưới header; cuộn tự động tới khối ảnh giải không bị header che (`FR-218`) |
| A12 | Bấm "Chi tiết" của Kudos liên tiếp | Mở Kudos một lần (tab đã đổi), không snackbar |
| A12 | Bấm "Chi tiết" của Kudos khi Awards đang tải, lỗi hoặc rỗng | Vẫn sang Kudos (khối luôn hiện, nút không phụ thuộc dữ liệu Awards); trạng thái tải của Awards không đổi |
| A12 | Bấm "Chi tiết" của Kudos khi Kudos chưa tải (lần mở tab đầu) | Sang Kudos; màn Kudos tự tải (F005_KudosBoard sở hữu lần tải), Awards không bị ảnh hưởng |
| A1-A12 | Gọi khi chưa đăng nhập | Không xảy ra từ UI (vỏ chỉ mở sau đăng nhập); nếu gọi thẳng API thì `anon` đọc được 0 dòng, ghi bị chặn (A0 § 4.4) |

## 4. Shared Foundation

### 4.1 Components

| Component | Responsibility | Used in | File |
|---|---|---|---|
| `AwardsSection` | Vùng Awards trên Home: header tĩnh, danh sách cuộn ngang, dòng rỗng và gợi ý "Kéo xuống để tải lại" | A1, A3 | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt` |
| `AwardCard` | Một thẻ giải Home: ảnh, tên, mô tả cắt 3 dòng, link "Chi tiết ↗" kèm nhãn trợ năng | A4, A5 | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardCard.kt` |
| `HomeViewModel` + `BlockLoader` *(thay `AwardListViewModel`)* | Giữ khối awards của Home trong `HomeState`, gọi `INT-001`, nhận lệnh tải lại và đóng lỗi; dùng chung với khối event của F003; `BlockLoader<S, T>` đã tổng quát hoá để `AwardsViewModel` dùng lại, và chờ `AuthRepository#awaitSessionReady` trước mỗi lần gọi `fetch` | A1, A2, A3, A7 | `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt`, `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt` |
| `BlockState` *(thay `AwardListStateReducer`)* | Các phép chuyển thuần (`started`, `failed`, `sessionRejected`, `closed`) của trạng thái một khối; Awards dùng lại cho khối của mình | A1, A2, A3, A7, A8, A9 | `android/app/src/main/java/com/thanhdnv/saa/home/BlockState.kt` |
| `AwardRepository` / `SupabaseAwardRepository` | Đọc bảng `awards` qua supabase-kt (`INT-001`), sắp theo `sort_order`, kèm `award_prizes` lồng qua khoá ngoại (cũng sắp theo `sort_order`) | A1, A2, A7, A8 | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardRepository.kt`, `android/app/src/main/java/com/thanhdnv/saa/awards/SupabaseAwardRepository.kt` |
| `HomeUiMapper` + `AwardImageResolver` *(thay `AwardCardMapper`)* | Hàm thuần chọn trường theo ngôn ngữ, tra ảnh theo image key, thay các cụm xuống dòng bằng khoảng trắng; nhãn trợ năng dựng ở `AwardCard` từ tên đã chọn | A4 | `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeUiMapper.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/AwardImageResolver.kt` |
| `LocalizedText` | Chọn một trường theo ngôn ngữ, lùi về VN; dùng cho cả đơn vị và ghi chú mới | A4, A11 | `android/app/src/main/java/com/thanhdnv/saa/content/LocalizedText.kt` |
| `KudosSection`, `LoadErrorDialog`, `HomeLoadingIndicator`, `HomeReloadHint` | Thành phần của F003 mà màn Awards dùng lại nguyên (khối Kudos, popup Đóng/Thử lại, spinner, gợi ý); F004 không sao chép | A7, A9, A12 | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/KudosSection.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/LoadErrorDialog.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/HomeLoadingIndicator.kt` |
| `LanguageSelector` | Kiểu popup menu (nền tối, viền vàng nhạt, mục đang chọn tô sáng) mà ô chọn giải bắt chước; F002 sở hữu component | A10 | `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageSelector.kt` |
| `AwardsViewModel` | `AwardsState` = khối `BlockState` của Awards + `AwardsSelection`; tải ở lần mở đầu (`onOpened`), tải lại, đóng lỗi; phạm vi Activity, về trạng thái đầu khi `SignedOut` | A6, A7, A8, A9, A10 | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt` |
| `AwardsSelection` | Giá trị bất biến giữ giải đang chọn theo id kèm yêu cầu cuộn một lần (mặc định giải đầu, đặt từ điểm vào, chọn từ menu, lùi về giải đầu) | A6, A10 | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsSelection.kt` |
| `AwardsUiMapper` + `AwardDetailFormatter` | Hàm thuần dựng nội dung chi tiết, định dạng số lượng và tiền | A11 | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt`, `android/app/src/main/java/com/thanhdnv/saa/awards/AwardDetailFormatter.kt` |
| `AwardsRoute`, `AwardsBody`, `AwardsSelector`, `AwardDetailContent` | Khung màn Awards (cuộn dọc, kéo để làm mới, header chung ghim ở trên cùng qua `PinnedHeaderScreen` của F003), ô chọn và popup menu, khối chi tiết, khối Kudos tái dùng | A10, A11, A12 | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsRoute.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsSelector.kt`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardDetailContent.kt` |
| Migration `awards` + `award_prizes` + `seed.sql` | Migration đầu tạo bảng `awards`, bật RLS, thu hồi quyền ghi; migration `20261203071125_add_award_quantity_and_prizes.sql` thêm cột số lượng và đơn vị, bảng `award_prizes` kèm chính sách và grant, viết lại mô tả Signature và MVP có `\n`, backfill DB đã seed bằng cách khớp theo `sort_order` + `image_key` (lệch thì cả migration dừng; cách gỡ nằm ở phần đầu tệp); `seed.sql` nạp 6 giải và 7 dòng giá trị khi `supabase db reset` | A0 | `backend/supabase/migrations/20261202061513_create_awards_table.sql`, `backend/supabase/migrations/20261203071125_add_award_quantity_and_prizes.sql`, `backend/supabase/seed.sql` |

### 4.2 Data Model

```mermaid
erDiagram
    awards ||--o{ award_prizes : "has 1..n prize rows"
    awards {
        uuid id
        integer sort_order
        text image_key
        integer quantity
        text quantity_unit_vn
        text quantity_unit_en
        text quantity_unit_ja
    }
    award_prizes {
        uuid id
        uuid award_id "FK to awards.id, on delete cascade"
        integer sort_order
        bigint amount_vnd
        text note_vn
        text note_en
        text note_ja
    }
```

#### Key Entities

| Entity | Table | Key Columns | Purpose |
|--------|-------|-------------|---------|
| `Award` (`AwardRecord`) | `awards` | `id`; `image_key`; `sort_order`; `name_vn`, `name_en`, `name_ja`; `description_vn`, `description_en`, `description_ja`; `quantity`; `quantity_unit_vn`, `quantity_unit_en`, `quantity_unit_ja` | Một giải thưởng: tên, mô tả và đơn vị số lượng ba ngôn ngữ, số lượng giải, image key để tra ảnh, thứ tự hiển thị. Hậu tố `_vn/_en/_ja` cùng quy ước với bảng `event` của F003. Bản VN bắt buộc có (nền cho `BR-001`); EN/JA có thể trống. Mô tả VN (và EN/JA theo cùng cấu trúc đoạn) có thể chứa `\n` và `\n\n` (`FR-006`). **Đổi so với bản đã ship:** trước đây không có cột số lượng hay giá trị giải (FR-003 cũ) |
| `AwardPrize` | `award_prizes` | `id`; `award_id` (khoá ngoại tới `awards.id`, `ON DELETE CASCADE`); `sort_order`; `amount_vnd` (bigint, số nguyên VND); `note_vn`, `note_en`, `note_ja` | 1..n dòng giá trị của một giải: số tiền và ghi chú ba ngôn ngữ (ví dụ "cho mỗi giải thưởng", "cho giải cá nhân"). Thứ tự dòng theo `sort_order`; duy nhất theo (`award_id`, `sort_order`). Bảng mới của migration `20261203071125_add_award_quantity_and_prizes.sql` |

**Ràng buộc dữ liệu (`FR-007`)** — ở mức DB (NOT NULL / CHECK trong migration `20261203071125_add_award_quantity_and_prizes.sql`: `awards_quantity_positive`, `awards_quantity_unit_vn_not_blank`, `award_prizes_amount_vnd_positive`, `award_prizes_note_vn_not_blank`): `awards.quantity` NOT NULL và lớn hơn 0; `awards.quantity_unit_vn` NOT NULL và không trống sau khi cắt khoảng trắng; `award_prizes.amount_vnd` lớn hơn 0; `award_prizes.note_vn` không trống sau khi cắt khoảng trắng. Dòng vi phạm bị DB từ chối nên không tới được app. Một giải không có dòng `award_prizes` nào là hợp lệ (không có ràng buộc "ít nhất 1 dòng"): màn Awards ẩn khối "Giá trị giải thưởng" (`FR-217`). Đơn vị và ghi chú EN/JA vẫn cho phép trống (lùi về VN, `BR-001`).

**Seed 6 giải (`FR-002`)** — thứ tự cố định theo `sort_order`; `image_key` đã chốt trong `backend/supabase/seed.sql` và `AwardImageResolver` (6 key khớp nhau). Mỗi giải thêm số lượng, đơn vị và dòng giá trị (nguyên văn lấy từ `plans/261202-1026-home-screen/momorph/award-texts-from-figma.md`):

| sort_order | image_key | name_vn | quantity | quantity_unit_vn | award_prizes (amount_vnd · note_vn) |
|---|---|---|---|---|---|
| 1 | `top_talent` | Top Talent | 10 | Cá nhân | 7000000 · cho mỗi giải thưởng |
| 2 | `top_project` | Top Project | 2 | Tập thể | 15000000 · cho mỗi giải thưởng |
| 3 | `top_project_leader` | Top Project Leader | 3 | Cá nhân | 7000000 · cho mỗi giải thưởng |
| 4 | `best_manager` | Best Manager | 1 | Cá nhân | 10000000 · cho mỗi giải thưởng |
| 5 | `signature_2025_creator` | Signature 2025 - Creator | 1 | Cá nhân hoặc tập thể | 5000000 · cho giải cá nhân; 8000000 · cho giải tập thể |
| 6 | `mvp` | MVP (Most Valuable Person) | 1 | Cá nhân | 15000000 · cho giải cá nhân |

Tên giải thứ 6 giữ đúng như màn award MVP trong Figma (`MVP (Most Valuable Person)`), không rút gọn thành "MVP"; clarifications chỉ gọi tắt là "MVP". `name_vn` và `description_vn` lấy nguyên văn từ file award-texts nói trên (Top Talent từ màn web `zFYDgyj_pD`, 5 giải còn lại từ các màn award iOS), chỉ cắt khoảng trắng đầu/cuối và gộp khoảng trắng đôi, nay thêm ngắt đoạn ở đúng chỗ Figma render: chỉ mô tả của Signature 2025 - Creator (`\n\n`, dòng trống) và MVP (`\n`, xuống dòng) mang ngắt đoạn, Top Talent (theo bản render web) và 3 giải còn lại là một đoạn (vị trí cụ thể theo ảnh `momorph/award-mvp-top.png` và các màn award khác); không chép lại nội dung ở đây (DRY). `name_en/ja`, `description_en/ja`, `quantity_unit_en/ja` và `note_en/ja` do agent soạn; mỗi dòng seed mang chú thích SQL "pending native review" cho phần EN/JA. Dữ liệu Figma nhập từ MoMorph V1 nên chữ trong `character` mất ngắt dòng; thứ tự ngắt đoạn lấy từ ảnh render.

#### Polymorphic Behavior

N/A — no discriminator fields in Key Entities.

### 4.3 State Management

### Trạng thái tải danh sách giải thưởng gồm Idle, Loading, Success, Empty, Error, ErrorDismissed, Refreshing, RefreshFailed, SessionRejected (SM-001)
**kind:** ui
**Linked FR:** FR-402
**Source:** `android/app/src/main/java/com/thanhdnv/saa/home/BlockState.kt:4-56`

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> Loading : A1 Home vào lớp vỏ / A7 Awards mở tab lần đầu
    Loading --> Success : A1 A7 có ít nhất 1 giải
    Loading --> Empty : A1 A7 không có giải nào
    Loading --> Error : A1 A7 lỗi tải
    Loading --> SessionRejected : A1 A7 Supabase trả 401
    Error --> ErrorDismissed : A3 A9 bấm Đóng
    Error --> Loading : A2 A8 bấm Thử lại
    Success --> Refreshing : A2 A8 kéo để làm mới
    Refreshing --> Success : A2 A8 tải lại thành công
    Refreshing --> RefreshFailed : A2 A8 tải lại lỗi
    RefreshFailed --> Success : A3 A9 bấm Đóng
```

Trong mã: `Idle` = `BlockState.Idle`, `Loading` = `BlockState.Loading`, `Success` = `Loaded`, `Empty` = `Loaded` với danh sách rỗng (UI `AwardsBlockUi.NoAwards`), `Error` = `Failed(null)`, `ErrorDismissed` = `Dismissed`, `Refreshing` = `Loaded(refreshing = true)`, `RefreshFailed` = `Failed(dữ liệu cũ)`, `SessionRejected` = `SessionRejected`.

**Hai bản của cùng một máy trạng thái:** khối awards của Home (HomeViewModel; `Idle` → `Loading` khi vào vỏ) và khối của màn Awards (`AwardsViewModel`; `Idle` → `Loading` ở lần mở tab đầu, A7). Hai khối độc lập: trạng thái hay lỗi của khối này không đổi khối kia.

**Action transitions:** guard và hệ quả của từng cạnh nằm ở Rule/Result của action ghi trên cạnh (§ 3) — không lặp lại ở đây. `FR-403` (popup lỗi do F003 hiện; gợi ý sau "Đóng"), `FR-404` (dòng rỗng) và `FR-602` (401 chuyển cho F001) là phần hiển thị hoặc định tuyến của các trạng thái tương ứng, nằm trong bảng `DEC-001`/`DEC-002` và Rule của A1/A7. `Refreshing` và `RefreshFailed` chỉ xảy ra khi đã có dữ liệu: nội dung cũ luôn hiện, chỉ chỉ báo kéo để làm mới và popup lỗi thay đổi. Để sơ đồ gọn, các cạnh sau không vẽ nhưng vẫn đúng: `ErrorDismissed` và `Empty` sang `Loading` khi kéo để làm mới (chưa có dữ liệu thì dùng spinner), `Refreshing` sang `SessionRejected` khi Supabase trả 401, `RefreshFailed` sang `Refreshing` khi bấm Thử lại (A2, A8), và mọi trạng thái về `Idle` khi đăng xuất. `SessionRejected` là trạng thái cuối: F001 xoá phiên và đưa về Login.

### 4.4 Shared Rules

#### Bin 3 — cross-cutting, belongs to no single action

**A0 · FR-001 / FR-002 / FR-003 / FR-004 / FR-005 / FR-006 / FR-007 — Dữ liệu giải thưởng nằm trong `awards` và `award_prizes`, seed đúng 6 giải, số lượng và giá trị giải được lưu.**
Nền dữ liệu cho A1, A4, A7, A11, không thuộc riêng action nào: bảng `awards` lưu tên, mô tả VN/EN/JA, image key, thứ tự (`FR-001`); `backend/supabase/seed.sql` seed đúng 6 giải theo thứ tự ở § 4.2 (nạp khi `supabase db reset`, không phải bởi migration; migration chỉ tạo bảng, RLS và quyền), phần EN/JA kèm chú thích SQL "pending native review" (`FR-002`). **Đổi so với bản đã ship:** quyết định "số lượng và giá trị giải không có cột nào" (`FR-003` cũ, YAGNI chờ màn Award Detail) bị thay vì màn Awards đã được làm: `FR-003` nay nói số lượng và giá trị giải được lưu và hiện trên màn Awards, không hiện trên Home. `FR-004`: `awards.quantity` (int) và `awards.quantity_unit_vn/en/ja`; `FR-005`: bảng `award_prizes(award_id, sort_order, amount_vnd bigint, note_vn/en/ja)` chứa 1..n dòng cho mỗi giải; `FR-006`: mô tả VN được viết lại trong migration với `\n` (xuống dòng) và `\n\n` (dòng trống) ở đúng chỗ Figma render ngắt đoạn; chỉ Signature 2025 - Creator và MVP có ngắt đoạn (4 giải còn lại một đoạn), EN/JA theo cùng cấu trúc đoạn; `FR-007`: DB ràng buộc `awards.quantity` NOT NULL và > 0, `awards.quantity_unit_vn` NOT NULL và không trống, `award_prizes.amount_vnd` > 0, `award_prizes.note_vn` không trống; giải không có dòng `award_prizes` vẫn hợp lệ.
**Source:** `backend/supabase/migrations/20261202061513_create_awards_table.sql:7-17` → `backend/supabase/migrations/20261203071125_add_award_quantity_and_prizes.sql:35-123` → `backend/supabase/seed.sql:28-87`

**A0 · FR-601 / BR-004 — Chỉ người đã đăng nhập đọc được `awards` và `award_prizes`; người chưa đăng nhập đọc 0 dòng; không ai ghi được qua API.**
Áp dụng cho mọi action của feature. Hai lớp chặn ghi: bật RLS với duy nhất một chính sách đọc cho vai trò đã đăng nhập (không có chính sách ghi nào), và thu hồi (REVOKE) quyền INSERT/UPDATE/DELETE của `anon` và `authenticated` trên bảng (`BR-004`). Người chưa đăng nhập (`anon`) vẫn gửi được truy vấn đọc nhưng nhận 0 dòng vì không có chính sách cho vai trò này (`FR-601`). Seed chạy bằng quyền chủ bảng khi `db reset`, không đi qua API. Bảng `award_prizes` lặp đúng khuôn này (bật RLS, một chính sách SELECT cho `authenticated`, revoke all rồi grant select); thiếu chính sách trên bảng con thì select lồng trả giải không có dòng giá trị mà không báo lỗi.
**Source:** `backend/supabase/migrations/20261202061513_create_awards_table.sql:19-34` → `backend/supabase/migrations/20261203071125_add_award_quantity_and_prizes.sql:125-138` → `backend/supabase/tests/database/awards_rls.test.sql:7-198`, `backend/supabase/tests/database/award_prizes_rls.test.sql:8-145`
```text
bat RLS tren awards va award_prizes
chinh sach doc: cho phep SELECT, vai tro authenticated, dieu kien luon dung
khong co chinh sach INSERT / UPDATE / DELETE cho vai tro nao
REVOKE ALL tren bang khoi anon va authenticated, roi GRANT SELECT
anon: SELECT tra ve 0 dong (khong co chinh sach)
```

#### Bin 2 — used by ≥2 named actions

**BR-001 — Mỗi trường chọn theo ngôn ngữ đang dùng, thiếu thì lùi về VN.**
Used in: **A4** · **A11**. Áp riêng cho từng trường (tên, mô tả; với màn Awards thêm đơn vị và ghi chú): trường của ngôn ngữ đang chọn bị `null` hoặc rỗng sau khi cắt khoảng trắng thì lấy bản VN của đúng trường đó; trường kia vẫn theo ngôn ngữ đang chọn (`FR-205`). Một `LocalizedText` mới cho đơn vị và ghi chú dùng đúng hàm này.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/content/LocalizedText.kt:6-25`
```text
pick(language):
  chosen = value of language (VN / EN / JA)
  if chosen is null or blank -> return vn
  return chosen
```

**BR-002 — Ảnh tra theo image key trong ánh xạ đóng gói sẵn trong app, key lạ dùng nền giải thưởng chung.**
Used in: **A4** · **A11**. Key `null`, rỗng hoặc không có trong ánh xạ đều ra nền chung; không có thư viện tải ảnh (`FR-204`). Màn Awards dùng cùng ánh xạ để vẽ ảnh giải lớn.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/home/AwardImageResolver.kt:11-23`
```text
resolve(imageKey):
  if imageKey in images -> return images[imageKey]
  return generic award background
```

**BR-003 — Thứ tự do cột thứ tự quyết định, app không tự sắp lại.**
Used in: **A1** · **A7**. Danh sách giải (cả Home và Awards) và các dòng giá trị của một giải lấy theo cột thứ tự tăng dần của chính bảng; 6 giải seed theo đúng thứ tự Top Talent, Top Project, Top Project Leader, Best Manager, Signature 2025 - Creator, MVP. Menu chọn giải trên màn Awards liệt kê theo cùng thứ tự.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/awards/SupabaseAwardRepository.kt:14-18`
```text
select awards order by sort_order ascending
embed award_prizes order by sort_order ascending (referencedTable)
```

**BR-008 — Giải đang chọn xác định bằng id, mặc định giải đầu, giữ qua đổi ngôn ngữ, lùi về giải đầu nếu id không còn.**
Used in: **A6** · **A8** · **A10**. Lựa chọn là id giải (không phải tên vì tên đổi theo ngôn ngữ, cũng không phải `image_key` vì không duy nhất). Mặc định là giải đầu theo thứ tự hiển thị; điểm vào (A6) hoặc menu (A10) đặt id mới; đổi ngôn ngữ không đổi id; làm mới (A8) mà id không còn trong dữ liệu, hoặc id điểm vào của "Chi tiết" (A6) không còn, thì về giải đầu và cuộn lên đầu. Lựa chọn chỉ ở bộ nhớ: vòng đời (giữ khi đổi tab, về giải đầu khi đăng xuất hoặc khởi động lại) thuộc F001.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsSelection.kt:19-28`
```text
effective(selectedId, awards):
  if awards is empty -> none
  if selectedId in awards.ids -> selectedId
  return awards.first.id    # fallback này cũng yêu cầu cuộn lên đầu
```

### 4.5 Algorithms & Integrations

### Định dạng số lượng và tiền theo ngôn ngữ (ALG-001)
**Linked FR:** FR-213
**Used in:** A11
**Source:** `android/app/src/main/java/com/thanhdnv/saa/awards/AwardDetailFormatter.kt:5-29`
**Input:** số lượng (int), số tiền `amount_vnd` (bigint), ngôn ngữ (`VN` \| `EN` \| `JA`) · **Output:** chuỗi số lượng 2 chữ số tối thiểu; chuỗi tiền kèm đơn vị tiền · **Complexity:** N/A
**Description:** Hàm thuần, kiểm bằng unit test RED-first (SC-007). Số lượng đệm số 0 bên trái tới tối thiểu 2 chữ số (`BR-005`, `FR-212`). Tiền là số nguyên VND, không có phần thập phân; phân tách hàng nghìn bằng dấu chấm và hậu tố " VNĐ" cho VN, bằng dấu phẩy và hậu tố " VND" cho EN và JA (`BR-006`).

**Pseudocode:**
```text
formatQuantity(n):  pad n with leading zeros to at least 2 digits
formatMoney(vnd, language):
  digits = vnd as integer text
  if language == VN: group thousands with "." ; suffix " VNĐ"
  else:              group thousands with "," ; suffix " VND"
  example VN: 15000000 -> "15.000.000 VNĐ"; EN/JA: -> "15,000,000 VND"
```

### Đọc danh sách giải thưởng từ Supabase bằng supabase-kt (INT-001)
**Linked FR:** FR-405
**Used in:** A1 → A2, A7 → A8
**Source:** `android/app/src/main/java/com/thanhdnv/saa/awards/SupabaseAwardRepository.kt:12-21` → `android/app/src/main/java/com/thanhdnv/saa/auth/SupabaseClientFactory.kt:35-45`
**Type:** api-call
**Target:** Supabase PostgREST, bảng `awards` (local stack), kèm `award_prizes` lồng qua khoá ngoại
**Payload:** không có thân yêu cầu; truy vấn lấy mọi cột, sắp theo `sort_order` tăng dần (kèm dòng giá trị `award_prizes` sắp theo `sort_order`); xác thực bằng phiên của Sunner đang đăng nhập
**Failure handling:** không tự thử lại; yêu cầu chỉ được gửi sau khi `AuthRepository#awaitSessionReady` trả `true` (tối đa 3 giây), không thì coi như lỗi mạng và không gửi. Trả 401 thì khối của tab gọi (`HomeViewModel` hoặc `AwardsViewModel`) gọi `validateSession`; phiên bị từ chối mới sang `SessionRejected` và chuyển cho hộp thoại phiên hết hạn của F001 (`FR-602`); mọi lỗi khác (mạng, máy chủ) đưa `SM-001` sang `Error` (chưa có dữ liệu) hoặc `RefreshFailed` (đã có dữ liệu, giữ nội dung cũ) và popup hiện, người dùng bấm Thử lại (A2/A8) hoặc kéo để làm mới. Thời gian chờ theo mặc định của SDK, giá trị cụ thể TBD.

### 4.6 Configuration

```text
FALLBACK_LANGUAGE = VN            # ngôn ngữ dùng khi thiếu bản dịch của một trường (A4, A11)
DESCRIPTION_MAX_LINES = 3         # số dòng mô tả hiển thị trên thẻ Home trước khi cắt bằng "…" (A4)
QUANTITY_MIN_DIGITS = 2           # số chữ số tối thiểu của số lượng giải trên màn Awards (A11)
SESSION_READY_WAIT = 3 seconds    # thời gian tối đa một lần tải chờ phiên sẵn sàng; quá hạn thì không gửi yêu cầu (A1, A7)
```

**Client behavior:** see behavior-logic.md, permissions.md, architecture.md

## 5. Verification & Technical Notes

### 5.1 Technical Verification

Theo clarifications: phần UI theo `visual-contract` (tester so ảnh chụp thiết bị với Figma); logic thuần (chọn giải, ánh xạ dữ liệu, định dạng tiền và số lượng, quy trạng thái) viết unit test RED-first; SQL/RLS bằng pgTAP; mở rộng E2E trên thiết bị A22 thêm đường Home → Awards → đổi giải.

- **SC-001** *(A4, A11)* Chọn trường theo ngôn ngữ: ngôn ngữ đang chọn có giá trị thì dùng; `null`/rỗng thì lùi về VN theo từng trường độc lập (tên, mô tả, đơn vị, ghi chú); nhãn trợ năng của link Home là "Chi tiết" + tên đang hiển thị (unit test RED-first) (covers FR-205, FR-207, BR-001)
- **SC-002** *(A4, A11)* Ánh xạ image key: 6 key đã biết ra đúng ảnh; key lạ, `null`, rỗng ra nền chung (unit test RED-first) (covers FR-204, BR-002)
- **SC-003** *(A1, A2, A3)* Quy trạng thái danh sách Home: vào lớp vỏ → `Loading`; có dòng → `Success`; không dòng → `Empty` (không phải lỗi); lỗi → `Error`; 401 → `SessionRejected` (không popup); `Error` + đóng → `ErrorDismissed`; thử lại hoặc kéo để làm mới khi chưa có dữ liệu → `Loading`; kéo để làm mới khi đã có dữ liệu → `Refreshing` (danh sách cũ giữ nguyên), lỗi → `RefreshFailed`, đóng → `Success` (không rỗng, không gợi ý); tải lại khi đang `Loading` hoặc `Refreshing` bị bỏ qua (unit test RED-first) (covers FR-402, FR-403, FR-404, FR-206, FR-407, FR-602, DEC-001, SM-001)
- **SC-004** *(A0)* pgTAP của `awards`: `anon` đọc được 0 dòng; người đã đăng nhập đọc đủ 6 dòng đúng thứ tự `sort_order`; không vai trò nào thêm/sửa/xoá được qua API (bị chặn bởi RLS và REVOKE) (covers FR-002, FR-601, BR-004, BR-003)
- **SC-005** *(A1, A4)* Visual: ảnh chụp vùng Awards trên Home (header, thẻ, mô tả cắt 3 dòng + "…", link "Chi tiết ↗", dòng rỗng và gợi ý sau "Đóng") so với Figma, do tester đánh giá; thẻ Home không đổi hình sau khi mô tả có `\n` (covers FR-201, FR-202, FR-203, FR-215)
- **SC-006** *(A5, A12)* Bấm "Chi tiết" trên thẻ Home mở Awards với đúng giải (đối chiếu SC-008); bấm "Chi tiết" của khối Kudos trên Awards gọi `openKudos` đúng một lần và không gọi snackbar (unit test RED-first cho chỗ nối ở vỏ; cuộn lên đầu và giữ bộ lọc do `openKudos` của F001 kiểm; visual-contract: tester chụp thiết bị Kudos mở từ Awards, Awards giữ giải đang chọn khi quay lại) (covers FR-401, FR-412)
- **SC-007** *(A11)* Định dạng: số lượng 1/2/10 ra "01"/"02"/"10"; 15000000 ra "15.000.000 VNĐ" ở VN và "15,000,000 VND" ở EN/JA; dòng giá trị theo `award_prizes` (1 dòng, 2 dòng của Signature) (unit test RED-first) (covers FR-212, FR-213, BR-005, BR-006, BR-007, ALG-001)
- **SC-008** *(A5, A6, A10)* Chọn giải: mặc định giải đầu; điểm vào từ tab/ABOUT AWARD ra giải đầu, từ "Chi tiết" ra đúng id của thẻ (kể cả `image_key` trùng); chọn từ menu đổi id; đổi ngôn ngữ giữ id; id không còn (sau làm mới, hoặc id đích của "Chi tiết") thì về giải đầu; đều kèm cờ cuộn đúng, gồm cuộn lên đầu khi lùi về giải đầu (unit test RED-first) (covers FR-102, FR-209, FR-210, FR-401, BR-008)
- **SC-009** *(A7, A8, A9)* Trạng thái riêng của Awards: tải chỉ ở lần mở đầu và không tải lại khi mở tab lần nữa; lỗi event không mở popup Awards; Thử lại/kéo để làm mới chỉ tải awards; đăng xuất đưa về `Idle`; mỗi lần tải chờ phiên sẵn sàng, không có phiên thì không gửi yêu cầu (unit test RED-first) (covers FR-216, FR-408, FR-409, FR-410, FR-411, DEC-002, SM-001)
- **SC-010** *(A0)* pgTAP mới: `awards` có `quantity` và 3 cột đơn vị; `award_prizes` đúng schema và khoá ngoại tới `awards`; RLS bật, một chính sách đọc cho `authenticated`, `anon` 0 dòng, không ghi được; seed có 6 giải và 7 dòng giá trị (Signature 2 dòng); mô tả VN có `\n` và `\n\n` đúng vị trí; ràng buộc: insert `quantity` null hoặc không dương, `quantity_unit_vn` null hoặc trống, `amount_vnd` không dương, `note_vn` trống đều bị từ chối, còn giải không có dòng `award_prizes` vẫn insert được; `award_prizes_rls.test.sql` 33 test, `awards_rls.test.sql` 36 test (covers FR-004, FR-005, FR-006, FR-007, FR-601, BR-004)
- **SC-011** *(A10, A11, A12)* Visual: ảnh chụp màn Awards (MVP; Signature với 2 dòng giá trị; popup mở; trạng thái tải/lỗi/rỗng, trong đó ô chọn và chi tiết ẩn; một giải không có dòng giá trị thì khối giá trị ẩn) so với Figma `b2BuS8HYIt` và các màn award khác, do tester đánh giá; không có thiết kế cho popup mở nên đối chiếu với kiểu `LanguageSelector` (covers FR-208, FR-209, FR-210, FR-211, FR-212, FR-213, FR-214, FR-216, FR-217)
- **SC-012** *(A5, A6, A10)* E2E trên thiết bị A22: Home → "Chi tiết" một thẻ → Awards đúng giải → đổi giải bằng menu → nội dung đổi (covers FR-401, FR-209, FR-210)
- **SC-013** *(A8, A11)* Visual: header chung ghim khi cuộn trên Awards — trong suốt ở đầu trang, lớp nền mờ phía sau khi đã cuộn và liền với lớp phủ thanh trạng thái, chỉ báo kéo để làm mới thấy được dưới header, cuộn tự động tới khối ảnh giải không bị header che; tester chụp thiết bị. Figma không vẽ trạng thái đã cuộn nên đối chiếu theo quyết định trong clarifications.md chứ không theo ảnh Figma (covers FR-218)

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

#### US003 *(A5, A6)*

**Independent Test:** Trên Home bấm "Chi tiết" của một thẻ giải (không phải thẻ đầu), rồi quay về Home và bấm "Chi tiết" của thẻ khác.

**Acceptance Scenarios:**

1. **Given** danh sách thẻ đã hiện, **When** bấm "Chi tiết" của thẻ Top Project, **Then** sang màn Awards, ô chọn hiện Top Project, nội dung là của Top Project và màn ở đầu trang; không có snackbar "Sắp ra mắt".
2. **Given** đang ở Awards với giải MVP được chọn, **When** quay về Home rồi bấm "Chi tiết" của thẻ Best Manager, **Then** Awards hiện Best Manager ở đầu trang.

#### US004 *(A10)*

**Independent Test:** Mở màn Awards, bấm ô chọn, chọn từng giải trong 6 giải.

**Acceptance Scenarios:**

1. **Given** Awards đã tải xong, **When** bấm ô chọn, **Then** popup menu hiện dưới ô, liệt kê 6 tên giải theo thứ tự và tô sáng giải đang chọn.
2. **Given** menu đang mở, **When** chọn "Best Manager", **Then** menu đóng, ô chọn hiện Best Manager, nội dung đổi và màn cuộn tới khối ảnh giải.
3. **Given** menu đang mở, **When** chạm ra ngoài menu, **Then** menu đóng và giải đang chọn không đổi.

#### US005 *(A11, A12)*

**Independent Test:** Xem MVP, rồi Signature 2025 - Creator; đổi ngôn ngữ VN → EN → JA.

**Acceptance Scenarios:**

1. **Given** giải MVP đang chọn ở VN, **When** xem màn, **Then** thấy ảnh, tên, mô tả giữ ngắt đoạn, "Số lượng giải thưởng" 01 Cá nhân, "Giá trị giải thưởng" 15.000.000 VNĐ cho giải cá nhân, rồi khối Kudos ở cuối.
2. **Given** Signature 2025 - Creator đang chọn, **When** xem màn, **Then** có 2 dòng giá trị: 5.000.000 VNĐ cho giải cá nhân và 8.000.000 VNĐ cho giải tập thể.
3. **Given** một giải đang xem, **When** đổi sang EN, **Then** tiền hiện dạng "15,000,000 VND", đơn vị và ghi chú đổi ngôn ngữ ngay, giải đang chọn giữ nguyên.
4. **Given** khối Kudos ở cuối, **When** bấm "Chi tiết ↗", **Then** app sang tab Kudos ở đầu trang (bộ lọc Kudos giữ nguyên), không snackbar; quay lại tab Awards thì giải đang chọn và vị trí cuộn như cũ.
5. **Given** một giải không có dòng `award_prizes`, **When** xem màn, **Then** khối "Giá trị giải thưởng" ẩn hẳn (không nhãn, không dòng), không lỗi.
6. **Given** Awards đang cuộn giữa trang, **When** nhìn lên đầu màn, **Then** header chung vẫn ghim; ở đầu trang trong suốt, đã cuộn thì có lớp nền mờ phía sau.

#### US006 *(A6)*

**Independent Test:** Bấm tab Awards (rồi, ở lần khác, nút ABOUT AWARD trên Home) khi đang chọn giải khác giải đầu.

**Acceptance Scenarios:**

1. **Given** đang ở Home, **When** bấm tab Awards, **Then** thấy giải đầu tiên (Top Talent) ở đầu trang.
2. **Given** đang ở Home, **When** bấm ABOUT AWARD, **Then** sang Awards với giải đầu tiên, đã cuộn lên đầu.

#### US007 *(A7, A8, A9)*

**Independent Test:** Tắt mạng rồi mở tab Awards lần đầu để thấy popup; Đóng để thấy gợi ý; bật mạng rồi kéo để làm mới. Dùng cơ sở dữ liệu rỗng để thấy trạng thái rỗng. Làm event lỗi riêng để thấy Awards không bị ảnh hưởng.

**Acceptance Scenarios:**

1. **Given** lần mở tab Awards đầu tiên, **When** đang tải, **Then** spinner thay cho ô chọn và nội dung giải (cả hai ẩn); header chung, tiêu đề màn và khối Kudos vẫn hiện.
2. **Given** tải lần đầu lỗi, **When** popup hiện và bấm Thử lại khi mạng đã có, **Then** spinner rồi nội dung giải.
3. **Given** tải lần đầu lỗi, **When** bấm Đóng, **Then** phần giữa trống kèm "Kéo xuống để tải lại"; kéo để làm mới thì tải lại.
4. **Given** Awards đang hiện nội dung, **When** kéo để làm mới và lần tải lỗi, **Then** nội dung cũ vẫn hiện, popup hiện, sau "Đóng" nội dung cũ vẫn ở đó.
5. **Given** bảng `awards` không có dòng, **When** tải xong, **Then** hiện "Chưa có giải thưởng", không popup.
6. **Given** chỉ khối event của Home lỗi còn awards tải ổn, **When** mở tab Awards, **Then** không có popup lỗi trên Awards.
7. **Given** Awards đã tải, **When** chuyển sang Home rồi quay lại tab Awards, **Then** không tải lại, nội dung giữ nguyên.
8. **Given** Awards đang chọn giải X, **When** kéo để làm mới và X không còn trong dữ liệu mới, **Then** về giải đầu theo `sort_order` và cuộn lên đầu; chỉ báo kéo để làm mới thấy được dưới header ghim trong lúc tải.

### 5.2 Assumptions

- *(A1)* Cả ba ngôn ngữ lấy về trong một lần đọc nên đổi ngôn ngữ không cần tải lại (`FR-406`); đây là hệ quả của quyết định lưu VN/EN/JA trong cùng một dòng.
- *(A1)* Lệnh tải đầu tiên của Home và việc giữ dữ liệu khi chuyển tab do lớp vỏ đã đăng nhập của F001 bảo đảm (`HomeViewModel` có scope Activity nên sống suốt lớp vỏ); F004 chỉ cung cấp `AwardRepository` và phần ánh xạ giao diện.
- *(A4)* "Nền giải thưởng chung" là hình nền thẻ giải trong Figma (layer `MM_MEDIA_Award BG`) xuất ra drawable; clarifications chỉ nói "generic award background".
- *(A4)* Tên giải EN/JA có thể giữ nguyên dạng Latin vì tên là danh từ riêng tiếng Anh; quyết khi soạn bản nháp, chờ người bản ngữ duyệt.
- *(A0)* Tên cột và image key đã chốt trong migration và `seed.sql`; tên component đã đối chiếu với mã ở § 5.4. Dữ liệu Figma nhập từ MoMorph V1, chưa đối chiếu lại với Figma (xem clarifications.md: cảnh báo design data).
- *(A0)* `db reset` chạy migration rồi mới seed, nên mô tả có `\n` phải có trong cả `seed.sql` lẫn migration viết lại (cho DB đã seed sẵn; đúng như phần đầu tệp migration ghi); không đổi quyết định "migration viết lại mô tả" của clarifications.
- *(A7)* Awards dùng cùng `AwardRepository#loadAwards` với Home nên Home cũng nhận thêm dữ liệu giá trị mà bỏ qua (`AwardRecord` dùng chung); tải riêng nghĩa là hai khối trạng thái độc lập, không phải hai truy vấn khác nhau.
- *(A7)* Tab Awards luôn tải ở lần mở đầu kể cả khi Home đã có cùng dữ liệu (theo yêu cầu "mỗi tab tải dữ liệu của mình"); không dùng lại kết quả của Home.
- *(A10)* Thiết kế chỉ có ô chọn đóng; popup mở ra theo kiểu `LanguageSelector` (clarifications) và không có ảnh Figma để đối chiếu.
- *(A12)* *(planned)* Đích của "Chi tiết" khối Kudos trên Awards là tab Kudos, cuộn lên đầu, giữ bộ lọc và trang carousel (clarifications.md, Session 2026-12-09 sau Study và spec gaps); chưa có mã `openKudos` nên tên `onOpenKudos` là tên thiết kế, chốt khi F001 cài đặt.

### 5.3 Unresolved Questions

1. ~~**Nơi đặt seed** *(A0)*~~ **Đã chốt**: `backend/supabase/seed.sql` (`config.jsonc` trỏ `sql_paths` tới đó), nạp khi `supabase db reset`; migration chỉ tạo bảng, RLS và quyền. Hệ quả: `supabase db push` không nạp dữ liệu, nên môi trường ngoài local cần cách nạp riêng (còn mở, xem plan.md).
2. ~~**Plugin Postgrest của supabase-kt** *(A1)*~~ **Đã chốt**: `postgrest-kt` theo BOM supabase 3.9.0 (`android/gradle/libs.versions.toml`), cài bằng `install(Postgrest)` ở `SupabaseClientFactory`, dùng chung `SupabaseClient` với Auth.
3. ~~**Image key và danh sách drawable** *(A4)*~~ **Đã chốt**: 6 key `top_talent`, `top_project`, `top_project_leader`, `best_manager`, `signature_2025_creator`, `mvp` ánh xạ tới drawable `award_<key>` trong `AwardImageResolver`; key lạ dùng `award_generic`.
4. ~~**Giao diện lập trình giữa F004 và popup chung của F003** *(A1, A2, A3)*~~ **Đã chốt**: một `HomeViewModel` giữ cả hai khối dưới dạng `BlockState`; `HomeState.showErrorPopup` là cờ chung; không có lệnh tải lại riêng cho F004 trên Home.
5. ~~**Id giải trên bản ghi và thẻ** *(A5, A6, A10)*~~ **Đã chốt**: `AwardRecord.id` và `AwardCardUi.key` (bằng id giải) mang id; chọn giải theo id. Việc đánh hậu tố `#2`, `#3` cho khoá thẻ trùng `image_key` đã bỏ.
6. ~~**Truy vấn dùng chung hay riêng cho Home** *(A1, A7)*~~ **Đã chốt (mặc định kỹ thuật, planner sở hữu)**: một `AwardRepository#loadAwards` mở rộng dùng chung cho Home và Awards, Home bỏ qua trường mới (clarifications.md, Session 2026-12-03 spec gaps, ghi chú của orchestrator).
7. ~~**Giải không có dòng `award_prizes`** *(A11)*~~ **Đã chốt** (clarifications.md, Session 2026-12-03 spec gaps): ẩn cả khối "Giá trị giải thưởng", không phải lỗi tải (`FR-217`, functional § 3 D007).
8. ~~**Cấu trúc `BlockLoader` cho Awards** *(A7)*~~ **Đã chốt**: tổng quát hoá thành `BlockLoader<S, T>` (nhận `select`/`write` trên state bất kỳ) dùng chung cho `HomeViewModel` và `AwardsViewModel`.
9. ~~**Khoá ngoại và hành vi xoá** *(A0)*~~ **Đã chốt**: `award_prizes.award_id` có khoá ngoại tới `awards.id` với `ON DELETE CASCADE` (dòng giá trị vô nghĩa khi thiếu giải; không có luồng xoá nào qua API), cộng ràng buộc duy nhất (`award_id`, `sort_order`).
10. ~~**Nơi giữ lựa chọn và vị trí cuộn** *(A6)*~~ **Đã chốt (mặc định kỹ thuật, planner sở hữu)**: giải đang chọn giữ ở state phạm vi vỏ và đặt lại cùng tab; ABOUT AWARD và "Chi tiết" bàn giao bằng một lời gọi (đặt giải kèm chuyển tab); F004 chỉ cần `AwardsSelection` thuần nhận và trả id.
11. ~~**Header ghim: cách dựng** *(A8, A11)*~~ **Đã chốt về hành vi** (clarifications.md, Session 2026-12-03 spec gaps; `FR-218`, functional § 3 D012): ghim ở trên cùng, trong suốt ở đầu trang, có lớp nền bán trong suốt màu nền ứng dụng khi đã cuộn, liền với lớp phủ thanh trạng thái hiện có. Cách dựng (xếp lớp header trên cột cuộn, cách dịch nội dung và cuộn tự động để header không che, vị trí chỉ báo kéo để làm mới) do planner quyết khi cài đặt; làm đồng bộ với Home (F003).
12. ~~**Đích của "Chi tiết" khối Kudos trên Awards** *(A12)*~~ **Đã chốt** (clarifications.md, Session 2026-12-09 sau Study, Rest Point 1; thay cho "Sắp ra mắt" của bản đã ship): mở tab Kudos, cuộn lên đầu, giữ bộ lọc và trang carousel; functional § 3 D015, `FR-412`.

### 5.4 Source References

Đối chiếu với mã trên nhánh `feat/home-awards` (2026-12-04, sau khi giao màn Awards). Các dòng của A12 đã kiểm lại trên nhánh `feat/home-kudos` (2026-12-09, trước khi cài đặt delta Kudos): còn đúng.

| Action | Symbol | Path | Purpose |
|---|---|---|---|
| A1, A7 | `SupabaseAwardRepository#loadAwards` | `android/app/src/main/java/com/thanhdnv/saa/awards/SupabaseAwardRepository.kt:12-61` | Đọc `awards` kèm `award_prizes` sắp theo `sort_order`, 401 → `Unauthorized` |
| A1 | `LocalizedText#pick` | `android/app/src/main/java/com/thanhdnv/saa/content/LocalizedText.kt:6-25` | Chọn trường theo ngôn ngữ, lùi về VN |
| A1, A2, A3, A7 | `BlockLoader`, `BlockState` | `android/app/src/main/java/com/thanhdnv/saa/home/BlockLoader.kt:17-59` | Chờ phiên sẵn sàng, chuyển trạng thái khối awards (Home và Awards) |
| A2, A3 | `HomeViewModel#onPullToRefresh`, `onErrorRetry`, `onErrorClose` | `android/app/src/main/java/com/thanhdnv/saa/home/HomeViewModel.kt:82-98` | Tải lại và đóng lỗi |
| A4 | `HomeUiMapper#toUi` | `android/app/src/main/java/com/thanhdnv/saa/ui/home/HomeUiMapper.kt:25-96` | Dựng thẻ (khoá thẻ = id giải), thay xuống dòng bằng khoảng trắng |
| A4, A11 | `AwardImageResolver#resolve` | `android/app/src/main/java/com/thanhdnv/saa/ui/home/AwardImageResolver.kt:11-23` | image key → drawable, mặc định `award_generic` |
| A1, A3 | `AwardsSection` | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardsSection.kt:21-52` | Header, danh sách ngang, dòng rỗng, gợi ý |
| A4, A5 | `AwardCard` | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/AwardCard.kt:27-60` | Thẻ, mô tả 3 dòng, link "Chi tiết" |
| A5 | `SignedInShellTabBody` (nối `onAwardDetailClick`), `SignedInShellRoute#openAwards` | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:43-44`, `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellRoute.kt:56-60` | Thẻ và ABOUT AWARD đặt giải rồi chuyển sang tab Awards |
| A12 | `KudosSection` | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/KudosSection.kt:27-42` | Khối Kudos dùng lại cho Awards |
| A12 | `SignedInShellTabBody` (nối `onKudosDetailClick`) | `android/app/src/main/java/com/thanhdnv/saa/ui/shell/SignedInShellTabBody.kt:48-56` | Hiện nối vào `onComingSoon`; sẽ đổi sang `onOpenKudos` (planned) |
| A10 | `LanguageSelector` | `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageSelector.kt:40-94` | Kiểu popup menu cần bắt chước |
| A6, A10 | `AwardsSelection#openAt`, `#select`, `#reconciled` | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsSelection.kt:13-30` | Giải đang chọn theo id và yêu cầu cuộn |
| A7, A8, A9 | `AwardsViewModel#onOpened`, `#onPullToRefresh`, `#onErrorRetry`, `#onErrorClose` | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardsViewModel.kt:62-93` | Tải riêng của Awards, tải lại, đóng lỗi |
| A10, A11 | `AwardsUiMapper#toUi` | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsUiMapper.kt:25-58` | Trạng thái và nội dung giải theo ngôn ngữ |
| A11 | `AwardDetailFormatter#quantity`, `#money` | `android/app/src/main/java/com/thanhdnv/saa/awards/AwardDetailFormatter.kt:5-29` | Số lượng 2 chữ số, tiền theo ngôn ngữ |
| A7, A10, A12 | `AwardsRoute`, `AwardsBody`, `AwardsSelector` | `android/app/src/main/java/com/thanhdnv/saa/ui/awards/AwardsRoute.kt:39-79`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsBody.kt:33-97`, `android/app/src/main/java/com/thanhdnv/saa/ui/awards/components/AwardsSelector.kt:49-114` | Khung màn, cuộn tới khối ảnh, ô chọn, khối Kudos |
| A0 | Bảng `awards`, RLS, REVOKE | `backend/supabase/migrations/20261202061513_create_awards_table.sql:7-34` | Schema và chính sách chỉ đọc |
| A0 | Dữ liệu mẫu | `backend/supabase/seed.sql:28-87` | 6 giải và 7 dòng giá trị (chỉ nạp khi `supabase db reset`) |
| A0 | Migration số lượng + `award_prizes` | `backend/supabase/migrations/20261203071125_add_award_quantity_and_prizes.sql:35-138` | Cột mới, bảng `award_prizes`, RLS, grant, backfill |
| A0 | pgTAP | `backend/supabase/tests/database/awards_rls.test.sql:7-198`, `backend/supabase/tests/database/award_prizes_rls.test.sql:8-145` | 36 test của `awards`, 33 test của `award_prizes` |

Tên thiết kế → tên trong mã: `AwardListViewModel` → `HomeViewModel` + `BlockLoader`, `AwardListStateReducer` → `BlockState`, `AwardCardMapper` → `HomeUiMapper` + `AwardImageResolver`, `AwardsScreen` → `AwardsRoute` + `AwardsBody`, `AwardSelector` → `AwardsSelector`, `AwardsViewModel#loadOnFirstOpen` → `AwardsViewModel#onOpened`, `onOpenKudos` → `SignedInShellRoute#openKudos` (dự kiến, chưa có mã).

#### Data Flow

```text
Home vào lớp vỏ đã đăng nhập -> HomeViewModel/BlockLoader -> awaitSessionReady -> AwardRepository#loadAwards (INT-001, sắp sort_order) -> BlockState -> Success | Empty | Error | SessionRejected (derived from § 3, A1)
Success + ngôn ngữ đang chọn -> HomeUiMapper#toUi + AwardImageResolver (chọn trường, tra ảnh, thay xuống dòng bằng khoảng trắng) -> thẻ trên Home (derived from § 3, A4)
Home: Error + popup F003 -> Thử lại -> HomeViewModel#onErrorRetry -> Loading -> lại như dòng đầu (derived from § 3, A2)
Home: Error + Đóng -> HomeViewModel#onErrorClose -> ErrorDismissed; kéo để làm mới -> onPullToRefresh (derived from § 3, A3)
Home: "Chi tiết" trên thẻ (id giải) -> AwardsViewModel#openAt -> AwardsSelection#openAt -> vỏ chuyển tab Awards, cuộn lên đầu (derived from § 3, A5, A6)
Awards mở lần đầu -> AwardsViewModel#onOpened -> awaitSessionReady -> AwardRepository#loadAwards kèm award_prizes (INT-001) -> BlockState riêng -> Success | Empty | Error | SessionRejected (derived from § 3, A7)
Success + giải đang chọn + ngôn ngữ -> AwardsUiMapper#toUi + AwardDetailFormatter -> ảnh, tên, mô tả, số lượng 2 chữ số, dòng giá trị theo ngôn ngữ (derived from § 3, A11)
Ô chọn -> AwardsViewModel#onAwardSelected -> AwardsSelection#select -> giải đang chọn mới + cuộn tới khối ảnh (derived from § 3, A10)
Awards: "Chi tiết" của khối Kudos -> onKudosDetailClick -> SignedInShellRoute#openKudos (dự kiến: cuộn Kudos lên đầu, giữ bộ lọc) -> tab Kudos của F005; Awards giữ nguyên dữ liệu, giải đang chọn và vị trí cuộn (derived from § 3, A12)
```

### 5.5 Artifact References

| Artifact | File | Codes Used | Reviewed |
|----------|------|------------|----------|
| System Overview | TBD (draft) | TBD (draft) | [ ] |
| Architecture | TBD (draft) | TBD (draft) | [ ] |
| Feature List | [feature-list.md](../../generated/feature-list.md) | F004 | [x] |
| Entities | TBD (draft) | TBD (draft) | [ ] |
| Screens | [functional-spec.md § 6](./functional-spec.md#6-screens) | SCR002/REG002, SCR002 | [ ] |
| Permissions Matrix | TBD (draft) | TBD (draft) | [ ] |
| User Stories | [functional-spec.md § 7](./functional-spec.md#7-user-stories) | US001, US002, US003, US004, US005, US006, US007 | [x] |
