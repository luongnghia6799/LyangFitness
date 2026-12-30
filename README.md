# LyangFitness

Ứng dụng fitness cá nhân native trên Android (**Kotlin + Jetpack Compose + SQLite**), tích hợp **684 bài tập 3D** offline từ [cihataykas/talktofit-3d-exercises](https://github.com/cihataykas/talktofit-3d-exercises).

## Tính năng

- **Thư viện 684 bài tập 3D offline**: Tìm kiếm, lọc theo nhóm cơ (Ngực, Lưng & Xô, Chân & Mông, Vai, Tay, Bụng & Core), xoay mô hình 3D 360°, chuyển đổi body Nam/Nữ, highlight từng nhóm cơ, chỉnh tốc độ `0.5× / 1×`, kéo frame timeline và so sánh **form sai vs form đúng**.
- **Lịch tập (Routine)**: Tích hợp sẵn 3 lịch mẫu (Push / Pull / Legs), tự tạo/sửa/xoá lịch tập, đặt số set, rep và thời gian nghỉ cho từng bài.
- **Chế độ đang tập (Active Workout)**: Đồng hồ thời gian buổi tập, tự gợi ý mức tạ từ buổi gần nhất, tick hoàn thành set tự bật **đồng hồ nghỉ giữa hiệp** (`-15s`, `+15s`, `60s/90s/120s/180s`), và xem nhanh mô hình 3D ngay trong lúc tập.
- **Lịch sử & Tiến độ (PR)**: Lưu toàn bộ buổi tập, tổng khối lượng (volume), kỷ lục cá nhân (PR & 1RM ước tính) và biểu đồ tiến bộ theo từng bài.
- **Chỉ số cơ thể**: Theo dõi cân nặng, tự tính BMI, % mỡ, số đo ngực/eo/tay và biểu đồ xu hướng cân nặng.
- **Giao diện Tiếng Việt & Sáng/Tối tự động** theo cài đặt hệ thống Android.

## Yêu cầu

- **Android Studio** bản mới nhất (hỗ trợ Gradle 9 / AGP 9 / Android SDK 36).
- Thiết bị Android hoặc Emulator chạy **Android 12 (API 31) trở lên** có hỗ trợ OpenGL ES 3.

## Cách cài & chạy trên Android Studio

### 1. Đồng bộ bộ dữ liệu 684 bài tập 3D (~200–300 MB)

Thư mục `app/src/main/assets/data/` được đặt trong `.gitignore` để repo nhẹ. Trước khi bấm Run, chạy 1 trong 2 lệnh sau tại thư mục gốc của dự án:

- **macOS / Linux:**
  ```bash
  ./scripts/sync-exercise-data.sh
  ```
- **Windows (PowerShell):**
  ```powershell
  .\scripts\sync-exercise-data.ps1
  ```

### 2. Mở trong Android Studio & Run

1. Mở thư mục `LyangFitness` trong Android Studio.
2. Đợi Gradle Sync hoàn tất.
3. Cắm điện thoại Android (đã bật **USB Debugging** trong Developer Options) hoặc chọn Emulator Android 12+ và bấm **Run ▶**.

> **Mẹo:** Chạy trực tiếp trên điện thoại thật qua cáp USB sẽ mượt hơn Emulator rất nhiều khi render mô hình 3D OpenGL ES.

## Bản quyền dữ liệu 3D

- Player 3D (`app/libs/exercise-player.aar`) và dữ liệu bài tập từ [cihataykas/talktofit-3d-exercises](https://github.com/cihataykas/talktofit-3d-exercises) (MIT License).
- Mô hình máy tập (`data/equipment/gym-*`) từ [devteamdrew/gym3d](https://github.com/devteamdrew/gym3d) (MIT License).
