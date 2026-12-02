---
status: draft
authored_by: takumi
created: 2026-12-01
lang: vi
---

# Functional Spec — F002_DisplayLanguage

**Priority**: P1
**Type**: ui
**Generated**: 2026-12-01

**See also:** [`technical-spec.md`](./technical-spec.md) — action, nguồn tham chiếu, thành phần và cách lưu cho nhóm Dev/QA/SA.

## 1. Overview

**Problem:** Người dùng cần đọc được màn Login ngay từ đầu bằng ngôn ngữ họ quen, trước cả khi đăng nhập.
**Solution:** Một dropdown trên header màn Login cho chọn Tiếng Việt, Tiếng Anh hoặc Tiếng Nhật; chọn xong thì toàn bộ chữ trong app đổi theo và lựa chọn được giữ lại cho lần mở sau.
**Scope:** Chọn ngôn ngữ hiển thị VN/EN/JA, hiển thị đúng cờ và mã ngôn ngữ, đổi toàn bộ chữ của app (gồm Home tạm và thông báo lỗi), giữ lựa chọn giữa các lần mở app.
**Non-Scope:** Đăng nhập, phiên và Home thuộc F001_SunnerAuthentication; không có thông báo "Invalid language selection" vì danh sách cố định; không tự theo ngôn ngữ của thiết bị; không dịch chữ ROOT FURTHER.

**Actors**

| Actor | Description | Primary goal |
|-------|--------------|---------------|
| Người dùng app | Sunner mở app, có thể chưa đăng nhập | Đọc app bằng ngôn ngữ mình quen và không phải chọn lại mỗi lần mở |

## 2. Functional Capabilities

| ID | Capability | What the user can do | User Stories | Requirements | Business Rules | Screens |
|----|------------|------------------------|-----------------|---------------|-------------------|---------|
| CAP-01 | Chọn ngôn ngữ hiển thị | Mở dropdown trên header Login, chọn VN/EN/JA và thấy cờ, mã và toàn bộ chữ đổi ngay | US001 | FR-001, FR-002, FR-101, FR-201, FR-202, FR-203, FR-401, FR-403, FR-601 | BR-002, BR-004, DEC-001 | SCR001/REG001 |
| CAP-02 | Giữ ngôn ngữ giữa các lần mở app | Mở lại app vẫn thấy ngôn ngữ đã chọn; lần đầu thì là VN | US002 | FR-402 | BR-001, BR-003 | — |

## 3. Open Decisions

| D### | Decision | Default proposal | Rationale | Blocks work |
|------|----------|-------------------|-----------|--------------|
| D001 | Cờ và nhãn của EN và JA trông thế nào (thiết kế chỉ có cờ VN) | **Đã chốt** (clarifications.md, Session 2026-12-01): cờ tạm chuẩn dạng vector — United Kingdom cho EN, Japan cho JA, cùng kích thước cờ VN; kèm nhãn mã "EN"/"JA". TODO: thay bằng tài sản chính thức khi designer giao. | Thiết kế chưa có cờ EN/JA; cờ tạm giữ bố cục đồng nhất cho tới khi có tài sản chính thức | no |
| D002 | Bản dịch JA do agent soạn có được dùng khi phát hành không | Dùng bản nháp, đánh dấu cần người bản ngữ duyệt | Đã chốt trong clarifications; chưa phải bản cuối | no |
| D003 | Danh sách mở ra trông thế nào (thiết kế chưa vẽ trạng thái mở) | **Đã chốt** (clarifications.md, Session 2026-12-01): popup menu neo ngay dưới dropdown, mỗi mục gồm cờ và mã | Gần nhất với dropdown trong thiết kế | no |

## 4. Requirements

### Foundation (0xx)

- **FR-001** App hỗ trợ ba ngôn ngữ hiển thị là VN, EN và JA; ngôn ngữ mặc định là VN.
- **FR-002** Mọi chữ hiển thị trong app đều có đủ bản VN, EN và JA.

### Navigation (1xx)

- **FR-101** Người dùng thấy dropdown ngôn ngữ ngay trên header màn Login, không phải đi đâu thêm.

### Login — vùng dropdown ngôn ngữ (2xx)

- **FR-201** Dropdown hiển thị cờ, mã và mũi tên của ngôn ngữ đang dùng; mặc định là cờ Việt Nam và "VN"; EN dùng cờ United Kingdom và "EN", JA dùng cờ Japan và "JA" (cờ tạm dạng vector, cùng kích thước cờ VN, TODO thay khi designer giao tài sản).
- **FR-202** Bấm dropdown thì mở danh sách các ngôn ngữ được hỗ trợ dưới dạng popup menu neo ngay dưới dropdown, mỗi mục gồm cờ và mã.
- **FR-203** Chọn một ngôn ngữ thì danh sách đóng và cờ, mã trên dropdown đổi theo ngôn ngữ vừa chọn.

### Interaction (4xx)

- **FR-401** Sau khi chọn, toàn bộ chữ hiển thị (cả Home tạm và thông báo lỗi) đổi ngay sang ngôn ngữ mới, không cần mở lại app.
- **FR-403** Nhãn trợ năng (mô tả cho TalkBack) của các phần tử cũng đổi theo ngôn ngữ đang chọn.
- **FR-402** Ngôn ngữ đã chọn được lưu trên thiết bị và dùng lại ở những lần mở app sau.

### Security (6xx)

- **FR-601** Chọn ngôn ngữ không yêu cầu đăng nhập.

## 5. Business Rules

- Mở app thì dùng ngôn ngữ đã lưu; chưa có hoặc không hợp lệ thì dùng VN (BR-001)
- Danh sách chỉ có VN, EN, JA nên không thể chọn giá trị ngoài danh sách (BR-002)
- Lựa chọn lưu ngay khi chọn, chỉ trên thiết bị, không gắn với tài khoản (BR-003)
- Đổi ngôn ngữ thì mọi chữ đổi theo, riêng dòng ROOT FURTHER giữ nguyên theo thiết kế (BR-004)
- Dropdown hiện cờ và mã khớp ngôn ngữ đang dùng; VN theo thiết kế, EN (United Kingdom) và JA (Japan) dùng cờ tạm theo D001 (DEC-001)

## 6. Screens

| Screen Name | SCR### | What User Sees | What User Can Do |
|-------------|--------|-----------------|-------------------|
| Login — vùng dropdown ngôn ngữ ở header (khung màn thuộc F001_SunnerAuthentication) | SCR001/REG001 | Cờ, mã ngôn ngữ ("VN" mặc định) và mũi tên cạnh logo; khi bấm thì thấy popup menu VN/EN/JA ngay dưới dropdown | Mở danh sách, chọn một ngôn ngữ, chạm ra ngoài để đóng |

### User Journey

1. Người dùng mở app, thấy màn Login với dropdown "VN" kèm cờ Việt Nam ở header.
2. Người dùng bấm dropdown — popup menu VN, EN, JA hiện ra ngay dưới dropdown.
3. Người dùng chọn EN — danh sách đóng, dropdown hiện "EN" và mọi chữ trên màn Login chuyển sang tiếng Anh (trừ ROOT FURTHER).
4. Người dùng đăng nhập và vào Home tạm — chữ ở đó cũng là tiếng Anh.
5. Lần sau mở app, màn đầu tiên vẫn hiện bằng tiếng Anh.

## 7. User Stories

### US001_SelectDisplayLanguage — Chọn ngôn ngữ hiển thị

**Actor:** Người dùng app
**Goal:** Chọn VN, EN hoặc JA ngay trên màn Login để đọc app bằng ngôn ngữ mình quen.
**Business value:** Người dùng hiểu màn Login và các thông báo lỗi, không bị cản trước khi đăng nhập.

**Acceptance Criteria:**
- [ ] Dropdown ở header Login hiện cờ, mã và mũi tên; mặc định là "VN" với cờ Việt Nam; EN dùng cờ United Kingdom, JA dùng cờ Japan (cờ tạm).
- [ ] Bấm dropdown thì thấy popup menu neo ngay dưới dropdown với đúng ba ngôn ngữ VN, EN, JA.
- [ ] Chọn xong, cờ và mã đổi, mọi chữ (trừ ROOT FURTHER) hiện bằng ngôn ngữ mới, kể cả Home tạm và thông báo lỗi; nhãn trợ năng cũng đổi theo.
- [ ] Không cần đăng nhập để chọn.

### US002_PersistLanguageChoice — Giữ ngôn ngữ đã chọn

**Actor:** Người dùng app
**Goal:** Lần sau mở app vẫn thấy ngôn ngữ mình đã chọn.
**Business value:** Người dùng khỏi phải chọn lại mỗi lần mở app.

**Acceptance Criteria:**
- [ ] Đóng hẳn app rồi mở lại thì ngôn ngữ vẫn là ngôn ngữ đã chọn.
- [ ] Lần đầu mở app (chưa chọn gì) thì ngôn ngữ là VN.

## 8. Scenarios

### US001_SelectDisplayLanguage — Happy Path

**Given** màn Login đang hiện bằng VN, **When** người dùng mở dropdown và chọn EN, **Then** danh sách đóng, dropdown hiện "EN" và chữ mô tả, bản quyền chuyển sang tiếng Anh.

### US001_SelectDisplayLanguage — Error: đang hiện thông báo lỗi đăng nhập

**Given** màn Login đang hiện thông báo lỗi bằng VN, **When** người dùng chọn JA, **Then** thông báo lỗi cùng lúc hiện bằng tiếng Nhật và trạng thái đăng nhập không bị huỷ.

### US002_PersistLanguageChoice — Happy Path

**Given** người dùng đã chọn EN rồi đóng hẳn app, **When** mở lại app, **Then** màn đầu tiên hiện bằng tiếng Anh.

### US002_PersistLanguageChoice — Error: giá trị đã lưu không dùng được

**Given** giá trị ngôn ngữ đã lưu bị hỏng hoặc không nằm trong danh sách, **When** người dùng mở app, **Then** app hiện bằng VN và không báo lỗi gì.

## 9. Edge Cases

| Scenario | What Happens | User-Facing Message |
|----------|--------------|----------------------|
| Chạm ra ngoài popup menu đang mở | Popup menu đóng, ngôn ngữ giữ nguyên | "None — silent handling" |
| Chọn lại đúng ngôn ngữ đang dùng | Danh sách đóng, không đổi gì | "None — silent handling" |
| Chọn giá trị ngoài danh sách (thiết kế ghi "Invalid language selection") | Không thể xảy ra vì danh sách cố định ba mục; không cần làm thông báo này | "None — trạng thái không đạt được" |
| Lưu lựa chọn thất bại | Phiên hiện tại vẫn dùng ngôn ngữ mới; lần mở sau có thể về ngôn ngữ cũ hoặc VN `[INFERRED]` | "None — silent handling" |
| Giá trị đã lưu bị hỏng khi mở app | Dùng VN | "None — silent handling" |
| Đổi ngôn ngữ khi đang đăng nhập hoặc đang hiện lỗi | Trạng thái đăng nhập giữ nguyên, thông báo lỗi hiện lại bằng ngôn ngữ mới | Thông báo lỗi hiện bằng ngôn ngữ vừa chọn |

## 10. Edge Behaviours to Verify

- **FR-001** → Lần đầu mở app thấy VN; dropdown chỉ cho chọn VN, EN, JA.
- **FR-002** → Với từng ngôn ngữ, không còn chữ nào thiếu bản dịch hay hiện nguyên khoá.
- **FR-201** → Mặc định dropdown hiện cờ Việt Nam và "VN".
- **FR-202** → Bấm dropdown thì popup menu hiện ngay dưới dropdown.
- **FR-203** → Chọn EN/JA thì cờ (United Kingdom / Japan) và mã trên dropdown đổi đúng.
- **FR-401** → Sau khi chọn, màn Login, Home tạm và thông báo lỗi đều hiện bằng ngôn ngữ mới; ROOT FURTHER không đổi.
- **FR-403** → Đổi ngôn ngữ thì nhãn trợ năng (TalkBack) đổi theo.
- **FR-402** → Đóng hẳn rồi mở lại app, ngôn ngữ vẫn giữ.
- **FR-601** → Chọn ngôn ngữ được khi chưa đăng nhập.

## 11. Risks & Known Issues

| ID | Type | Description | Impact | Status |
|----|------|--------------|--------|--------|
| RISK-01 | risk | Bản dịch JA do agent soạn, chưa có người bản ngữ duyệt | Người dùng Nhật có thể thấy câu chữ chưa tự nhiên (xem D002) | [UNVERIFIED] |
| RISK-02 | risk | Chữ EN/JA dài hơn hoặc ngắn hơn VN có thể làm tràn hay lệch bố cục thiết kế | Màn Login lệch so với thiết kế khi đổi ngôn ngữ | [UNVERIFIED] |
| RISK-03 | risk | Cờ EN/JA là cờ vector tiêu chuẩn dùng tạm, chưa phải tài sản của designer | Cờ có thể lệch phong cách thiết kế cho tới khi thay bằng tài sản chính thức (xem D001) | [INFERRED] |

## 12. Dependencies

| Dependency | Type | Why this feature needs it | Evidence |
|------------|------|-----------------------------|----------|
| F001_SunnerAuthentication | feature | Giữ khung màn Login và các chuỗi cần dịch (thông báo lỗi, Home tạm) | SCR001_Login, FR-401 |
| Thiết kế MoMorph [iOS] Login | data | Nguồn của cờ VN, nhãn mã và bố cục dropdown; cờ EN/JA dùng tạm cho tới khi designer giao tài sản | FR-201, D001 |

## 13. Configuration

```text
DEFAULT_LANGUAGE = VN               # ngôn ngữ khi chưa có lựa chọn đã lưu
SUPPORTED_LANGUAGES = VN, EN, JA    # danh sách cố định hiển thị trong dropdown
```
