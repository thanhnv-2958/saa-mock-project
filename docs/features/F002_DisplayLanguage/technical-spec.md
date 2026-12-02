---
fcode: F002
status: implemented
authored_by: takumi
created: 2026-12-02
lang: vi
---

# F002_DisplayLanguage — Technical Spec

**Priority**: P1
**Type**: ui
**Generated**: 2026-12-02

**See also:** [`functional-spec.md`](./functional-spec.md) — mô tả bằng ngôn ngữ thường: tổng quan, quyết định còn mở, yêu cầu, quy tắc nghiệp vụ, màn hình, user story, kịch bản, trường hợp biên.

**How to read this file:** § 2 là bảng chỉ mục — chọn action cần xem rồi đọc khối của nó ở § 3 từ trên xuống. § 4 là phần phụ dùng chung — chỉ nhảy vào khi một khối § 3 trỏ tới.

**Bản sửa này (plan `261202-1026-home-screen`):** giữ nguyên cơ chế đã ship (một nguồn lưu duy nhất + `ProvideAppLocale`), thêm ô chọn ngôn ngữ vào header dùng chung của Home và Profile tạm, và yêu cầu chữ bản địa hoá lấy từ Supabase (event, giải thưởng) cùng chuỗi mới đều đổi theo ngôn ngữ. Các tên `(planned)` của bản trước đã được thay bằng tên thật trong code.

## 1. Technical Overview

Feature chỉ chạy trên app Android (Kotlin + Jetpack Compose), bản thân F002 không gọi backend và không dùng mạng. Một `LanguageSelector` (cờ + mã + mũi tên, popup menu neo dưới dropdown) cho chọn VN, EN hoặc JA; `LanguageViewModel` giữ ngôn ngữ hiện tại, ghi cục bộ qua `LanguageRepository` (DataStore), và `MainActivity` bọc toàn bộ `AppRoot` trong `ProvideAppLocale` nên mọi màn bên trong (Login, Home, Profile tạm, hộp thoại) vẽ lại theo ngôn ngữ mới không cần tạo lại Activity.

Delta của plan này: cùng `LanguageSelector` xuất hiện thêm ở header đã đăng nhập dùng chung của Home và Profile tạm (khung header thuộc F003, màn Profile tạm thuộc F001; F002 chỉ sở hữu vùng ô chọn). Chữ bản địa hoá lấy từ Supabase (bảng `event`, `awards`) do F003/F004 chọn trường theo `AppLanguage` hiện tại và lùi về VN từng trường khi thiếu — F002 chỉ phát ngôn ngữ hiện tại, không lặp logic chọn đó.

## 2. Action Index

| # | Action (handler) | Method · Path | Codes | Writes | Detail |
|---|---|---|---|---|---|
| **A0** | *cross-cutting — belongs to no single action* | — | FR-601 | — | § 4.4 |
| **A1** | `LanguageSelector#onClick` | — | FR-001, FR-101, FR-102, FR-201, FR-202, FR-204, BR-002, DEC-001, US001, US003 | — *(read-only)* | § 3.1 |
| **A2** | `LanguageViewModel#onLanguageSelected` | — | FR-002, FR-003, FR-203, FR-401, FR-402, FR-403, FR-404, FR-405, BR-003, BR-004, BR-005, US001, US002, US003 | — *(lưu cục bộ trên thiết bị, không phải bảng DB)* | § 3.1 |
| **A3** | `LanguageViewModel#init` | — | FR-001, FR-402, BR-001, US002 | — *(read-only)* | § 3.2 |

## 3. Actions

### 3.1 CAP-01 — Chọn ngôn ngữ hiển thị

#### A1 · Mở danh sách ngôn ngữ
`—` → `LanguageSelector#onClick`
`FR-001` `FR-101` `FR-102` `FR-201` `FR-202` `FR-204` `BR-002` `DEC-001` `US001` `US003` · `SCR001/REG001` `SCR002/REG001` `SCR003/REG001`

**Who** · Sunner ở màn Login (chưa đăng nhập) hoặc đã đăng nhập ở Home / Profile tạm *(gate A0 — § 4.4)*
**FE** · Login: vùng dropdown ở header (MoMorph 6885:8976) hiển thị cờ + mã ngôn ngữ + mũi tên theo `DEC-001`; bấm vào thì mở popup menu neo ngay dưới dropdown, mỗi mục gồm cờ và mã, mục đang chọn được tô nền (FR-201, FR-202).
Home và Profile tạm: header đã đăng nhập dùng chung (`ShellHeader`) (MoMorph Home item 1, node 6885:9057) nhúng đúng `LanguageSelector` này nên người dùng thấy dropdown ngay trên header mà không phải đi đâu thêm (FR-101 cho Login, FR-102 cho Home/Profile), cùng cờ/mã/popup như Login (FR-204). Vùng của F002 trên Home là `SCR002/REG001`, trên Profile tạm là `SCR003/REG001` (header dùng chung). Spec MoMorph Home ghi "mở modal chọn ngôn ngữ" nhưng đã chốt dùng lại đúng popup của Login (clarifications.md, Session 2026-12-02; functional-spec.md § 3 D004).
**Rule**
- **BR-002 — Danh sách ngôn ngữ cố định gồm VN, EN, JA.** Người dùng chỉ chọn được trong ba mục này nên thông báo "Invalid language selection" trong đặc tả MoMorph không bao giờ xảy ra (trạng thái không đạt được, không là yêu cầu). Danh sách lấy từ `AppLanguage.entries`, dùng chung cho mọi nơi đặt `LanguageSelector`. *(§ 4.2)*
- `DEC-001` quyết định cờ và nhãn hiển thị trên dropdown theo ngôn ngữ đang dùng (áp dụng như nhau ở Login, Home, Profile tạm):

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-001** | render | ngôn ngữ đang dùng là `VN`, `EN` hoặc `JA` | `VN`: cờ Việt Nam + nhãn "VN" (theo thiết kế). `EN`: cờ United Kingdom + nhãn "EN". `JA`: cờ Japan + nhãn "JA". Cờ EN/JA là cờ vector tiêu chuẩn dùng tạm, cùng kích thước cờ VN; TODO thay khi designer giao tài sản. Đã chốt trong clarifications.md (Session 2026-12-01) | `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageOptions.kt:10-15` |

**Result** · read-only — **không ghi dữ liệu**; chỉ đổi trạng thái UI mở/đóng của danh sách (biến cục bộ của composable).
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageSelector.kt:39-86` → `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageOptions.kt:10-25`

<!-- No diagram: below threshold — một sự kiện UI, không ghi bảng nào. -->

---

#### A2 · Chọn ngôn ngữ và lưu lại
`—` → `LanguageViewModel#onLanguageSelected` → `LanguageRepository#setLanguage`
`FR-002` `FR-003` `FR-203` `FR-401` `FR-402` `FR-403` `FR-404` `FR-405` `BR-003` `BR-004` `BR-005` `US001` `US002` `US003` · `SCR001/REG001` `SCR002/REG001` `SCR003/REG001`

**Who** · Sunner ở màn Login (chưa đăng nhập) hoặc đã đăng nhập ở Home / Profile tạm *(gate A0 — § 4.4)*
**FE** · Chọn một mục trong danh sách thì danh sách đóng; cờ + nhãn cập nhật theo `DEC-001` (§ 3.1, A1). `MainActivity` đã đặt `ProvideAppLocale` ở trên cùng `AppRoot` nên Home, Profile tạm, hộp thoại xác nhận đăng xuất và thông báo lỗi của F001 đều vẽ lại ngay bằng ngôn ngữ mới (FR-401); header Home/Profile chỉ cần nhận `language` và `onLanguageSelected` giống `LoginRoute` (cách truyền xuống — § 5.3). Nhãn trợ năng (TalkBack) đổi theo vì dùng cùng string resources (FR-403).
- Chuỗi mới (FR-003): snackbar "Sắp ra mắt", thông báo lỗi tải (popup) cùng nút "Đóng" và "Thử lại", gợi ý "Kéo xuống để tải lại", "Chưa có giải thưởng", chữ tĩnh của Home và chữ của Profile đều phải có đủ VN (`values/`), EN (`values-en/`), JA (`values-ja/`); chỉ thêm khoá, không đổi tên/xoá khoá cũ. EN/JA do agent soạn; JA kèm chú thích `<!-- JA draft: pending native review -->` theo quy ước hiện có; các dòng mẫu EN/JA trong SQL của event/awards (F003/F004 sở hữu) mang chú thích SQL "pending native review".
- Chữ bản địa hoá lấy từ Supabase (FR-404): Home render lại event (địa điểm, ghi chú tường thuật) và danh sách giải (tên, mô tả) theo ngôn ngữ mới. Việc chọn trường theo `AppLanguage` và lùi về VN từng trường khi thiếu là logic của F003/F004 (xem spec của hai feature đó); F002 chỉ bảo đảm ngôn ngữ hiện tại đổi ngay và mọi nơi nhận được giá trị mới. Đổi ngôn ngữ không phải là một lần kích hoạt tải lại (dữ liệu chỉ tải khi vào màn đã đăng nhập, kéo để làm mới hoặc bấm Thử lại — clarifications.md).
- Ngày sự kiện (FR-405): hiển thị theo ngôn ngữ (VN 26/12/2026, EN Dec 26, 2026, JA 2026年12月26日; ngày UTC+7, không kèm giờ) do F003 định dạng; F002 cấp `AppLanguage` hiện tại và locale của `ProvideAppLocale`, không giữ mẫu định dạng nào.
**Request** · param `language` *(một trong `VN` \| `EN` \| `JA`)*
**BE** · `LanguageViewModel#onLanguageSelected` đặt ngay ngôn ngữ trong bộ nhớ (bỏ qua nếu trùng ngôn ngữ đang dùng) rồi xếp lựa chọn vào hàng đợi ghi; một coroutine ghi tuần tự gọi `LanguageRepository#setLanguage` để lưu vào DataStore. Trạng thái trong bộ nhớ là chuẩn của phiên: ghi lỗi không hoàn lại.
**Rule**
- **BR-003 — Lựa chọn được lưu cục bộ ngay khi chọn.** Chỉ lưu trên thiết bị, không gửi lên server và không gắn với tài khoản.
- **BR-004 — Đổi ngôn ngữ thì mọi chữ hiển thị đổi theo, trừ "ROOT FURTHER".** Dòng ROOT FURTHER trên Login, logo ảnh ROOT FURTHER trên Home và các nhãn tiếng Anh thương hiệu trên Home ("Coming soon", "DAYS", "HOURS", "MINUTES", "ABOUT AWARD", "ABOUT KUDOS", tên tab "SAA 2025", "Awards", "Kudos", "Profile") giữ nguyên ở cả ba ngôn ngữ (functional-spec.md § 3 D005); mô tả, bản quyền, chữ tĩnh còn lại và chữ bản địa hoá của Home, Profile tạm, hộp thoại và thông báo lỗi đều đổi.
- **BR-005 — Ngôn ngữ chỉ có một nguồn sự thật: một trạng thái trong bộ nhớ và một khoá lưu DataStore cho cả Login, Home và Profile tạm.** Chọn ở màn nào cũng ghi cùng nguồn; không có tuỳ chọn riêng theo màn, nên đổi ở Home thì Profile tạm và Login (sau khi đăng xuất) dùng cùng ngôn ngữ đó.
**Result**
- Ghi lựa chọn ngôn ngữ vào kho lưu cục bộ (DataStore, khoá `app_language`, giá trị là locale tag `vi`/`en`/`ja`) — không có bảng DB. Chọn hai lần liên tiếp thì thứ tự ghi theo thứ tự chọn, lần cuối thắng.
- User sees: dropdown và toàn bộ chữ (kể cả nội dung từ Supabase) đổi sang ngôn ngữ mới, không cần khởi động lại app và không mất trạng thái màn đang xem.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/language/LanguageViewModel.kt:43-60` → `android/app/src/main/java/com/thanhdnv/saa/language/LanguageRepository.kt:32-34` → `android/app/src/main/java/com/thanhdnv/saa/language/ProvideAppLocale.kt:20-37`

<!-- No diagram: below threshold — ghi một kho cục bộ, đồng bộ từ góc nhìn người dùng. -->

### 3.2 CAP-02 — Giữ ngôn ngữ giữa các lần mở app

#### A3 · Khôi phục ngôn ngữ khi mở app
`—` → `LanguageViewModel#init`
`FR-001` `FR-402` `BR-001` `US002` · `SCR001/REG001`

**Who** · *không có người thao tác — chạy khi app khởi động*
**BE** · `LanguageViewModel#init` đọc `LanguageRepository#language` (luồng DataStore, đổi locale tag đã lưu thành `AppLanguage`) và đặt ngôn ngữ hiện tại. `MainActivity` giữ splash và không vẽ gì cho tới khi ngôn ngữ đã nạp, nên khung đầu tiên (Login hoặc Home) đã đúng ngôn ngữ.
**Rule**
- **BR-001 — Mở app thì dùng ngôn ngữ đã lưu, chưa có hoặc không hợp lệ thì dùng VN.** Giá trị đã lưu phải khớp một locale tag của ba ngôn ngữ (BR-002) mới được dùng; thiếu, hỏng hoặc đọc kho lỗi (IO) đều ra `VN`.
**Result** · read-only — **không ghi dữ liệu**; màn Login hoặc Home (do F001 chọn theo phiên) hiện bằng ngôn ngữ đã khôi phục. Mở lại app vào thẳng Home thì Home và nội dung bản địa hoá của nó cũng theo ngôn ngữ đã lưu.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/language/LanguageViewModel.kt:31-42` → `android/app/src/main/java/com/thanhdnv/saa/language/LanguageRepository.kt:25-30` → `android/app/src/main/java/com/thanhdnv/saa/language/AppLanguage.kt:13-16`

<!-- No diagram: below threshold — một lần đọc cục bộ, không rẽ nhánh nào ngoài giá trị mặc định. -->

### 3.3 Edge cases

| Action | Scenario | Behavior |
|---|---|---|
| A1 | Chạm ra ngoài danh sách đang mở | Đóng danh sách, giữ nguyên ngôn ngữ |
| A1 | Danh sách đang mở rồi chuyển Home ↔ Profile tạm bằng thanh tab | Danh sách đóng, không mang trạng thái mở sang màn kia `[INFERRED]` |
| A1 | Popup lỗi tải của F003 đang mở | Popup chặn thao tác nên chưa mở được dropdown; đóng popup rồi mới chọn được |
| A2 | Chọn lại đúng ngôn ngữ đang dùng | Đóng danh sách, không đổi gì |
| A2 | Chọn hai ngôn ngữ liên tiếp rất nhanh | Áp dụng lựa chọn sau cùng, ghi theo thứ tự, không lỗi |
| A2 | Ghi DataStore thất bại | Giữ ngôn ngữ mới trong phiên hiện tại; lần mở sau có thể về giá trị cũ hoặc VN `[INFERRED]` |
| A2 | Đổi ngôn ngữ khi F001 đang đăng nhập hoặc đang hiện lỗi | Không huỷ đăng nhập; thông báo lỗi vẽ lại bằng ngôn ngữ mới (F001 giữ loại lỗi, không giữ chuỗi đã dịch) |
| A2 | Đổi ngôn ngữ khi khối event/giải thưởng đang tải | Spinner giữ nguyên; khi dữ liệu về thì hiện theo ngôn ngữ mới; đổi ngôn ngữ không kích hoạt tải lại |
| A2 | Đổi ngôn ngữ khi khối đã tải lỗi và popup lỗi đã đóng | Khối giữ trạng thái trống; gợi ý "Kéo xuống để tải lại" vẽ lại bằng ngôn ngữ mới; không tải lại |
| A2 | Trường bản địa hoá từ Supabase thiếu ở ngôn ngữ vừa chọn | Trường đó lùi về VN, các trường khác vẫn theo ngôn ngữ mới (logic thuộc F003/F004) |
| A2 | Snackbar "Sắp ra mắt" đang hiện lúc đổi ngôn ngữ | Giữ chuỗi cũ tới khi tắt, lần hiện sau dùng ngôn ngữ mới (đã chốt, clarifications.md) |
| A3 | Giá trị đã lưu hỏng hoặc ngoài danh sách | Dùng VN (BR-001) |
| A1-A3 | Gọi từ trạng thái chưa đăng nhập | Cho phép; không cần phiên (A0 § 4.4) |

## 4. Shared Foundation

### 4.1 Components

| Component | Responsibility | Used in | File |
|---|---|---|---|
| `LanguageSelector` | Vùng dropdown (cờ + mã + mũi tên) và popup menu chọn neo dưới dropdown; dùng ở header Login và header Home/Profile tạm (`ShellHeader`) | A1, A2 | `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageSelector.kt` |
| `LanguageOptions` (`flagRes`, `accessibleName`) | Cờ tạm của từng ngôn ngữ và tên đọc cho TalkBack theo ngôn ngữ đang dùng | A1, A2 | `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageOptions.kt` |
| `LanguageViewModel` | Giữ ngôn ngữ hiện tại trong bộ nhớ (null tới khi nạp xong), xếp hàng ghi để lựa chọn nhanh không đảo thứ tự | A2, A3 | `android/app/src/main/java/com/thanhdnv/saa/language/LanguageViewModel.kt` |
| `LanguageRepository` / `DataStoreLanguageRepository` | Lưu và đọc ngôn ngữ trong kho cục bộ DataStore; giá trị thiếu/hỏng ra VN | A2, A3 | `android/app/src/main/java/com/thanhdnv/saa/language/LanguageRepository.kt` |
| `ProvideAppLocale` | Đổi locale mà Compose dùng để tra tài nguyên, không tạo lại Activity; hộp thoại và popup kế thừa | A2 | `android/app/src/main/java/com/thanhdnv/saa/language/ProvideAppLocale.kt` |

### 4.2 Data Model

#### Key Entities

| Entity | Table | Key Columns | Purpose |
|--------|-------|-------------|---------|
| `AppLanguage` | — *(enum, không có bảng)* | `VN`/`vi`, `EN`/`en`, `JA`/`ja` (mã nhãn + locale tag) | Tập ngôn ngữ cố định (BR-002); `fromLocaleTag` đưa giá trị lạ về VN (BR-001) |
| `LanguagePreference` | — *(kho cục bộ DataStore, không có bảng)* | khoá `app_language` = locale tag đã chọn | Giữ lựa chọn giữa các lần mở app (BR-001, BR-003, BR-005) |

#### Polymorphic Behavior

N/A — no discriminator fields in Key Entities.

### 4.3 State Management

None.

### 4.4 Shared Rules

#### Bin 3 — cross-cutting, belongs to no single action

**A0 · FR-601 — Chọn ngôn ngữ không yêu cầu đăng nhập.**
Rule cắt ngang (cross-cutting), áp dụng cho A1, A2 và A3: dropdown luôn bật trên màn Login và không đòi phiên Supabase; trên Home/Profile tạm cũng không bị chặn thêm điều kiện nào. Không phải rule riêng của một action.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/language/LanguageViewModel.kt:23-27`

### 4.5 Algorithms & Integrations

None.

### 4.6 Configuration

```text
DATASTORE_LANGUAGE_KEY = app_language   # khoá DataStore giữ locale tag (vi|en|ja); không đổi tên để khỏi mất lựa chọn đã lưu
```

Ngôn ngữ mặc định và danh sách ngôn ngữ nằm ở functional-spec.md § 13.

**Client behavior:** see [`behavior-logic.md`](../../generated/behavior-logic.md), [`permissions.md`](../../system/permissions.md), [`architecture.md`](../../system/architecture.md)

## 5. Verification & Technical Notes

### 5.1 Technical Verification

- **SC-001** *(A1, A2)* Chọn EN hoặc JA thì cờ/nhãn trên dropdown và mọi chữ trên màn đổi theo, ROOT FURTHER giữ nguyên (covers FR-203, FR-401, FR-403, BR-004)
- **SC-002** *(A2, A3)* Chọn ngôn ngữ, đóng hẳn app rồi mở lại thì vẫn đúng ngôn ngữ đó; xoá lựa chọn thì về VN (covers FR-402, BR-001, BR-003)
- **SC-003** *(A1, A2)* Header Home và Profile tạm có dropdown cùng cờ/mã/popup như Login; đổi ở Home thì Profile tạm và Login (sau đăng xuất) cũng ở ngôn ngữ đó (covers FR-102, FR-204, BR-005)
- **SC-004** *(A2)* Đổi ngôn ngữ trên Home thì chữ tĩnh, snackbar, thông báo lỗi tải, "Chưa có giải thưởng" và nội dung event/giải thưởng từ Supabase đều hiện theo ngôn ngữ mới; không còn khoá chuỗi trống ở cả ba ngôn ngữ; các nhãn thương hiệu tiếng Anh giữ nguyên (covers FR-003, FR-404, BR-004)
- **SC-005** *(A2)* Ngày sự kiện hiện đúng VN 26/12/2026, EN Dec 26, 2026, JA 2026年12月26日 và đổi ngay khi chọn ngôn ngữ khác (covers FR-405; định dạng do F003 triển khai)

#### US001 *(A1, A2)*

**Independent Test:** Ở màn Login, mở dropdown, chọn EN rồi JA; quan sát nhãn, cờ và chữ mô tả/bản quyền đổi theo.

**Acceptance Scenarios:**

1. **Given** màn Login đang ở VN, **When** chọn EN, **Then** nhãn hiện "EN" và chữ mô tả, bản quyền chuyển sang tiếng Anh.
2. **Given** thiết bị đã chọn JA, **When** chọn VN, **Then** chữ chuyển lại tiếng Việt.

#### US002 *(A2, A3)*

**Independent Test:** Chọn JA, kill app, mở lại; màn đầu tiên (Login hoặc Home nếu còn phiên) hiện bằng tiếng Nhật.

**Acceptance Scenarios:**

1. **Given** đã chọn EN, **When** mở lại app, **Then** màn đầu hiện bằng EN.
2. **Given** chưa từng chọn ngôn ngữ, **When** mở app lần đầu, **Then** màn hiện bằng VN.

#### US003 *(A1, A2)*

**Independent Test:** Đăng nhập vào Home, mở dropdown ở header, chọn JA; quan sát chữ tĩnh, nội dung event, danh sách giải thưởng đổi; mở tab Profile và đăng xuất để thấy Login cũng ở tiếng Nhật.

**Acceptance Scenarios:**

1. **Given** Home đang ở VN và đã tải xong event + giải thưởng, **When** chọn EN ở header Home, **Then** mọi chữ Home đổi sang tiếng Anh, kể cả địa điểm, ghi chú tường thuật, tên và mô tả giải.
2. **Given** một trường của giải chưa có bản JA, **When** chọn JA, **Then** trường đó hiện bằng VN còn các trường khác hiện bằng JA.
3. **Given** đang ở Profile tạm bằng EN, **When** chọn JA ở header Profile, **Then** chữ Profile (email giữ nguyên, nút Đăng xuất, hộp thoại xác nhận) hiện bằng tiếng Nhật.

### 5.2 Assumptions

- *(A1)* Danh sách mở ra dạng popup menu neo ngay dưới dropdown — đã chốt cho Login (Session 2026-12-01) và xác nhận dùng lại cho Home/Profile (Session 2026-12-02; xem functional-spec.md § 3 D004).
- *(A2)* Ngôn ngữ chỉ áp dụng trong app, không đổi ngôn ngữ của thiết bị.
- *(A1, A2)* Header Home và Profile tạm dùng chung một composable header nên chỉ có một chỗ đặt `LanguageSelector` cho cả hai màn; vùng của F002 trên mỗi màn vẫn được ghi riêng.
- *(A2)* Các chuỗi mới được thêm theo quy ước của `strings.xml`: giữ nguyên khoá cũ, thêm khoá mới vào cả ba file ngôn ngữ.
- *(A2)* Tên handler ở § 2 là tên thật trong code. Header Home/Profile đã có code (`ShellHeader`), `LanguageSelector` dùng nguyên không sửa.

### 5.3 Unresolved Questions

1. ~~**Truyền `AppLanguage` xuống Home/Profile** *(A2)*~~ **Đã chốt**: bằng tham số như `LoginRoute`. `MainActivity` truyền `language` và `onLanguageSelected` (= `LanguageViewModel#onLanguageSelected`) vào `SignedInShellRoute`, rồi vào `ShellHeader` và `HomeRoute`; `AppRoot` không nhận ngôn ngữ, chỉ có slot `signedInContent`.
2. ~~**Vị trí của `LanguageSelector`/`LanguageOptions`** *(A1)*~~ **Đã chốt (không đổi)**: vẫn ở package `ui.login`, `internal` (cùng module nên `ShellHeader` trong `ui.home.components` gọi được).
3. **Hộp thoại hệ thống** *(A2)*: hộp chọn tài khoản Google có đi theo ngôn ngữ app hay ngôn ngữ thiết bị — chưa kiểm chứng (nay có thể kiểm bằng thiết bị thật).
4. **Nguồn cờ vector tạm** *(A1)*: cờ United Kingdom và Japan đã có trong tài nguyên (`ic_flag_gb`, `ic_flag_jp`) nhưng nguồn/giấy phép chưa ghi; thay khi designer giao tài sản.
5. ~~**Nội dung Supabase đủ ba ngôn ngữ trong một lần đọc** *(A2)*~~ **Đã chốt**: `SupabaseEventRepository` và `SupabaseAwardRepository` đọc đủ cột `_vn/_en/_ja` của mỗi dòng; `LocalizedText#pick` chọn theo `AppLanguage` ở phía máy và lùi về VN, nên đổi ngôn ngữ không gọi lại backend.

Đã giải quyết so với bản trước: cơ chế áp dụng ngôn ngữ là `ProvideAppLocale` (ghi đè locale trong Compose, không tạo lại Activity); khoá DataStore là `app_language`; Home/Profile dùng popup như Login; đổi ngôn ngữ không kích hoạt tải lại.

### 5.4 Source References

| Action | Order | Symbol | Path | Purpose |
|---|---|---|---|---|
| A1 | 1 | `LanguageSelector` | `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageSelector.kt:39-86` | Dropdown + popup menu chọn ngôn ngữ |
| A1, A2 | 2 | `flagRes`, `accessibleName` | `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageOptions.kt:10-25` | Cờ tạm và tên đọc cho từng ngôn ngữ |
| A2 | 3 | `LanguageViewModel#onLanguageSelected` | `android/app/src/main/java/com/thanhdnv/saa/language/LanguageViewModel.kt:43-60` | Đặt ngôn ngữ trong bộ nhớ và xếp hàng ghi |
| A2, A3 | 4 | `DataStoreLanguageRepository` | `android/app/src/main/java/com/thanhdnv/saa/language/LanguageRepository.kt:23-39` | Ghi/đọc locale tag, mặc định VN khi hỏng |
| A2 | 5 | `ProvideAppLocale` | `android/app/src/main/java/com/thanhdnv/saa/language/ProvideAppLocale.kt:20-37` | Áp locale cho mọi màn bên trong |
| A3 | 6 | `MainActivity` | `android/app/src/main/java/com/thanhdnv/saa/MainActivity.kt:33-82` | Giữ splash tới khi biết ngôn ngữ; bọc `AppRoot` trong `ProvideAppLocale`; truyền ngôn ngữ vào Login và vỏ đã đăng nhập |
| A1, A2 | 7 | `ShellHeader` | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/ShellHeader.kt:36-92` | Header dùng chung của Home và Profile tạm, nhúng `LanguageSelector` (SCR002/REG001, SCR003/REG001) |
| A2 | 8 | `LocalizedText#pick` | `android/app/src/main/java/com/thanhdnv/saa/content/LocalizedText.kt:6-16` | Chọn trường Supabase theo ngôn ngữ, lùi về VN |

#### Data Flow

```text
Chọn ở Login/Home/Profile -> LanguageViewModel#onLanguageSelected -> trạng thái trong bộ nhớ (đổi ngay) + hàng đợi -> LanguageRepository#setLanguage -> DataStore app_language (derived from § 3, A2)
Trạng thái ngôn ngữ -> MainActivity -> ProvideAppLocale -> Login/Home/Profile vẽ lại chuỗi + F003/F004 chọn trường Supabase theo ngôn ngữ (derived from § 3, A2)
App khởi động -> LanguageViewModel#init -> LanguageRepository#language (đọc) -> ngôn ngữ hiện tại, mặc định VN -> splash tắt, vẽ màn đầu (derived from § 3, A3)
```

### 5.5 Artifact References

| Artifact | File | Codes Used | Reviewed |
|----------|------|------------|----------|
| System Overview | TBD (draft) | TBD (draft) | [ ] |
| Architecture | [architecture.md](../../system/architecture.md) | — | [ ] |
| Feature List | [feature-list.md](../../generated/feature-list.md) | F002 | [x] |
| Screens | [functional-spec.md § 6](./functional-spec.md#6-screens) | SCR001/REG001, SCR002/REG001, SCR003/REG001 | [ ] |
| User Stories | [functional-spec.md § 7](./functional-spec.md#7-user-stories) | US001, US002, US003 | [x] |
