# Bộ test E2E trên máy thật (Samsung A22)

Bộ test này chạy app debug thật, tài khoản Google thật và Supabase local trên **một** máy được ghim bằng
`ANDROID_SERIAL`. Nó nằm trong `androidTest` (gói `com.thanhdnv.saa.e2e`) nhưng bị loại khỏi lần chạy instrumented
thường nhờ annotation `@E2E` và dòng `notAnnotation` trong `android/app/build.gradle.kts`. Chỉ chạy qua script:

```bash
cd android
ANDROID_SERIAL=<serial> scripts/e2e/run-e2e-on-device.sh                       # cả bộ
ANDROID_SERIAL=<serial> scripts/e2e/run-e2e-on-device.sh --only LogoutE2ETest  # một lớp
ANDROID_SERIAL=<serial> scripts/e2e/run-e2e-on-device.sh --only RevokedSessionJourney
```

> **Không bao giờ** chạy bộ này bằng `connected*`: lệnh đó gỡ app (xoá dữ liệu) trên **mọi** máy đang cắm,
> kể cả điện thoại cá nhân. Lần chạy instrumented thường cũng phải ghim máy ảo:
> `ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest`.

## 1. Chuẩn bị (một lần)

| Cần có | Ghi chú |
|---|---|
| Supabase local đang chạy | `cd backend && supabase start`; script kiểm `GET 127.0.0.1:54321/auth/v1/health` = 200 |
| `docker` trên PATH | Script tự thêm `/Applications/OrbStack.app/Contents/MacOS/xbin` để đếm `auth.sessions` |
| Máy đã đăng nhập sẵn tài khoản Google dùng để test | Settings → Accounts. Nếu consent screen ở *Testing*, tài khoản phải nằm trong Test users |
| `E2E_GOOGLE_ACCOUNT=<email>` trong `android/local.properties` | File đã gitignore. Có thể truyền qua biến môi trường cùng tên |
| `SUPABASE_URL=http://127.0.0.1:54321` trong `local.properties` | App trên máy thật đi tới Supabase qua `adb reverse` (script tự đặt) |
| Máy cắm USB, đã mở khoá, màn hình sáng | Script dừng ngay nếu máy khoá hoặc tắt màn hình |
| Wi-Fi của máy mạnh hơn hoặc bằng -80 dBm | E3 và J1 bật rồi tắt chế độ máy bay; dưới khoảng -80 dBm Android không tự vào lại Wi-Fi nên cả bộ hỏng theo (xem § 5). Kiểm bằng `adb shell dumpsys wifi \| grep mWifiInfo` (`Supplicant state: COMPLETED`, `rssi`) trước khi chạy |
| App debug **đã đăng xuất** | Mỗi lần chạy bắt đầu và kết thúc ở trạng thái đăng xuất; đang đăng nhập thì script dừng, không xoá dữ liệu app |

## 2. Script làm gì

1. **Kiểm trước khi chạm vào máy**: máy có mặt, đã mở khoá, tài khoản có trên máy (chỉ đếm, không in), Supabase khoẻ,
   app đã đăng xuất. Ghi lại số `auth.sessions` ban đầu, chế độ máy bay, `stay_on_while_plugged_in`.
2. **Cài** app debug và APK test bằng `installDebug` / `installDebugAndroidTest` (`install -r`, giữ dữ liệu app).
3. **Đưa ngôn ngữ app về mặc định (VN)** cho lần chạy: file DataStore được chép sang một bên trong thư mục của app
   và trả lại nguyên vẹn khi kết thúc.
3b. **Fixture Kudos** (`kudos-e2e-fixture.sql`, phase 11): trước bộ test, script chạy SQL trên Supabase local qua `docker exec psql` với `-v e2e_email=<tài khoản>` và `-v e2e_day=<ngày ICT>`. Tài khoản E2E được gắn vào sunner Huỳnh Dương Xuân Nhật (người gửi kudos mới nhất) và hôm nay thành ngày đặc biệt (x2). Email không nằm trong file, và output đi qua bộ che. `kudos-e2e-cleanup.sql` chạy trong `trap` khi thoát (kể cả lỗi): xoá tim của tài khoản E2E, trả email sunner về giá trị seed, và chỉ xoá ngày đặc biệt mà chính fixture đã chèn. Ngày đó được ghi vào bảng `e2e_fixture.kudos_special_days` (schema riêng, ngoài `api.schemas`, bị xoá khi dọn); ngày vốn đã đặc biệt từ trước lần chạy (seed hoặc quản trị) thì giữ nguyên. Kết quả nằm ở `kudos-fixture.txt` trong thư mục chạy.
3c. **Ảnh Kudo** (phase 08): script đẩy `scripts/e2e/fixtures/write-kudo-photo.jpg` (800×800, lấy từ `backend/supabase/seed-storage`)
   vào `/sdcard/Pictures/saa-e2e-write-kudo.jpg` và quét MediaStore để Photo Picker thấy ảnh mới nhất. Khi thoát, script xoá
   file và dòng MediaStore của nó.
4. **Chạy nhóm một tiến trình** (E1–E7) bằng một lệnh `am instrument -e annotation …E2E -e notAnnotation …E2EJourneyStep`.
5. **Chạy các hành trình** (J1–J4): mỗi bước là một lần `am instrument -e class <Journey>#stepN` (khởi động lạnh),
   giữa các bước script `force-stop` app và làm thao tác phía máy tính (bật/tắt máy bay, gỡ/đặt lại `adb reverse`).
6. **Kiểm sau khi chạy**: `auth.sessions` trở về giá trị ban đầu, app không còn lưu phiên nào. Chụp **V1**: màn Login
   tiếng Việt sau khi chạy, để so với khung MoMorph bằng mắt (không so điểm ảnh).
5b. **Test ghi** `WriteKudoE2ETest` (phase 08): một lần `am instrument` riêng, chạy **cuối cùng** sau J1–J4 (`--only WriteKudoE2ETest`
   cũng được). Script truyền `-e e2eRunId <run id>`; mọi tiêu đề kudo của lần chạy có dạng `E2E-<run id>`.
6b. **Dọn dữ liệu ghi** (`write-kudo-e2e-cleanup.sql` và Storage): chạy sau kiểm tra và lại trong `trap` (idempotent). Trước
   hết xoá object `kudos-images` của các kudo của lần chạy qua `DELETE /storage/v1/object/kudos-images`, bằng service key đọc
   trong tiến trình script (không in, không ghi file). Sau đó mới xoá hàng kudo (kéo theo `kudos_images`, `kudos_hashtags`,
   `kudos_hearts`). Không xoá thẳng `storage.objects` bằng SQL: trigger `protect_objects_delete` chặn ("Use the Storage API").
   Kiểm sau khi dọn: `kudos` = 388, object `kudos-images` = số trước lần chạy (6), không còn hàng nào mang run id.
7. **Trả máy về như cũ** (kể cả khi lỗi giữa chừng; thứ tự: dọn Write Kudo → dọn fixture Kudos → xoá ảnh → máy): chế độ máy bay, `adb reverse tcp:54321`, `stay_on_while_plugged_in`,
   ngôn ngữ app. Nếu máy mất kết nối USB, script đợi tối đa 60 giây rồi ghi rõ những gì cần trả lại bằng tay.

`am instrument` luôn trả mã 0 kể cả khi test hỏng, nên script đọc kết quả trong output: phải có đúng dòng
`OK (n tests)` với n là số test đã ghim trong script (`pinned_tests`, F-1) và không có `FAILURES!!!`,
`INSTRUMENTATION_FAILED` hay `Process crashed`. Script cũng đếm `@Test` (và `@E2EJourneyStep`) trong source và dừng ngay
nếu khác số đã ghim: thêm hay bớt test thì phải sửa cả hai chỗ. Script trả 0 khi mọi thứ đạt, 1 khi có test
hoặc hậu điều kiện hỏng, 2 khi dừng ở bước kiểm trước.

Kết quả từng lần chạy nằm ở `android/app/build/e2e/<thời điểm>/` (gitignore): output đã che tài khoản, log cài đặt,
ảnh V1, và khi có test hỏng thì ảnh chụp màn hình + cây giao diện trong `failures/` (có thể thấy tài khoản, nên không
đưa ra ngoài `build/`).

## 3. Các kịch bản

| ID | Test | Kiểm điều gì | AC |
|---|---|---|---|
| E1 | `SignInE2ETest` | LOGIN → bảng chọn tài khoản; trong lúc bảng chọn đang mở, nút có spinner và bấm thêm không đổi gì; chọn tài khoản → Home; tab Profile hiện đúng email; `GET /user` bằng token đã lưu = 200 | 2, 3, 5 |
| E2 | `SignInE2ETest` | Back trên bảng chọn → Login trở lại bình thường, không dòng lỗi, không spinner | 4 |
| E3 | `SignInE2ETest` | Chế độ máy bay → LOGIN hiện dòng lỗi mạng, bảng chọn không mở | 4 |
| E4 | `LogoutE2ETest` | Home: Back rời app, mở lại vẫn Home. Profile → Đăng xuất → Huỷ giữ phiên (server vẫn nhận); xác nhận → Login, token cũ bị từ chối (403); Back trên Login rời app | 8 |
| E5 | `HomeContentE2ETest` | Home VN: tên địa điểm, `26/12/2026`, bộ đếm có số, giải đầu "Top Talent", vuốt ngang tới "MVP (Most Valuable Person)". Đổi EN ngay trên header: ngày `Dec 26, 2026` và mô tả giải tiếng Anh, không tải lại. Kéo xuống làm mới: thẻ giải vẫn trên màn. Profile → Back: dữ liệu và vị trí cuộn còn nguyên, không tải lại | 1–5 |
| E6 | `AwardsE2ETest` | Tab Awards: Top Talent, "10", "Cá nhân", "7.000.000 VNĐ"; menu → "Signature 2025 - Creator" → "5.000.000 VNĐ" và "8.000.000 VNĐ"; Back → Home. Chọn MVP rồi Home → ABOUT AWARD → Awards có Top Talent, cuộn về đầu trang. Home: vuốt hàng giải, "Chi tiết" thẻ 2 → Awards Top Project, "02", "15.000.000 VNĐ", đầu trang, không có "Sắp ra mắt" | F004 SC-012, F001 US006, F003 SC-009 |
| E7 | `KudosE2ETest` | Tab Kudos: "1/5" và "388 KUDOS". Sang trang 2 rồi chọn hashtag "#Dedicated": về "1/5", mọi thẻ đều có "#Dedicated"; chọn lại → bỏ lọc. Tim: thẻ đầu Highlight "8 tim" → "9 tim" → về "8 tim"; kudos do tài khoản E2E gửi (sunner đã gắn) hiện tim xám, chạm không đổi. FAB "S" → Kudos ở đầu trang, giữ bộ lọc; "x2" cạnh "Số tim bạn nhận được"; Copy Link → "Link copied — ready to share!". Bước 4 (All Kudos): Kudos → "View all Kudos" → tiêu đề "All Kudos" và "ALL KUDOS", không có header shell, tab Kudos được chọn ở thanh dưới; cuộn tới cuối hai lần → ≥ 30 id thẻ khác nhau (3 trang, keyset thật); Back ở thanh đầu → tab Kudos với "View all Kudos" vẫn trên màn; mở lại bắt đầu từ đầu danh sách; Back hệ thống → tab Kudos, không về Home | F005 US001/US002/US006/US007, F005 US009/US010 / SC-009 (live), F006 SC-011 / US001–US003 / US006, F001 SC-009, F003 SC-011 |
| E8 | `KudoDetailE2ETest` | Tab Kudos → ALL KUDOS "Xem chi tiết" của kudos mới nhất (5 ảnh) → chi tiết: tiêu đề "Kudo", không có header shell, tab Kudos được chọn, 5 ô ảnh và không có ô thứ 6. Ô ảnh 3 mở viewer; vuốt sang ảnh 4 (viewer vẫn mở); Back hệ thống đóng viewer và chi tiết còn nguyên; Back trên thanh đầu về tab Kudos, ALL KUDOS đúng vị trí cũ. Kudos thứ 3 (ẩn danh, 0 ảnh): "Người gửi ẩn danh" + bí danh, không có mã phòng ban, không có ô ảnh. Mã phòng ban của người gửi có thật trên Kudos không ẩn danh (đối chứng) | F005 US012/US013/US015/US016, SC-017 (E2E), SC-018 (ảnh live), F001 Back |
| E9 | `KudoDetailE2ETest` | All Kudos → cuộn 2 trang (20 id khác nhau) → chạm thân thẻ đầu trang → chi tiết → Back hệ thống về All Kudos, cùng thẻ đầu, không spinner tải lại; mở lại chi tiết rồi chạm tab Kudos → tab Kudos (không còn All Kudos, không còn chi tiết) | F005 US009/US010, F001 Back |
| W1 | `WriteKudoE2ETest` | Kudos → E03 (ô "Hôm nay, bạn muốn gửi kudos đến ai?") mở form "New Kudo" không có header shell; chọn người nhận bằng gõ lọc; tiêu đề `E2E-<run id>`, nội dung, một hashtag; Tiêu chuẩn cộng đồng → Back → form còn đủ trường; "+ Image" → chọn ảnh trong Photo Picker → Done → Gửi đi → toast "Đã gửi Kudos thành công!" và toast rời màn; ALL KUDOS có thẻ mới ở đầu; "Xem chi tiết" → chi tiết có tiêu đề và ô ảnh 1 | F007 US017/US019/US022/US023, FR-116..118, FR-413..415, SC-012 (E2E part); F005 |
| W2 | `WriteKudoE2ETest` | Huỷ: form đóng, mở lại trống; gõ → ẩn bàn phím → Back hệ thống rời form về tab; mở lại → Awards rời form. Script kiểm sau lần chạy: không có hàng nào mang tiền tố `E2E-<run id>-cancel` | F007 FR-117, F001 Back |
| J1 | `OfflineColdStartJourney` | Phiên bị thu hồi khi app không biết; mở lạnh lúc offline → Home với popup lỗi tải dữ liệu, không có hộp thoại hết hạn; online lại → hộp thoại hết hạn hiện trên Home → OK → Login | 6, 7 |
| J2 | `RevokedSessionJourney` | Thu hồi khi app ở nền, đang ở tab Profile → về foreground hiện hộp thoại một nút OK, Profile đúng tài khoản vẫn nằm dưới; Back/chạm ngoài không đóng; bị kill rồi mở lại vào Home và vẫn hiện; OK → Login, phiên lưu bị xoá | 7, 8 |
| J3 | `LanguageJourney` | Chọn EN trên Login → đăng nhập → khởi động lạnh vẫn EN ở Home; hộp thoại đăng xuất và hộp thoại hết hạn (trên Profile) đều EN; Login EN | 9 |
| J4 | `ColdStartSessionJourney` | Đăng nhập rồi mở lạnh với phiên đã lưu (force-stop, mở lại): Home hiện địa điểm và giải đầu, không có popup lỗi tải; tab Awards có giải, không "Chưa có giải thưởng" | Kiểm tra nhanh phía người dùng, không bảo vệ C-1 (M-C1 không làm J4 đỏ trên máy thật): `ColdStartContentRequestTest` (JVM) giữ C-1; xem `plans/261203-0945-awards-screen/reports/debugger-261203-cold-start-home-load-error.md` |

Sau khi đăng nhập app mở ở tab Home. Email và nút Đăng xuất nằm ở tab Profile; mọi test cần đăng xuất đều đi qua
`openProfile(account)` trước.

Thu hồi phiên không dùng khoá bí mật nào: test đọc phiên qua đúng các lớp lưu trữ của app (Keystore + prefs) rồi gọi
`POST /auth/v1/logout?scope=local` bằng chính access token đó và publishable key của app.

## 4. Những điều cần biết khi sửa test

- **Compose test chỉ đọc màn hình đang RESUMED.** Bảng chọn tài khoản của Google Play services làm app tạm dừng, nên
  lúc bảng chọn mở thì mọi truy vấn Compose đều trả rỗng. `CoveredLoginScreen` đọc (và bấm) thẳng cây semantics của
  Login đang bị che; các chỗ khác chờ bảng chọn đóng rồi mới đọc.
- **Tài khoản không bao giờ được in ra.** UI Automator ghi mọi selector vào logcat, nên dòng tài khoản được tìm bằng
  `textContains("@")` rồi so trong code và chạm theo toạ độ; lệnh `am instrument` được đưa qua stdin vì `adbd` ghi
  dòng lệnh shell vào logcat; thông báo lỗi chỉ ghi `<account>`.
- **Tab bar không có toạ độ với UI Automator.** Các tab dưới đáy là node Compose, `uiautomator dump` báo `[0,0][0,0]`:
  test chọn tab qua semantics (`Role.Tab` + nhãn), không qua toạ độ.
- **Node chỉ xuất hiện sau khi tải dữ liệu phải được chờ trước khi bấm.** Trạng thái đang tải chỉ vẽ tiêu đề và spinner;
  ô chọn giải thưởng chỉ có khi dữ liệu về, nên `performClick` ngay sau tiêu đề sẽ đua với mạng (xem `openSelector`).
- **Không retry trong test.** Chờ bằng `pollUntil` (250 ms một lần); chỉ được ngủ trong các khoảng "vắng mặt" 12 giây
  (3 giây ở E3).
- **Node nằm dưới mép màn hình báo kích thước 0×0.** `boundsInRoot` bị cắt theo vùng cuộn: hàng giải trên Home và nút
  "Chi tiết" của thẻ sau thẻ 1 không có toạ độ cho tới khi trang được cuộn tới. `performTouchInput` trên node như vậy
  chạm vào góc (0,0) và không làm gì. Trước khi vuốt phải cuộn trang bằng `scrollHomeDown()` cho tới khi nút hiện
  (`assertIsDisplayed`), rồi mới vuốt hàng. `scrollAwardsTo` (`performScrollToIndex`) không cần node hiện nên E5 không gặp.
- **Đảm bảo "trang ở đầu" phải có trạng thái trước để hỏng được.** Trang Awards giữ vị trí cuộn trong phiên; test chỉ
  kiểm `pageScrollPosition() == 0` sau khi đã cuộn xuống (chọn MVP), nếu không thì kiểm không bao giờ hỏng.
- **Test ghi chạy cuối và dọn sau.** `WriteKudoE2ETest` gửi kudo thật (một hàng và một object Storage), nên không được chạy
  trước các lớp đọc (số 388 và ảnh của thẻ mới nhất sẽ đổi). Số kudo đếm được trước lần chạy được ghi lại và kiểm lại sau
  khi dọn; thêm test ghi mới thì sửa cả pin và thứ tự trong script.
- **Toast và bàn phím đi theo đồng hồ của Compose.** Với `createEmptyComposeRule` (v2), Snackbar tự tắt và IME ẩn theo
  bộ đếm và animation chỉ chạy khi test gọi `waitUntil`/`waitForIdle`. `pollUntil` chỉ đọc cây semantics: toast sẽ đứng
  yên mãi. Chờ bằng `compose.waitUntil` (xem `WriteKudoScreenDriver.awaitToastGone`, `hideKeyboard`).
- **Photo Picker là cửa sổ của app khác** (`com.google.android.photopicker`, qua UI Automator). Ô ảnh là `View` không có
  text: lấy ô đầu lưới (ô ≥ 200 px). Chế độ chọn nhiều (2..5 ô trống) chỉ chọn, chưa trả ảnh về: phải bấm nút Done (nhãn
  trên `TextView` không clickable, nên tìm theo nhãn rồi chạm toạ độ).
- Muốn chạy một bước hành trình riêng (`--only Journey#stepN`) thì nhớ: bước đó cố ý để lại phiên cho bước sau, nên
  hậu điều kiện sẽ báo hỏng và lần chạy sau sẽ dừng ở bước kiểm. Hãy chạy cả hành trình.

## 5. Sự cố đã gặp

| Hiện tượng | Nguyên nhân | Cách xử lý |
|---|---|---|
| `adb: device not found` giữa chừng, adbd ghi `UsbFfs: connection terminated` | Kết nối USB bị reset | Cắm lại cho chắc; script đợi máy quay lại rồi trả trạng thái. Nếu app còn giữ phiên: mở app, bấm OK/Đăng xuất |
| Lần chạy instrumented (cả bộ E2E lẫn `am instrument` thường) đỏ hàng loạt test dùng `pressBack` (`ComposeTimeoutException` 5000 ms chờ một lần Back không tới), rồi tiến trình chết lúc kết thúc: `DeadObjectException` ở `UiAutomation.disconnect`, exit 255, thiếu dòng `OK (n tests)` | Kết nối USB bị reset giữa lần chạy: logcat có `adbd: UsbFfs: connection terminated` và 24 ms sau là `UiAutomationManager: UiAutomation service owner died`; từ đó mọi `UiDevice.pressBack` thất bại với `DeadObjectException`. Đã gặp trong lần chốt Write Kudo (2026-12-14): chạy lại y nguyên lệnh thì `OK (153 tests)`, không đổi mã | Coi là lỗi môi trường, không phải hồi quy: chạy lại cả lần chạy. Chỉ khi logcat không có hai dòng trên mới điều tra như lỗi thật. Nguyên nhân reset USB (cáp, cổng, hub) chưa chứng minh; thay cáp hoặc cổng nếu lặp lại |
| Thỉnh thoảng E1/J* hỏng "Home email not shown", logcat có `[28404] Failed to retrieve an ID token` | Lỗi phía Google Play services khi lấy ID token (1 lần / khoảng 16 lần đăng nhập khi đo) | Không phải lỗi app (app hiện đúng dòng lỗi chung). Chạy lại cả bộ; ghi nhận nếu lặp lại |
| Home báo lỗi tải (popup) ngay sau khởi động lạnh khi đã có phiên lưu; sự kiện `200 []` | Request đầu tiên đi trước khi SDK khôi phục phiên, nên mang khoá publishable (role anon) và RLS trả `[]`. Đã sửa: `BlockLoader` chờ `awaitSessionReady()` trước mỗi lần tải. Test bảo vệ là `ColdStartContentRequestTest` (JVM); J4 chỉ kiểm tra nhanh sau khởi động lạnh vì M-RED E2E không tái hiện được (xem `plans/261203-0945-awards-screen/evidence/mutation-log.md`) | Kiểm bằng test JVM (`ColdStartContentRequestTest`); J4 là kiểm tra hồi quy phía người dùng |
| Script dừng: "the app is signed in" | Lần trước kết thúc giữa chừng | Mở app, đăng xuất (hoặc bấm OK trên hộp thoại hết hạn) rồi chạy lại |
| Script dừng ở bước sao lưu ngôn ngữ: `touch: 'files/e2e-language-none': No such file or directory` (bản script cũ) | Đã `pm clear` (đăng xuất bằng cách xoá dữ liệu app), app chưa mở lần nào nên thư mục `files/` chưa có | Đã sửa: script nay chạy `mkdir -p files` trước khi sao lưu ngôn ngữ, nên chạy lại bình thường sau `pm clear`. Với bản script cũ: mở app một lần (`adb shell am start -n com.thanhdnv.saa/.MainActivity`), chờ vài giây, `am force-stop` rồi chạy lại |
| Test "View all Kudos" hỏng ở "no card added after 10" | Trang kế không về: lỗi phía tải trang hoặc vòng cuộn không kích hoạt tải thêm (đã bắt bằng M-A2 và M-A4) | Đọc `failures/` của lần chạy; đếm id thẻ là đếm các thẻ đã hiện khi cuộn từng thẻ, nên đừng đổi sang nhảy index xa (sẽ bỏ sót thẻ) |
| E3 hoặc J1 hỏng ngay sau lần bật rồi tắt máy bay: `The device did not come back online`, rồi mọi test đăng nhập hỏng `picker not opened`, V1 không thấy Login | Tín hiệu Wi-Fi yếu (đã đo -82 tới -87 dBm, dưới ngưỡng tự vào lại khoảng -80 dBm của 2.4 GHz) nên máy không nối lại sau khi tắt máy bay; `svc wifi disable/enable` không nối lại. Bước khôi phục của script chưa chờ mạng hồi phục sau J1 (việc còn mở) | Đưa máy gần router (RSSI ≥ -80 dBm) hoặc nối lại mạng trong Settings, kiểm `Supplicant state: COMPLETED`, rồi chạy lại cả bộ |
| `KudosE2ETest` (cuộn All Kudos) hỏng một lần: `IllegalStateException: No compose hierarchies found in the app` trong `AllKudosScreenDriver.scrollToCard` | Chưa rõ nguyên nhân (một trong bốn lần chạy đủ bộ; nghi Activity không ở trạng thái RESUMED lúc đó; Wi-Fi đang ở khoảng -81 dBm, chưa chứng minh là nguyên nhân) | Chạy lại để xem có tái diễn không; nếu có, lấy `failures/` và logcat ngay lần đó. Không che bằng retry (xem § 4) |
| Test gửi kudo: "Xem chi tiết" của thẻ mới không mở chi tiết (không có lỗi nào) | Toast "Đã gửi Kudos thành công!" nằm đúng trên nút đó (toast y 1273–1409, nút y 1319–1409): chạm vào toast | Chờ toast rời màn (`awaitToastGone`) rồi mới chạm thẻ |
| Test ghi: Back hệ thống không rời form, `Back` chỉ đóng bàn phím | Bàn phím chưa ẩn xong khi Back, nên Back chỉ đóng IME | Ẩn bàn phím rồi chờ bằng `waitUntil` trước khi Back (`hideKeyboard`) |
| Test ghi: "+ Image" không gắn được ảnh, Photo Picker không trả ảnh | Chế độ chọn nhiều cần Done; ô ảnh không có text trong cây | Chọn ô đầu lưới, bấm nhãn Done/Xong (`pickNewestPhoto`) |
| Dọn Storage: `delete from storage.objects` bị từ chối | Trigger `storage.protect_objects_delete` (câu lệnh) chặn xoá trực tiếp | Xoá qua Storage API trong script, rồi xoá hàng kudo (`write-kudo-e2e-cleanup.sql`) |

Bằng chứng TDD (mỗi test E2E đỏ dưới một đột biến rồi được trả lại, có kiểm shasum) nằm trong
`plans/261130-2228-login-screen/evidence/mutations/` (`mutation-log.md` và các file `M*.patch`, `D*.patch`).

Bằng chứng của phase 08 (Home, Profile, đăng xuất): `plans/261202-1026-home-screen/evidence/mutation-log.md`
(các đột biến M1–M9, mỗi dòng có lỗi thực tế và kết quả khôi phục) và `evidence/run-logs/` (log từng lần chạy).

Bằng chứng của All Kudos (E7 bước 4): `plans/261210-2113-view-all-kudos-screen/evidence/mutation-log.md`, với bốn đột biến
M-A1..M-A4 (mỗi cái một file `mutations/M-A*.patch`) và log trong `evidence/run-logs/`.
