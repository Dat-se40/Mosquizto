<p align="center">
  <img src="app/src/main/res/drawable/logo.png" alt="Mosquizto" width="128"/>
</p>

# Mosquizto

Ứng dụng Android học từ vựng / flashcard theo mô hình tương tự Quizlet. Người dùng có thể tạo bộ thẻ, học qua flashcard và mini-game, khám phá nội dung cộng đồng, kết nối với người dùng khác qua hệ thống follow, và nhận thông báo thời gian thực.

**Quy mô codebase:** ~124 file Java, 1 module `app`.

**Video demo tham khảo:** [Google Drive — Mosquizto demo](https://drive.google.com/drive/folders/1gLWMnU3PYVKcDHFislVJVRVxg4zmWMp7?usp=sharing)

---

## Thuật ngữ hiển thị

Trong **code và API**, dữ liệu chính vẫn dùng tên `collection` (và `CollectionApi`, `collectionId`, …) vì đó là tên entity từ backend.

Trên **giao diện người dùng**, app thống nhất dùng:

| Trong code / API | Hiển thị (EN) | Hiển thị (VI) |
|------------------|---------------|---------------|
| `collection` | study set | bộ thẻ |
| `term` | term | thẻ |

Lý do: từ *collection* dễ gây hiểu nhầm với “bộ sưu tập”; *study set / bộ thẻ* sát hơn với ngữ cảnh học flashcard. Tương tự, *term / thẻ* rõ ràng hơn *thuật ngữ* trong UI tiếng Việt.

---

## Tính năng chính

### Xác thực & tài khoản
- Đăng nhập, đăng ký, quên mật khẩu
- Lưu session (access token, refresh token, user) qua `SharedPreferences`
- Màn hình Welcome là launcher, điều hướng theo trạng thái đăng nhập
- Cài đặt tài khoản: username, email, dark mode, push notification, xóa tài khoản

### Học tập
- **Flashcard:** lật thẻ, vuốt trái/phải, shuffle, auto-play, đếm Known/Learning
- **Memory Game / Learn mode:** nhiều chế độ (`LEARN`, `TEST`, `ONLY_MCQ`, `ONLY_FB`, `ONLY_MATCH`)
  - Trắc nghiệm (MCQ)
  - Điền khuyết (Fill-in-the-blank)
  - Ghép cặp (Matching)
- Ghi nhận phiên học (`study-session`), gửi kết quả batch lên server qua `WorkManager` (`CompleteSessionWorker`) khi mất mạng / thoát app
- **Study streak:** thống kê chuỗi ngày học, phiên học (`AchievementActivity`)

### Quản lý nội dung
- Tạo / sửa / xóa bộ thẻ và từng thẻ (term/definition)
- Thư viện cá nhân, folder, starred items
- Bộ thẻ mở gần đây (**Recents**), Jump back in
- **Gợi ý (Recommendation):** dựa trên **lịch sử học / bộ thẻ mở gần đây** — backend phân tích hoạt động recent để đề xuất study set phù hợp (`GET recommendation/collections`)

### Khám phá & cộng đồng
- Tìm kiếm bộ thẻ (theo từ khóa, tác giả, phân trang)
- Chia sẻ bộ thẻ, chấp nhận/từ chối lời mời
- Báo cáo nội dung vi phạm, xử lý report (owner)

### Mạng người dùng (User Network)

Tính năng xã hội giúp người dùng khám phá tác giả và theo dõi hoạt động học tập của nhau.

| Tính năng | Mô tả |
|-----------|--------|
| **Tìm kiếm người dùng** | Tab *Users* trong `SearchFragment`, gọi `GET user/search` với debounce |
| **Hồ sơ cá nhân** | `ProfilePage` — xem thông tin, số followers/following, streak |
| **Hồ sơ người khác** | `OtherUserProfileActivity` — xem profile, danh sách bộ thẻ công khai |
| **Follow / Unfollow** | Nút Follow trên hồ sơ người khác, optimistic UI + rollback khi API lỗi |
| **Danh sách Follow** | `FollowListActivity` — tab *Following* / *Followers*, phân trang |
| **Bộ thẻ của người khác** | `OtherUserCollectionsFragment` — xem và mở study set từ profile |
| **Báo cáo người dùng** | Bottom sheet: báo cáo vi phạm |
| **Điều hướng xã hội** | Từ kết quả tìm kiếm, study set detail (tác giả) → hồ sơ người dùng |

Luồng follow điển hình:

```
Search (Users) → OtherUserProfileActivity → Follow/Unfollow
ProfilePage → FollowListActivity → OtherUserProfileActivity / ProfilePage
StudySetDetail → OtherUserProfileActivity (tác giả)
```

### Thông báo real-time
- WebSocket STOMP qua `WebSocketManager`
- Topic: `/user/queue/invitation`, `/user/queue/report`
- Badge số thông báo, push notification hệ thống (có thể bật/tắt trong Settings)
- Màn `NotificationActivity` — lời mời, báo cáo bộ thẻ, follow, báo cáo người dùng

### UX & cài đặt
- Dark mode (`ThemeManager`)
- Đa ngôn ngữ: `values/` (EN) và `values-vi/` (VI)
- Bottom navigation: Home, Search, Create, Library, Profile
- About dialogs trong **Settings → Policy**: Privacy Policy, Terms of Service, Open Source Licenses, Help Center

---

## Kiến trúc & stack kỹ thuật

### Stack

| Thành phần | Công nghệ |
|------------|-----------|
| Ngôn ngữ | Java |
| UI | XML Layout + ViewBinding, Material Components |
| DI | Dagger Hilt (KSP) |
| Networking | Retrofit 2.9 + OkHttp + Gson |
| Real-time | STOMP over WebSocket (`StompProtocolAndroid`) |
| Async UI state | LiveData + ViewModel |
| Background work | WorkManager + HiltWorker |
| Event bus | GreenRobot EventBus |
| Image | Glide, CircleImageView |
| Build | Gradle Wrapper 9.2.1, AGP 9.0.1, `compileSdk 36`, Build Tools 36.0.0, `minSdk 27`, `targetSdk 34` |
| Java | Gradle daemon JDK 21 (`gradle-daemon-jvm.properties`); Java/Kotlin toolchain và bytecode 17 |

> AGP 9 dùng **built-in Kotlin** — không cần plugin `org.jetbrains.kotlin.android` riêng. Compose Compiler plugin được khai báo; UI chính vẫn dùng XML.

### Kiến trúc tổng thể

```
┌─────────────────────────────────────────────────────────┐
│  Activities / Fragments / Dialogs / Adapters (UI)      │
├─────────────────────────────────────────────────────────┤
│  ViewModels (Home, Search, Login, Notification, …)    │
├─────────────────────────────────────────────────────────┤
│  Services: SessionManager, AuthInterceptor, Workers     │
│  Network: WebSocketManager, Retrofit API interfaces     │
├─────────────────────────────────────────────────────────┤
│  DTO (request/response) · Models · Util                 │
└─────────────────────────────────────────────────────────┘
         │ REST (Bearer JWT)          │ STOMP + Bearer
         ▼                            ▼
              Backend (Spring Boot — port 8080)
```

### Luồng dữ liệu điển hình

1. **API call:** Activity/Fragment → ViewModel → Retrofit `*Api` → `AuthInterceptor` gắn `Authorization: Bearer <token>` → Gson parse `ApiResponse<T>`
2. **Session:** `SessionManager` (Singleton, Hilt) đọc/ghi `SharedPreferences`
3. **Học tập:** `MemoryGameActivity` start session → thu thập `StudySessionDetailRequest` → `CompleteSessionWorker` retry khi lỗi mạng/5xx
4. **Follow:** `OtherUserProfileActivity` → `UserApi.followUser` / `unfollowUser` → cập nhật UI optimistic
5. **Notification:** Login/Main → `MainViewModel.connectStomp()` → `WebSocketManager` → LiveData badge; push notification tuân theo cài đặt `pushNotificationsEnabled`
6. **Gợi ý:** `HomeViewModel` gọi `recommendCollection` — backend dựa trên lịch sử recent để trả về danh sách study set đề xuất trên Home

### Cấu trúc package

```
com.example.mosquizto/
├── Activities/      # Màn hình full-screen (Profile, FollowList, OtherUserProfile, …)
├── Fragments/       # Home, Search, Library, OtherUserCollections, Settings
├── ViewModels/      # Logic + LiveData
├── Network/
│   ├── itf/         # UserApi, CollectionApi, StudyApi, FolderApi
│   └── WebSocketManager.java
├── Modules/         # Hilt NetworkModule
├── Services/        # SessionManager, AuthInterceptor, CompleteSessionWorker
├── Dto/             # request/response
├── Models/          # Domain model UI
├── Adapters/        # RecyclerView
├── Dialogs/         # Bottom sheet, dialog
├── Util/            # Enum, ThemeManager, AboutDialogHelper
└── Event/           # EventBus events
```

### API Backend (REST)

Base URL mặc định (emulator): `http://10.0.2.2:8080/`

| Nhóm | Endpoint ví dụ |
|------|----------------|
| Auth | `auth/login`, `auth/register`, `auth/forgot-password`, `auth/logout` |
| User | `user/profile`, `user/profile/{username}`, `user/search`, `user/streak` |
| Follow | `user/follow/{username}`, `user/followers`, `user/following` |
| Collection | CRUD, search, recent, recommend, share, report |
| Study | `study-session/start`, `complete-batch`, jump-back-in |
| Folder | quản lý folder |

WebSocket debug mặc định: `ws://10.0.2.2:8080/ws-connection` (STOMP, topic `/user/queue/notifications`). REST và WebSocket đều lấy từ `BuildConfig`, không phụ thuộc ngôn ngữ giao diện.

**Backend repository (Docker):** [hcyk268/mosquizto-backend-api](https://github.com/hcyk268/mosquizto-backend-api/)

---

## Chạy local và cấu hình kết nối

### Yêu cầu

- Android Studio hỗ trợ AGP 9.0.1, hoặc Android SDK command-line tools.
- JDK 21 để chạy Gradle và JDK 17 cho toolchain biên dịch. Gradle có thể tự tải JDK nếu có mạng; CI cài sẵn cả hai.
- Android SDK Platform 36, Build Tools 36.0.0 và platform-tools. Đặt `sdk.dir` trong `local.properties` (không commit), hoặc `ANDROID_HOME` trỏ tới SDK.
- Backend truy cập được từ emulator/thiết bị. Backend local thường dùng port **8080**.

Tương thích AGP tham khảo [Android Developers](https://developer.android.com/build/releases/agp-9-0-0-release-notes).

### Backend

1. Clone và chạy backend theo hướng dẫn trong [mosquizto-backend-api](https://github.com/hcyk268/mosquizto-backend-api/) (Docker).
2. Đảm bảo API lắng nghe port **8080**.

### Chạy app Android

1. Clone repository này và mở bằng Android Studio
2. Sync Gradle → Run `app`

### Endpoint được truyền lúc build

| Variant | Gradle property (`-P...`) | Biến môi trường | Mặc định |
|---------|--------------------------|-----------------|----------|
| debug REST | `debugApiUrl` | `DEBUG_API_URL` | `http://10.0.2.2:8080/` |
| debug WebSocket | `debugWsUrl` | `DEBUG_WS_URL` | `ws://10.0.2.2:8080/ws-connection` |
| release REST | `releaseApiUrl` | `RELEASE_API_URL` | Không có, bắt buộc cung cấp HTTPS |
| release WebSocket | `releaseWsUrl` | `RELEASE_WS_URL` | Không có, bắt buộc cung cấp WSS |

Property `-P` ưu tiên hơn biến môi trường. Có thể đặt property trong `~/.gradle/gradle.properties` cho Android Studio. REST URL phải kết thúc bằng `/`; WebSocket URL là URL đầy đủ gồm đường dẫn handshake mà backend cung cấp. Không gắn token, mật khẩu, query hoặc fragment vào endpoint. Debug cho phép HTTP/WS; release tắt cleartext và yêu cầu HTTPS/WSS.

`10.0.2.2` chỉ dành cho Android Emulator truy cập máy host. Với thiết bị thật, truyền địa chỉ dev mà thiết bị truy cập được. Không sửa URL trong Java hoặc tài nguyên ngôn ngữ.

**Ví dụ endpoint release:** REST `https://your-domain.example/`, WebSocket `wss://your-domain.example/ws-connection`. Thay hostname mẫu bằng domain của bạn và truyền URL qua GitHub Actions Variables hoặc biến môi trường. Backend cần có TLS được thiết bị tin cậy và proxy hỗ trợ WebSocket. App không hard-code hostname triển khai.

Nhóm vẫn cần thống nhất với Huy việc dùng hostname cố định này và cấu hình proxy khi chuyển sang hạ tầng khác.

Endpoint truyền lúc build **nằm trong APK và có thể đọc được**. Đổi IP sau cùng hostname qua DNS có thể không cần build lại nếu giao thức, đường dẫn và chứng chỉ vẫn tương thích. Đổi URL sau khi cài cần cơ chế cấu hình lúc chạy; app hiện chưa có cơ chế này. Android không đọc Kubernetes ConfigMap.

### Build

```bash
bash ./gradlew --no-daemon :app:lintDebug :app:testDebugUnitTest :app:assembleDebug
```

PowerShell/Windows dùng `./gradlew.bat` thay `bash ./gradlew`. Wrapper được lưu với mode 644 nên các lệnh Linux dùng `bash` để không phụ thuộc executable bit.

Truyền endpoint dev qua các biến ở bảng trên hoặc:

```bash
# Hai biến này do người chạy đặt theo backend thực tế.
bash ./gradlew :app:assembleDebug "-PdebugApiUrl=$DEBUG_API_URL" "-PdebugWsUrl=$DEBUG_WS_URL"
```

APK debug: `app/build/outputs/apk/debug/app-debug.apk`. Báo cáo Lint: `app/build/reports/lint-results-debug.html`; unit test: `app/build/reports/tests/testDebugUnitTest/`.

## CI/CD Android cơ bản

**Đề xuất cần thống nhất với Huy:** frontend dùng GitHub Actions riêng trong repo này. Backend tiếp tục Jenkins → Docker registry → GitOps → Argo CD → EKS. Giai đoạn đầu phân phối APK bằng GitHub Releases; S3 là mở rộng sau. Không có bước Google Play hoặc thay đổi AWS.

### CI cho pull request và master

[Android CI](.github/workflows/android-ci.yml) chạy khi mở/cập nhật/mở lại PR vào `master`, và khi push vào `master` (nhánh tích hợp/default được xác nhận khi khảo sát repo).

1. Cài JDK 17/21, Android SDK; kiểm tra Gradle Wrapper qua `setup-gradle`.
2. Chạy `lintDebug`, `testDebugUnitTest`, `assembleDebug`; lỗi ở bước nào thì job thất bại.
3. Lưu báo cáo kể cả khi kiểm tra lỗi; lưu APK khi build thành công. Vào **Actions → Android CI → run → Artifacts** để tải `android-ci-reports` hoặc `mosquizto-debug` (giữ 14 ngày).

CI chỉ có `contents: read`, không dùng signing secrets hoặc quyền tạo Release. Có thể cấu hình **repository Variables** `DEBUG_API_URL`, `DEBUG_WS_URL` cho APK demo debug; bỏ trống sẽ dùng emulator. CI không cần backend đang chạy vì chưa chạy kiểm thử tích hợp. Nên đặt job `check` làm required check cho `master` sau khi workflow đã chạy thành công lần đầu.

**Giới hạn test hiện có:** `ExampleUnitTest` chỉ kiểm tra `2 + 2 = 4`; `ExampleInstrumentedTest` chỉ kiểm tra tên package. CI chạy unit test hiện có nhưng kết quả xanh không chứng minh đăng nhập, API, WebSocket hoặc các luồng app hoạt động. Workflow cơ bản chưa chạy emulator/instrumentation; cần bổ sung test chức năng riêng sau này, không tắt Lint để làm pipeline xanh.

### Chuẩn bị release một lần

Vào **Settings → Secrets and variables → Actions**:

| Loại | Tên | Nội dung |
|------|-----|----------|
| Variable | `RELEASE_API_URL` | REST HTTPS base URL chính thức, kết thúc bằng `/` |
| Variable | `RELEASE_WS_URL` | URL WSS đầy đủ, gồm đường dẫn handshake chính thức |
| Secret | `ANDROID_KEYSTORE_BASE64` | Nội dung keystore mã hóa Base64 một dòng |
| Secret | `ANDROID_KEYSTORE_PASSWORD` | Mật khẩu keystore |
| Secret | `ANDROID_KEY_ALIAS` | Alias khóa ký |
| Secret | `ANDROID_KEY_PASSWORD` | Mật khẩu khóa |

`GITHUB_TOKEN` do Actions cấp tự động; không cần PAT. Chỉ job `publish` có `contents: write`. Nếu chính sách repo/organization giới hạn token hoặc Actions, quản trị viên cần cho phép workflow phát hành và các action được dùng.

Nhóm phải giữ cùng keystore cho các lần cập nhật, lưu bản sao an toàn và hạn chế người được tạo tag release. Nếu đã phân phối APK ký trước đây, dùng lại khóa đó. Nếu chưa có khóa, người phụ trách tạo bằng JDK (nhập mật khẩu khi được hỏi):

```bash
keytool -genkeypair -v -keystore mosquizto-release.jks -storetype JKS -alias mosquizto -keyalg RSA -keysize 3072 -validity 10000
# Bash: ghi Base64 vào file local, không in keystore ra log.
base64 < mosquizto-release.jks | tr -d '\n\r' > mosquizto-release.keystore.base64
```

PowerShell có thể mã hóa bằng `[IO.File]::WriteAllText('mosquizto-release.keystore.base64', [Convert]::ToBase64String([IO.File]::ReadAllBytes('mosquizto-release.jks')))`. Đưa nội dung file vào secret qua giao diện GitHub; không commit keystore, mật khẩu hoặc file Base64. `.gitignore` đã chặn các tên/đuôi phổ biến; Base64 chỉ là mã hóa biểu diễn, không phải mã hóa bảo mật.

### Quy ước phiên bản và tạo tag

- Chỉ nhận tag stable `vMAJOR.MINOR.PATCH`, ví dụ `v1.0.0`; không nhận hậu tố beta hoặc số có zero đầu.
- `versionName = MAJOR.MINOR.PATCH` lấy từ tag qua `APP_VERSION`; local mặc định `1.0.0`, có thể đổi bằng `-PappVersion=1.0.1` hoặc `APP_VERSION`.
- `versionCode = MAJOR * 1_000_000 + MINOR * 1_000 + PATCH`. Ví dụ `1.0.0 → 1000000`, `1.0.1 → 1000001`. Major tối đa 2099, minor/patch tối đa 999, code phải lớn hơn 0. Mỗi bản cập nhật phải dùng phiên bản lớn hơn bản đã cài/phân phối.
- Chỉ tag commit đã tích hợp vào `master`; workflow kiểm tra quan hệ ancestor. Không sửa hoặc tái sử dụng tag đã phát hành. Để local hiển thị đúng phiên bản tiếp theo, truyền `APP_VERSION` hoặc sửa giá trị local mặc định cùng PR.

Sau khi merge thay đổi và CI trên `master` thành công:

```bash
git switch master
git pull --ff-only origin master
git tag -a v1.0.0 -m "Mosquizto 1.0.0"
git push origin v1.0.0
```

[Android Release](.github/workflows/android-release.yml) kiểm tra tag/endpoint → Lint và unit test cả debug/release → giải mã keystore vào thư mục tạm và build release đã ký → `apksigner verify` → kiểm tra version APK → tạo checksum SHA-256 → upload artifact. Job `publish` chỉ chạy nếu job build hoàn tất thành công, kiểm tra checksum rồi tạo GitHub Release dạng draft, upload APK/checksum và chuyển sang published. Cách xác minh chữ ký theo [Android apksigner](https://developer.android.com/tools/apksigner).

Thiếu endpoint/secret hoặc kiểm tra lỗi sẽ chặn phát hành. Keystore được xóa sau bước ký và khi kết thúc job; không upload hoặc cache trạng thái build release. Nếu upload Release lỗi giữa chừng, draft có thể còn lại: kiểm tra/xóa draft lỗi trước khi re-run; không ghi đè Release đã published.

Build release local dùng `RELEASE_API_URL`, `RELEASE_WS_URL`, `APP_VERSION` cùng bốn biến môi trường `ANDROID_KEYSTORE_PATH` (đường dẫn tuyệt đối), `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`:

```bash
bash ./gradlew --no-daemon --no-configuration-cache :app:lintRelease :app:testReleaseUnitTest :app:assembleRelease
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

Không truyền mật khẩu bằng `-P` hoặc ghi vào lịch sử lệnh. Nếu chỉ có endpoint và không có biến ký, Gradle có thể build APK release **unsigned** phục vụ kiểm tra local; APK này chưa dùng để cài/demo. Workflow phát hành bắt buộc đủ secrets và xác minh chữ ký.

### Tải, cài và kiểm tra trên thiết bị

1. Mở [GitHub Releases](https://github.com/Dat-se40/Mosquizto/releases), chọn phiên bản, tải `Mosquizto-vX.Y.Z.apk` và `.apk.sha256` trong **Assets**.
2. Kiểm tra `sha256sum --check Mosquizto-vX.Y.Z.apk.sha256` khi hai file ở cùng thư mục. PowerShell dùng `Get-FileHash .\Mosquizto-vX.Y.Z.apk -Algorithm SHA256` và so với checksum.
3. Cài trên Android 8.1/API 27 trở lên: mở APK và cấp quyền cài từ nguồn tải, hoặc `adb install -r Mosquizto-vX.Y.Z.apk`. Cập nhật cần cùng application ID, cùng khóa ký và versionCode tăng. APK debug và release cùng application ID nhưng khác khóa; nếu đang cài debug phải gỡ bản đó trước (mất dữ liệu local).
4. Mở app, kiểm tra không crash; đăng nhập bằng tài khoản thử nghiệm; mở danh sách bộ thẻ và một bộ thẻ để xác nhận REST có dữ liệu từ backend đúng môi trường.
5. Sau đăng nhập, kiểm tra WebSocket STOMP mở kết nối (`adb logcat -s STOMP` có `Connected`); dùng tài khoản thứ hai tạo sự kiện thông báo và xác nhận badge/danh sách cập nhật. Chỉ log `Connected` chưa chứng minh nhận được sự kiện.
6. Kiểm tra lại với ngôn ngữ VI/EN và mạng dự kiến dùng demo. Ghi nhận tag, commit, model/API thiết bị, endpoint/môi trường, fingerprint chứng chỉ, kết quả từng bước và lỗi; không lưu token/mật khẩu vào báo cáo.

### Trạng thái xác minh khi bàn giao

- Đã khảo sát: working tree ban đầu sạch, default/integration branch `master`; có Wrapper 9.2.1 + checksum, AGP 9.0.1; chưa có workflow/signing trước thay đổi này. Đã rà lại cả hai REST client và WebSocket thay vì dựa vào README cũ.
- Đã chạy thành công local: Gradle Wrapper `--version`; kiểm tra cú pháp YAML/Bash/Python nhúng của hai workflow; `:app:lintDebug :app:testDebugUnitTest :app:assembleDebug`. Lint có **0 lỗi, 564 warnings, 2 hints**; unit test có **1 test mẫu, 0 failures/errors**. APK debug được tạo tại `app/build/outputs/apk/debug/app-debug.apk` (~26 MiB). Cảnh báo Lint vẫn cần được xử lý dần; không có baseline hay cấu hình bỏ qua lỗi mới.
- Đã xác minh cấu hình release: thiếu endpoint làm `validateReleaseConfig` thất bại; với URL kiểm tra thuộc miền `.invalid` (không phải endpoint triển khai), Gradle tạo đúng `BuildConfig`/manifest release, nhận `appVersion=1.2.3 → versionCode=1002003` và `usesCleartextTraffic=false`. Chỉ kiểm tra cấu hình/manifest, chưa build/ký APK release hay kết nối backend.
- Đã kiểm tra HTTPS/TLS, WSS Upgrade và thử gia hạn chứng chỉ trong môi trường demo. Tài liệu dùng địa chỉ mẫu; khi triển khai cần cấu hình và kiểm tra lại với domain của bạn. Chưa xác nhận signing secrets và chưa phát hành APK release thật.
- Chưa kiểm chứng mở app/đăng nhập/REST/WebSocket trên thiết bị: danh sách `adb devices -l` hiện trống. Checklist trên phải được nhóm thực hiện với backend và tài khoản thử nghiệm trước buổi demo.

Không coi các bước cấu hình này là bằng chứng đã có APK release phát hành thành công.

---

## Sơ đồ luồng người dùng

```mermaid
flowchart TD
    A[WelcomeActivity] -->|Chưa đăng nhập| B[Login / Register]
    A -->|Đã đăng nhập| C[MainActivity]
    B --> C
    C --> D[HomeFragment]
    C --> E[SearchFragment]
    C --> F[LibraryFragment]
    C --> G[ProfilePage]
    E -->|Tab Users| H[OtherUserProfileActivity]
    H --> I[Follow / Unfollow]
    H --> J[OtherUserCollectionsFragment]
    G --> K[FollowListActivity]
    K --> H
    G --> L[SettingsFragment]
    D --> M[StudySetDetailActivity]
    M --> N[FlashcardActivity]
    M --> O[MemoryGameActivity]
    M -->|Tác giả| H
    O --> P[CompleteSessionWorker]
    C --> Q[WebSocketManager STOMP]
    Q --> R[Badge + Push Notification]
```

---

## License & chính sách

Nội dung pháp lý và license được nhúng trong app, xem tại **Settings → Policy** (`SettingsFragment`):

- **Privacy Policy** — `AboutDialogHelper.showPrivacyPolicy()`
- **Terms of Service** — `AboutDialogHelper.showTermsOfService()`
- **Open Source Licenses** — danh sách thư viện bên thứ ba (Dagger Hilt, Retrofit, OkHttp, Glide, …) và license Apache 2.0 / tương đương — `AboutDialogHelper.showOpenSourceLicenses()`
- **Help Center** — `AboutDialogHelper.showSupportCenter()`

Nguồn chuỗi: `app/src/main/res/values/strings.xml` (`about_privacy_policy_*`, `about_terms_*`, `about_oss_*`).

---

## Repository

- **Android app:** [Dat-se40/Mosquizto](https://github.com/Dat-se40/Mosquizto)
- **Backend API (Docker):** [hcyk268/mosquizto-backend-api](https://github.com/hcyk268/mosquizto-backend-api/)
- **Video demo:** [Google Drive](https://drive.google.com/drive/folders/1gLWMnU3PYVKcDHFislVJVRVxg4zmWMp7?usp=sharing)
