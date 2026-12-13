# Tomato Detector (AlexNet) - Android
Buka folder ini di Android Studio (Koala+), tunggu Gradle sync, lalu Build > Build APK(s).
APK debug ada di app/build/outputs/apk/debug/. Atau via terminal: ./gradlew assembleDebug  (jalankan `gradle wrapper` dulu jika gradlew belum ada).
Model: app/src/main/assets/alexnet_tomato.ptl (input 1x3x224x224, output 10 logit kelas + 4 bbox x1,y1,x2,y2 ternormalisasi).
