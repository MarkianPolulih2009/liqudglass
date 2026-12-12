# Liquid Glass Launcher

## Збірка на ноутбуці
1. Встанови Android Studio (Koala або новіша) — https://developer.android.com/studio
2. File → Open → вибери цю папку. Дочекайся Gradle Sync (потрібен інтернет, ~5–10 хв перший раз).
3. Build → Build Bundle(s) / APK(s) → Build APK(s).
4. APK: app/build/outputs/apk/debug/app-debug.apk (вже підписаний debug-ключем).
5. Перекинь на телефон, встанови (дозволь «невідомі джерела»).
6. Натисни «Додому» → обери Liquid Glass → «Завжди».

Через термінал (якщо є Gradle 8.7+ і JDK 17): gradle assembleDebug
