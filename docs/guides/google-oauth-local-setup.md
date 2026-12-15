# Cài đặt Google OAuth cho môi trường local

Hướng dẫn này bật đăng nhập Google thật cho app Android `com.thanhdnv.saa` chạy với Supabase local.
Chưa làm các bước dưới đây thì app vẫn chạy bình thường, chỉ có điều bấm "LOGIN With Google" sẽ hiện
dòng lỗi chung (logcat: `GOOGLE_WEB_CLIENT_ID is blank`).

> Không commit client ID, client secret hay key nào vào git. Mọi giá trị chỉ nằm trong
> `backend/.env` và `android/local.properties`, hai file này đã có trong `.gitignore`.

## 0. Chuẩn bị

| Cần có | Ghi chú |
|---|---|
| OrbStack (hoặc Docker Desktop) đang chạy | Supabase CLI gọi `docker` |
| `docker` có trên PATH | OrbStack không tự thêm. Chạy trong mỗi shell: `export PATH="/Applications/OrbStack.app/Contents/MacOS/xbin:$PATH"` |
| Android SDK Platform API 37.1 | App build với `compileSdk` 37.1 (Compose 1.13 và OkHttp 5.5 bắt buộc). Android Studio → SDK Manager → SDK Platforms → Android 17 (API 37.1), hoặc `sdkmanager "platforms;android-37.1"` |
| Emulator có Google Play, đã thêm tài khoản Google | Dùng AVD `Pixel_10_Pro` (đã bật Play Store). Thêm một tài khoản Google bất kỳ trong Settings của emulator (app không giới hạn domain). Nếu consent screen ở trạng thái *Testing* (bước 2), tài khoản đó phải nằm trong **Test users** |
| Quyền tạo OAuth client trên Google Cloud | Dùng project tạo bằng Gmail cá nhân, không thuộc tổ chức nào (xem bước 2.1) |

## 1. Lấy SHA-1 của debug keystore

```bash
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android | grep SHA1
# hoặc: cd android && ./gradlew :app:signingReport
```

SHA-1 debug của máy dùng để dựng dự án (đo ngày 2026-12-01):

```text
00:88:A9:A9:DC:57:64:B4:C9:33:9B:8A:7E:A9:8E:43:E3:1D:95:99
```

Đây là vân tay công khai của khóa debug, không phải bí mật. Mỗi máy có `~/.android/debug.keystore` riêng,
nên dev khác phải tự chạy lệnh trên và tạo thêm một Android client cho SHA-1 của mình (bước 2.4).

## 2. Tạo OAuth client trên Google Cloud Console

1. Mở https://console.cloud.google.com/, đăng nhập bằng **Gmail cá nhân** rồi tạo project với **Parent resource** = *No organization*.
   - Không dùng tài khoản công ty để đăng nhập Console: tài khoản Workspace thường không tạo được project (ô Parent resource bắt buộc), và app không cần tài khoản công ty.
2. Vào **Google Auth Platform** (tên cũ: *OAuth consent screen*):
   - **Audience → External**, giữ trạng thái *Testing*. Ở trạng thái này Google chỉ cho các tài khoản trong danh sách
     **Test users** đăng nhập, nên thêm từng tài khoản bạn định dùng để thử (nếu không sẽ bị chặn hoặc gặp cảnh báo
     "app chưa được xác minh"). Tài khoản nào trong danh sách cũng dùng được.
   - Muốn tài khoản Google **ngoài** danh sách Test users cũng đăng nhập được, chuyển **Audience → Publishing status**
     sang *In production* (nút *Publish app*). Ba scope cơ bản `openid`, `email`, `profile` thường không cần Google
     xác minh, nhưng Google vẫn có thể hiện thông báo "app chưa được xác minh" cho tới khi xác minh xong
     **Branding** (tên app, logo, tên miền, liên kết chính sách). Chỉ cần thử trên máy dev thì để *Testing* là đủ.
   - Không chọn **Internal**: lựa chọn đó chỉ cho tài khoản của một tổ chức Workspace đăng nhập, trái với yêu cầu
     "mọi tài khoản Google" (clarifications.md, "2026-12-01, requirement change by user").
   - **Branding**: điền tên app (ví dụ `SAA local`) và email hỗ trợ. Scope mặc định (`openid`, `email`,
     `profile`) là đủ.
3. **Clients → Create client → Web application**
   - Đặt tên tùy ý, ví dụ `SAA Supabase local`. Không cần *Authorized redirect URIs*: app gửi thẳng
     ID token cho Supabase, không đi qua trang redirect nào.
   - Lưu lại **Client ID** và **Client secret** ngay (Console có thể chỉ hiện secret một lần).
4. **Clients → Create client → Android**
   - Package name: `com.thanhdnv.saa`
   - SHA-1 certificate fingerprint: giá trị ở bước 1.
   - Client này không có secret và app không đọc ID của nó. Google dùng nó để xác nhận chữ ký của app
     khi mở hộp chọn tài khoản.

## 3. Điền giá trị vào máy

### 3.1 `backend/.env` (Supabase dùng để kiểm tra ID token)

```bash
cd backend
cp .env.example .env   # chỉ khi chưa có .env
```

```dotenv
GOOGLE_WEB_CLIENT_ID=<Web client ID>.apps.googleusercontent.com
GOOGLE_WEB_CLIENT_SECRET=<Web client secret>
```

Chỉ dùng **Web client** ở đây, không dùng Android client ID: `client_id` trong `supabase/config.jsonc`
phải trùng với audience của ID token mà app gửi lên.

Khởi động lại Supabase để nạp giá trị mới:

```bash
cd backend
export PATH="/Applications/OrbStack.app/Contents/MacOS/xbin:$PATH"
supabase stop && supabase start
```

Supabase CLI tự đọc `backend/.env`. Biến cùng tên đã `export` trong shell được ưu tiên hơn file, nên nếu
từng export giá trị cũ thì chạy `unset GOOGLE_WEB_CLIENT_ID GOOGLE_WEB_CLIENT_SECRET` trước.

### 3.2 `android/local.properties` (app đọc lúc build)

Lấy publishable key của stack local (key dev local, không phải bí mật production):

```bash
cd backend && supabase status -o env | grep '^PUBLISHABLE_KEY'
```

```properties
GOOGLE_WEB_CLIENT_ID=<cùng Web client ID ở 3.1>
SUPABASE_URL=http://10.0.2.2:54321
SUPABASE_PUBLISHABLE_KEY=<giá trị PUBLISHABLE_KEY ở trên>
```

- `GOOGLE_WEB_CLIENT_ID` của app và của `backend/.env` phải là **cùng một** Web client ID.
- `10.0.2.2` là máy host nhìn từ emulator. Client secret **không bao giờ** đưa vào app.
- `KUDOS_SHARE_URL_PREFIX` (tuỳ chọn): tiền tố của nút Copy Link trên màn Kudos, app chép `<tiền tố>/kudos/<id>`. Để trống thì bản debug dùng `http://localhost`; build release bắt buộc `https://` (xem 3.3).
- Mẫu đầy đủ nằm ở `android/local.properties.example`.

**Máy thật hoặc emulator qua `adb reverse`.** Thay vì `10.0.2.2`, đặt `SUPABASE_URL=http://127.0.0.1:54321` rồi chuyển cổng của máy tới Supabase local:

```bash
adb reverse tcp:54321 tcp:54321
# nhiều thiết bị cùng cắm: adb -s <serial> reverse tcp:54321 tcp:54321
```

Cách này chạy được cho cả máy thật lẫn emulator, vì bản debug cho phép http tới `127.0.0.1` (và `10.0.2.2`) trong `src/debug/res/xml/network_security_config.xml`.

Build và cài lại, vì các giá trị này được đóng vào `BuildConfig` lúc build:

```bash
cd android
ANDROID_SERIAL=emulator-5554 ./gradlew :app:installDebug
```

Luôn đặt `ANDROID_SERIAL` khi có điện thoại thật đang cắm vào máy: `installDebug` cài lên **mọi** thiết bị
đang kết nối.

### 3.3 Build release cần `SUPABASE_URL` và `KUDOS_SHARE_URL_PREFIX` https

Hai task Gradle `verifyReleaseSupabaseUrl` và `verifyReleaseKudosShareUrlPrefix` chạy trước mọi task release và dừng build nếu `SUPABASE_URL` hoặc `KUDOS_SHARE_URL_PREFIX` không bắt đầu bằng `https://`, để địa chỉ http của bản debug không bao giờ lọt vào bản phát hành. Đặt giá trị theo một trong ba cách (`-P` thắng biến môi trường, biến môi trường thắng `local.properties`):

```bash
cd android
./gradlew :app:assembleRelease -PSUPABASE_URL=https://<project-ref>.supabase.co -PKUDOS_SHARE_URL_PREFIX=https://<share-host>
# hoặc: ORG_GRADLE_PROJECT_SUPABASE_URL=https://<project-ref>.supabase.co ORG_GRADLE_PROJECT_KUDOS_SHARE_URL_PREFIX=https://<share-host> ./gradlew :app:assembleRelease
# hoặc: SUPABASE_URL=https://... và KUDOS_SHARE_URL_PREFIX=https://... trong android/local.properties
```

Build debug không chạy kiểm tra này.

## 4. Kiểm tra sau khi đăng nhập thật

1. Mở app, bấm "LOGIN With Google", chọn một tài khoản Google (phải nằm trong **Test users** nếu consent screen đang *Testing*) → app sang Home (đếm ngược, địa điểm, danh sách giải thưởng); bấm tab Profile để thấy email. Dữ liệu Home có sau `supabase db reset` (nạp `seed.sql`); chưa nạp thì Home hiện popup lỗi tải. Muốn thử màn Viết Kudo thì xem mục dữ liệu local của `backend/README.md`: `seed_write_kudo.sql` (nạp cùng `supabase db reset`) thêm 10 Sunner mẫu, và `backend/supabase/snippets/link-signed-in-accounts-to-sunners.sql` (chỉ chạy local) biến tài khoản Google vừa đăng nhập thành Sunner để danh sách người nhận dùng được.
2. Thử một tài khoản Google thứ hai (đã thêm vào Test users): đăng nhập được, không có lỗi nào liên quan đến domain.
3. Ở tab Profile, bấm Logout và xác nhận → về Login; mở lại app vẫn thấy Login.

Chạy bộ test E2E trên máy thật: xem [e2e-on-device.md](e2e-on-device.md).

Muốn xem user vừa tạo, mở Supabase Studio (http://127.0.0.1:54323 → Table Editor, schema `auth`, bảng `users`).

## 5. Lỗi thường gặp

| Hiện tượng (logcat hoặc trên app) | Nguyên nhân hay gặp | Cách xử lý |
|---|---|---|
| `GoogleIdTokenProvider: GOOGLE_WEB_CLIENT_ID is blank` | Chưa điền, hoặc điền rồi nhưng chưa build lại | Điền `android/local.properties`, chạy lại `installDebug` |
| `LoginViewModel: Account picker failed: <Exception>` ngay khi bấm | Emulator chưa có tài khoản Google; Android client sai package hoặc SHA-1; chưa cấu hình Google Auth Platform | Xem lại bước 0, 1, 2. Đổi máy hoặc keystore thì phải tạo Android client mới |
| `SupabaseAuthRepository: Sign-in exchange failed: ...(HTTP 400)` | Supabase từ chối ID token: Web client ID trong `backend/.env` khác của app, hoặc chưa khởi động lại Supabase | Cho hai file dùng cùng Web client ID rồi `supabase stop && supabase start` |
| Google chặn ngay ở hộp chọn tài khoản (app chưa được xác minh) | Consent screen đang *Testing* và tài khoản chưa có trong **Test users** | Thêm tài khoản vào Test users, hoặc publish app (bước 2) |
| Dòng lỗi mạng dù emulator vẫn có mạng | App không tới được Supabase local | `curl http://127.0.0.1:54321/auth/v1/health`; kiểm tra `SUPABASE_URL=http://10.0.2.2:54321` |
| `docker: command not found` khi chạy `supabase` | OrbStack chưa có trên PATH | `export PATH=...` như bước 0 |
| Gradle báo thiếu platform `android-37.1` | Chưa cài SDK Platform API 37.1 | `sdkmanager "platforms;android-37.1"` |
| `Release builds need an https SUPABASE_URL` hoặc `Release builds need an https KUDOS_SHARE_URL_PREFIX` | Build release với giá trị đó là http hoặc để trống (`KUDOS_SHARE_URL_PREFIX` trống mặc định thành `http://localhost`) | Xem bước 3.3 |

## 6. Trước khi commit

```bash
git status --porcelain | grep -E 'local\.properties$|\.env$' && echo "LEAK" || echo "clean"
```

Lệnh phải in ra `clean`.
