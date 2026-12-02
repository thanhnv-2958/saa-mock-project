---
status: implemented
authored_by: takumi
created: 2026-12-01
---

# Feature List

**Project**: SAA Mock Project — ứng dụng Android (Kotlin + Jetpack Compose, package `com.thanhdnv.saa`) cùng backend Supabase chạy local
**Generated**: 2026-12-01
**Analysis Scope**: Màn hình Login (MoMorph [iOS] Login 8HGlvYGJWq, 375×812) và Home tạm; nguồn là `clarifications.md`, `momorph/login-8HGlvYGJWq-specs.csv`, `.intent-enum.json`. Greenfield, chưa có code.

**Code Format**: All codes MUST follow `F###_NameSlug` format (e.g., F001_Auth, F002_UserProfile)
**Screen Code Format**: All screen codes MUST follow `SCR###_NameSlug` format (e.g., SCR001_LoginForm)
**User Story Code Format**: All US codes MUST follow `US###_NameSlug` format (e.g., US001_Login)
**Background Logic Code Format**: All BL codes MUST follow `BL###_NameSlug` format (e.g., BL001_ScheduledReport)
**Permission Code Format**: All PERM codes MUST follow `PERM###_NameSlug` format (e.g., PERM001_ViewReports)

**Feature Types**:
- `ui` - Feature has UI screens (SCR###)
- `background` - Feature only has background logic (BL###, no SCR###)
- `mixed` - Feature has both UI screens and background logic

**Related Screens column format**: Accepts `SCR###`, `SCR###/REG###`, or mixed comma-separated (e.g., `SCR001, SCR002/REG003`). Tokenizer splits on `,` then on `/`. No intra-screen shorthand (`SCR###/REG001+REG002` invalid) — enumerate each ref explicitly.

**Partial-screen ownership note**: A feature with only a `SCR###/REG###` ref owns the region, NOT the parent SCR. The screen shell (`SCR###`) must be owned by a separate F### with a bare `SCR###` ref (typically a layout/dashboard feature).

**Cross-reference**: See ScreenList Regions subsection for region definitions and the `REG###_NameSlug` registry.

## Feature Hierarchy

**Note**: Features are sorted by priority from highest to lowest (P0 → P1 → P2 → P3). Priority levels:
- **P0**: Core functionality, blocking issues, or essential features
- **P1**: High priority, significant features
- **P2**: Medium priority, standard features
- **P3**: Low priority, nice-to-have features

| Code | Name | Type | Language | Workspace | Priority |
|------|------|------|----------|-----------|----------|
| F001_SunnerAuthentication | Sunner Authentication | mixed | Kotlin | android/, backend/ | P0 |
| F002_DisplayLanguage | Display Language Selection | ui | Kotlin | android/ | P1 |

## Feature Details

### F001_SunnerAuthentication: Sunner Authentication

**Type**: mixed
**Description**: Một Sunner đăng nhập bằng tài khoản Google bất kỳ (không giới hạn domain), giữ phiên đăng nhập qua các lần mở app, rồi vào Home; có thể đăng xuất. Luồng: bấm "LOGIN With Google" → Credential Manager chọn tài khoản → Supabase `signInWithIdToken` → phiên hợp lệ → Home. Một mục đích nghiệp vụ duy nhất (có phiên đăng nhập hợp lệ), gồm các khả năng: đăng nhập, khôi phục phiên khi mở app, đăng xuất, Home tạm (hiển thị email + nút Logout, sẽ thay khi có thiết kế Home). Trạng thái đăng nhập: idle → loading → success | error(network, generic) | cancelled (huỷ chọn tài khoản thì không báo lỗi, về idle). Lỗi hiện dưới nút bằng chữ màu cam; spinner trong nút và chặn bấm đúp khi đang đăng nhập. Khung màn Login tĩnh (logo, "ROOT FURTHER", mô tả, bản quyền) thuộc feature này.

**Workspace**: android/ (UI Compose, Credential Manager, Supabase client), backend/ (Supabase local: cấu hình Auth, provider Google bật, provider email tắt)
**Languages**: Kotlin
**Components**: TBD (draft)

**Related Screens**:
- SCR001_Login: Login (MoMorph [iOS] Login 8HGlvYGJWq). F001 sở hữu khung màn (bare SCR001); F002_DisplayLanguage chỉ sở hữu vùng dropdown ngôn ngữ (SCR001/REG001).
- SCR002_Home: Home tạm (email người dùng + nút Logout)

**Related User Stories**:
- TBD (draft) — ý định: đăng nhập bằng tài khoản Google bất kỳ; thấy lỗi rõ ràng khi mạng lỗi hoặc lỗi chung; tự vào Home khi mở app với phiên còn hợp lệ; đăng xuất từ Home

**Related APIs/Routes**:
- TBD (draft) — Supabase Auth `signInWithIdToken` (gọi qua SDK, chưa gán mã ROUTE###); nav route `login` và Home trong app Android

**Related Data Models**:
- TBD (draft) — người dùng do Supabase Auth quản lý; chưa có bảng riêng nào được quyết định

**Related Background Logic**:
- Không có (hook chặn domain đã gỡ 2026-12-01 — clarifications.md, "requirement change by user")

**Related Permissions**:
- Không có (luật theo domain email đã gỡ 2026-12-01); chỉ còn route guard theo phiên — xem `docs/system/permissions.md`

---

### F002_DisplayLanguage: Display Language Selection

**Type**: ui
**Description**: Người dùng app chọn ngôn ngữ hiển thị VN/EN/JA từ dropdown trên header màn Login (cờ + mã ngôn ngữ + mũi tên); mặc định VN. Luồng: bấm dropdown → chọn ngôn ngữ → nhãn/cờ cập nhật → toàn bộ chữ hiển thị render lại theo ngôn ngữ mới → lựa chọn lưu cục bộ bằng DataStore và giữ lại ở lần mở app sau. Bản dịch JA do agent soạn, đánh dấu `<!-- TODO: native review -->` trong `values-ja/strings.xml`, chưa phải bản cuối. Không cần xác thực nên chạy độc lập với F001 (F001 chỉ dùng chuỗi đã bản địa hoá, gồm cả thông báo lỗi).

**Workspace**: android/
**Languages**: Kotlin
**Components**: TBD (draft)

**Related Screens**:
- SCR001/REG001: vùng dropdown ngôn ngữ ở header màn Login (MoMorph [iOS] Login 8HGlvYGJWq). Khung màn SCR001_Login thuộc F001_SunnerAuthentication.

**Related User Stories**:
- TBD (draft) — ý định: chọn ngôn ngữ VN/EN/JA; ngôn ngữ đã chọn được giữ sau khi mở lại app

**Related APIs/Routes**:
- TBD (draft) — không có API; chỉ lưu cục bộ

**Related Data Models**:
- TBD (draft) — tuỳ chọn ngôn ngữ lưu trong DataStore (chưa gán mã MODEL###)

**Related Background Logic**:
- TBD (draft) — không có

**Related Permissions**:
- TBD (draft) — không có (không cần đăng nhập)

---

## Summary

- **Total Features**: 2
- **Total Screens**: 2
- **Total User Stories**: TBD (draft)
- **Total Routes**: TBD (draft)
- **Total Data Models**: TBD (draft)
- **Total Background Logic**: TBD (draft)
- **Total Permissions**: TBD (draft)
- **Languages Detected**: Kotlin

## Cross-Reference Validation

- [x] All F### codes are unique
