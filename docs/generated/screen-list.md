# Screen List

**Project**: SAA Mock Project — ứng dụng Android (Kotlin + Jetpack Compose) cùng backend Supabase chạy local
**Generated**: 2026-12-01
**Analysis Scope**: Màn hình Login (MoMorph [iOS] Login 8HGlvYGJWq) và Home tạm, đăng ký lúc promote từ bản nháp spec; chưa có code.

**Code Format**: All codes MUST follow `SCR###_NameSlug` format (e.g., SCR001_LoginForm, SCR002_Dashboard) | `SCR###/REG###` for region-scoped references within a composite screen

**Note**: Feature mapping is managed in FeatureList.md only. UserStory mapping is done in UserStories.md (not in this document).

**Region Cross-ref**: Region codes are per-screen; REG001 under SCR001 is distinct from REG001 under SCR002.

## Screen Index

| Code | Name | Type | Components | Data Displayed |
|------|------|------|------------|----------------|
| SCR001_Login | Login | composite | TBD (draft) | TBD (draft) |
| SCR002_Home | Home tạm | atomic | TBD (draft) | TBD (draft) |

---

## SCR001_Login

**Feature:** F001 — Sunner Authentication (khung màn); F002 — Display Language Selection (vùng REG001)
**Route:** login (nav route trong app Android)
**Description:** Màn đăng nhập bằng tài khoản Google (mọi tài khoản): ảnh nền, logo, ô chọn ngôn ngữ, "ROOT FURTHER", mô tả, nút "LOGIN With Google", dòng lỗi và bản quyền.
**States:** idle, loading, error (network, generic), cancelled, success
**Type**: composite

### Related Screens

- SCR002_Home: Home tạm (navigation, sau khi đăng nhập thành công)

### Regions

| Code | Label | Owner | Independence Signals |
|------|-------|-------|---------------------|
| REG001 | Ô chọn ngôn ngữ ở header (cờ + mã + mũi tên) | F002_DisplayLanguage | distinct business workflow (chọn và lưu ngôn ngữ hiển thị, DataStore); không cần xác thực |

---

## SCR002_Home

**Feature:** F001 — Sunner Authentication
**Route:** home (nav route trong app Android)
**Description:** Home tạm hiển thị email tài khoản đang đăng nhập và nút Logout; sẽ được thay khi có thiết kế Home.
**States:** success (hiện email), confirm-logout dialog, session-expired dialog
**Type**: atomic

### Related Screens

- SCR001_Login: Login (navigation, sau khi đăng xuất hoặc phiên hết hạn)
