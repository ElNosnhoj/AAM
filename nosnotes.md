
## rendering and stabil
| Feature | AAM 1 (Original) | AAM Lab 5 | Changed? |
|---|---|---|---|
| Surface rendering | Canvas + virtual display | Virtual display only | 🟢 Lab 2 |
| SurfaceFlinger crash mitigation | ❌ | ✅ | 🟢 Lab 2 |
| Surface cleanup | Basic | Improved | 🟢 Lab 2 |
| AndroidX lifecycle conflict handling | ❌ | ✅ | 🟢 Lab 2 |
| Shizuku launch handling | Original | Improved | 🟢 Lab 2 |
| Stale surface checks | Limited | Improved | 🟢 Lab 2 |
| Session retention timeout | 1.5 seconds | 10 minutes default | 🟢 Lab 3 |
| Switching to Maps and returning | Frequently restarts | Session retained | 🟢 Lab 3 |
| Configurable session timeout | ❌ | ✅ | 🟢 Lab 5 |
| Configurable activity reuse | ❌ | ✅ | 🟢 Lab 5 |



### surface rendering?
canvas is drawn on top. think blank screen and logo. virtual display is like second screen. it seemed like the transition from canvas to virtual caused crash via SurfaceFlinger.



## install
```powershell
adb install -r "C:\Users\johnson.le\Desktop\stuff\repos\AAS-Patcher\export\AAS-Patcher-0.2.apk"
```