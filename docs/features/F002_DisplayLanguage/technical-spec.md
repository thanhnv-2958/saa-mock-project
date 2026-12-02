---
status: implemented
fcode: F002
authored_by: takumi
created: 2026-12-01
lang: vi
---

# F002_DisplayLanguage — Technical Spec

**Priority**: P1
**Type**: ui
**Generated**: 2026-12-01

**See also:** [`functional-spec.md`](./functional-spec.md) — mô tả bằng ngôn ngữ thường: tổng quan, quyết định còn mở, yêu cầu, quy tắc nghiệp vụ, màn hình, user story, kịch bản, trường hợp biên.

**How to read this file:** § 2 là bảng chỉ mục — chọn action cần xem rồi đọc khối của nó ở § 3 từ trên xuống. § 4 là phần phụ dùng chung — chỉ nhảy vào khi một khối § 3 trỏ tới.

## 1. Technical Overview

Feature chỉ chạy trên app Android (Kotlin + Jetpack Compose), không gọi backend và không dùng mạng. Dropdown ngôn ngữ nằm trên header màn Login (vùng do F002 sở hữu, khung màn do F001 giữ); người dùng chọn VN, EN hoặc JA, lựa chọn được lưu cục bộ bằng DataStore và áp dụng cho toàn bộ chữ hiển thị.

## 2. Action Index

| # | Action (handler) | Method · Path | Codes | Writes | Detail |
|---|---|---|---|---|---|
| **A0** | *cross-cutting — belongs to no single action* | — | FR-601 | — | § 4.4 |
| **A1** | `LanguageDropdown#onToggle` (planned) | — | FR-001, FR-101, FR-201, FR-202, BR-002, DEC-001, US001 | — *(read-only)* | § 3.1 |
| **A2** | `LanguageRepository#setLanguage` (planned) | — | FR-002, FR-203, FR-401, FR-402, FR-403, BR-003, BR-004, US001, US002 | — *(lưu cục bộ trên thiết bị, không phải bảng DB)* | § 3.1 |
| **A3** | `LanguageRepository#restoreLanguage` (planned) | — | FR-001, FR-402, BR-001, US002 | — *(read-only)* | § 3.2 |

## 3. Actions

### 3.1 CAP-01 — Chọn ngôn ngữ hiển thị

#### A1 · Mở danh sách ngôn ngữ
`—` → `LanguageDropdown#onToggle` (planned)
`FR-001` `FR-101` `FR-201` `FR-202` `BR-002` `DEC-001` `US001` · `SCR001/REG001`

**Who** · Sunner chưa đăng nhập đang ở màn Login *(gate A0 — § 4.4)*
**FE** · Vùng dropdown ở header màn Login (MoMorph item 6885:8976) hiển thị cờ + mã ngôn ngữ + mũi tên theo `DEC-001`; bấm vào thì mở danh sách các ngôn ngữ được hỗ trợ dưới dạng popup menu neo ngay dưới dropdown, mỗi mục gồm cờ và mã.
**Rule**
- **BR-002 — Danh sách ngôn ngữ cố định gồm VN, EN, JA.** Người dùng chỉ chọn được trong ba mục này nên thông báo "Invalid language selection" trong đặc tả MoMorph không bao giờ xảy ra (trạng thái không đạt được, không là yêu cầu). *(§ 4.2)*
- `DEC-001` quyết định cờ và nhãn hiển thị trên dropdown theo ngôn ngữ đang dùng:

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-001** | render | ngôn ngữ đang dùng là `VN`, `EN` hoặc `JA` | `VN`: cờ Việt Nam + nhãn "VN" (theo thiết kế). `EN`: cờ United Kingdom + nhãn "EN". `JA`: cờ Japan + nhãn "JA". Cờ EN/JA là cờ vector tiêu chuẩn dùng tạm, cùng kích thước cờ VN; TODO thay khi designer giao tài sản. Đã chốt trong clarifications.md (Session 2026-12-01) | TBD |

**Result** · read-only — **không ghi dữ liệu**; chỉ đổi trạng thái UI mở/đóng của danh sách.
**Source:** TBD (draft)

<!-- No diagram: below threshold — một sự kiện UI, không ghi bảng nào. -->

---

#### A2 · Chọn ngôn ngữ và lưu lại
`—` → `LanguageRepository#setLanguage` (planned)
`FR-002` `FR-203` `FR-401` `FR-402` `FR-403` `BR-003` `BR-004` `US001` `US002` · `SCR001/REG001`

**Who** · Sunner chưa đăng nhập đang ở màn Login *(gate A0 — § 4.4)*
**FE** · Chọn một mục trong danh sách thì danh sách đóng; cờ + nhãn cập nhật theo `DEC-001` (§ 3.1, A1); mọi chữ đang hiển thị — gồm Home tạm, hộp thoại xác nhận đăng xuất và thông báo lỗi của F001 — vẽ lại ngay bằng ngôn ngữ mới; nhãn trợ năng (TalkBack) cũng đổi theo (FR-403).
**Request** · param `language` *(một trong `VN` \| `EN` \| `JA`)*
**BE** · `LanguageRepository#setLanguage` (planned) ghi lựa chọn vào DataStore rồi phát ngôn ngữ hiện tại cho tầng UI.
**Rule**
- **BR-003 — Lựa chọn được lưu cục bộ ngay khi chọn.** Chỉ lưu trên thiết bị, không gửi lên server và không gắn với tài khoản.
- **BR-004 — Đổi ngôn ngữ thì mọi chữ hiển thị đổi theo, trừ "ROOT FURTHER".** Thiết kế ghi dòng ROOT FURTHER cố định, không đổi theo ngôn ngữ; mô tả, bản quyền, Home tạm và thông báo lỗi đều đổi.
**Result**
- Ghi lựa chọn ngôn ngữ vào kho lưu cục bộ (DataStore) — không có bảng DB; tên khoá `TBD (draft)`.
- User sees: dropdown và toàn bộ chữ đổi sang ngôn ngữ mới, không cần khởi động lại app.
**Source:** TBD (draft)

<!-- No diagram: below threshold — ghi một kho cục bộ, đồng bộ từ góc nhìn người dùng. -->

### 3.2 CAP-02 — Giữ ngôn ngữ giữa các lần mở app

#### A3 · Khôi phục ngôn ngữ khi mở app
`—` → `LanguageRepository#restoreLanguage` (planned)
`FR-001` `FR-402` `BR-001` `US002` · `SCR001/REG001`

**Who** · *không có người thao tác — chạy khi app khởi động*
**BE** · `LanguageRepository#restoreLanguage` (planned) đọc lựa chọn đã lưu trong DataStore và phát ngôn ngữ hiện tại trước khi vẽ màn hình đầu tiên `[EXPECTED]`.
**Rule**
- **BR-001 — Mở app thì dùng ngôn ngữ đã lưu, chưa có hoặc không hợp lệ thì dùng VN.** Ngôn ngữ đã lưu phải nằm trong danh sách ba mục (BR-002) mới được dùng.
**Result** · read-only — **không ghi dữ liệu**; màn Login hoặc Home (do F001 chọn theo phiên) hiện bằng ngôn ngữ đã khôi phục.
**Source:** TBD (draft)

<!-- No diagram: below threshold — một lần đọc cục bộ, không rẽ nhánh nào ngoài giá trị mặc định. -->

### 3.3 Edge cases

| Action | Scenario | Behavior |
|---|---|---|
| A1 | Chạm ra ngoài danh sách đang mở | Đóng danh sách, giữ nguyên ngôn ngữ |
| A2 | Chọn lại đúng ngôn ngữ đang dùng | Đóng danh sách, không đổi gì |
| A2 | Chọn hai ngôn ngữ liên tiếp rất nhanh | Áp dụng lựa chọn sau cùng, không lỗi |
| A2 | Ghi DataStore thất bại | Giữ ngôn ngữ mới trong phiên hiện tại; lần mở sau có thể về giá trị cũ hoặc VN `[INFERRED]` |
| A2 | Đổi ngôn ngữ khi F001 đang đăng nhập hoặc đang hiện lỗi | Không huỷ đăng nhập; thông báo lỗi vẽ lại bằng ngôn ngữ mới (F001 giữ loại lỗi, không giữ chuỗi đã dịch) |
| A3 | Giá trị đã lưu hỏng hoặc ngoài danh sách | Dùng VN (BR-001) |
| A1-A3 | Gọi từ trạng thái chưa đăng nhập | Cho phép; không cần phiên (A0 § 4.4) |

## 4. Shared Foundation

### 4.1 Components

| Component | Responsibility | Used in | File |
|---|---|---|---|
| `LanguageDropdown` (planned) | Vùng dropdown (cờ + mã + mũi tên) và popup menu chọn neo dưới dropdown trên header màn Login | A1, A2 | TBD |
| `LanguageRepository` (planned) | Lưu, đọc và phát ngôn ngữ hiện tại (kho cục bộ DataStore) | A2, A3 | TBD |

### 4.2 Data Model

#### Key Entities

| Entity | Table | Key Columns | Purpose |
|--------|-------|-------------|---------|
| `AppLanguage` (planned) | — *(enum, không có bảng)* | VN, EN, JA | Tập ngôn ngữ cố định (BR-002) |
| `LanguagePreference` (planned) | — *(kho cục bộ, không có bảng)* | mã ngôn ngữ đã chọn | Giữ lựa chọn giữa các lần mở app (BR-001, BR-003) |

#### Polymorphic Behavior

N/A — no discriminator fields in Key Entities.

### 4.3 State Management

None.

### 4.4 Shared Rules

#### Bin 3 — cross-cutting, belongs to no single action

**A0 · FR-601 — Chọn ngôn ngữ không yêu cầu đăng nhập.**
Rule cắt ngang (cross-cutting), áp dụng cho A1, A2 và A3: dropdown luôn bật trên màn Login và không đòi phiên Supabase. Không phải rule riêng của một action.
**Source:** TBD (draft)

### 4.5 Algorithms & Integrations

None.

### 4.6 Configuration

N/A — no technical configuration beyond framework defaults; ngôn ngữ mặc định và danh sách ngôn ngữ nằm ở functional-spec.md § 13.

**Client behavior:** see behavior-logic.md, permissions.md, architecture.md

## 5. Verification & Technical Notes

### 5.1 Technical Verification

- **SC-001** *(A1, A2)* Chọn EN hoặc JA thì cờ/nhãn trên dropdown và mọi chữ trên màn đổi theo, ROOT FURTHER giữ nguyên (covers FR-203, FR-401, FR-403, BR-004)
- **SC-002** *(A2, A3)* Chọn ngôn ngữ, đóng hẳn app rồi mở lại thì vẫn đúng ngôn ngữ đó; xoá lựa chọn thì về VN (covers FR-402, BR-001, BR-003)

#### US001 *(A1, A2)*

**Independent Test:** Ở màn Login, mở dropdown, chọn EN rồi JA; quan sát nhãn, cờ và chữ mô tả/bản quyền đổi theo.

**Acceptance Scenarios:**

1. **Given** màn Login đang ở VN, **When** chọn EN, **Then** nhãn hiện "EN" và chữ mô tả, bản quyền chuyển sang tiếng Anh.
2. **Given** thiết bị đã chọn JA, **When** chọn VN, **Then** chữ chuyển lại tiếng Việt.

#### US002 *(A2, A3)*

**Independent Test:** Chọn JA, kill app, mở lại; màn đầu tiên hiện bằng tiếng Nhật.

**Acceptance Scenarios:**

1. **Given** đã chọn EN, **When** mở lại app, **Then** màn đầu hiện bằng EN.
2. **Given** chưa từng chọn ngôn ngữ, **When** mở app lần đầu, **Then** màn hiện bằng VN.

### 5.2 Assumptions

- *(A1)* Danh sách mở ra dạng popup menu neo ngay dưới dropdown — đã chốt trong clarifications.md (Session 2026-12-01); thiết kế chưa vẽ trạng thái mở (xem functional-spec.md § 3 D003).
- *(A2)* Ngôn ngữ chỉ áp dụng trong app, không đổi ngôn ngữ của thiết bị.
- *(A2)* Đây là thiết kế trên giấy: chưa có code, chưa chạy app; mọi mục "planned" là tên tạm.

### 5.3 Unresolved Questions

1. **Cơ chế áp dụng ngôn ngữ** *(A2)*: dùng locale theo từng app của Android hay tự đổi tài nguyên trong app, và hệ quả với việc tạo lại Activity — chưa quyết.
2. **Khoá lưu DataStore và việc đổi tên về sau** *(A2, A3)*: tên khoá chưa đặt (`TBD (draft)`).
3. **Hộp thoại hệ thống** *(A2)*: hộp chọn tài khoản Google có đi theo ngôn ngữ app hay ngôn ngữ thiết bị — chưa kiểm chứng.
4. **Nguồn cờ vector tạm** *(A1)*: cờ United Kingdom và Japan lấy từ tài nguyên vector nào (tự vẽ hay thư viện có giấy phép phù hợp) — chưa chọn; thay khi designer giao tài sản.

### 5.4 Source References

None. Chưa có code — hành vi dự kiến xem `## 7. User Stories` trong functional-spec.md.

#### Data Flow

```text
Lựa chọn của người dùng -> LanguageRepository#setLanguage -> kho cục bộ (ghi) -> ngôn ngữ hiện tại -> UI vẽ lại (derived from § 3, A2)
App khởi động -> LanguageRepository#restoreLanguage -> kho cục bộ (đọc) -> ngôn ngữ hiện tại, mặc định VN (derived from § 3, A3)
```

### 5.5 Artifact References

| Artifact | File | Codes Used | Reviewed |
|----------|------|------------|----------|
| System Overview | TBD (draft) | TBD (draft) | [ ] |
| Architecture | [architecture.md](../../system/architecture.md) | — | [ ] |
| Feature List | [feature-list.md](../../generated/feature-list.md) | F002 | [x] |
| Screens | [functional-spec.md § 6](./functional-spec.md#6-screens) | TBD (draft) | [ ] |
| User Stories | [functional-spec.md § 7](./functional-spec.md#7-user-stories) | US001, US002 | [x] |
