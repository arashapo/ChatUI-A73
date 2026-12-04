# اتصال ChatUI به AlphaCode در Termux

ChatUI یک رابط بومی اندروید است. هنگام بازشدن برنامه، فرمان ثابت AlphaCode را از طریق API رسمی Termux RUN_COMMAND اجرا می‌کند و سپس به سرویس محلی AlphaCode وصل می‌شود.

- فایل اجرایی: `~/alphacode/alphacode`
- فرمان اجرا: `./alphacode gui --web`
- آدرس محلی: `http://127.0.0.1:19731`
- توکن WebSocket در هر اجرا از `GET /config` دریافت می‌شود و در مخزن ذخیره نمی‌شود.
- ارتباط از loopback گوشی خارج نمی‌شود.

پیش‌نیاز: مجوز `com.termux.permission.RUN_COMMAND` برای ChatUI و گزینه `allow-external-apps=true` در Termux.

این اتصال به وب‌سایت یا سرور اینترنتی متکی نیست؛ پل HTTP/WebSocket فقط سرویس داخلی AlphaCode روی همان گوشی است.
