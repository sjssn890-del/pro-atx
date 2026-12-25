# سيرفر Webhook لبوت Telegram Business المشترك (`@foxgen_pro_2027_bot`)

يستقبل هذا السيرفر تحديثات تلجرام على مدار الساعة (24/7):
- `/start CODE`: يربط حساب تلجرام بلوحة تحكم صاحب المتجر ويرد: `✅ انربط حسابك بلوحة التحكم`
- `business_connection`: يحفظ `business_connection_id` بحساب المتجر المطابق
- `business_message`: يبحث عن المتجر بواسطة `business_connection_id` ويرد من معلومات وذاكرة ذلك المتجر فقط

## متغيرات البيئة المطلوبة (لا تضع الأسرار داخل الكود)
- `TELEGRAM_BOT_TOKEN`: توكن `@foxgen_pro_2027_bot` من `@BotFather`
- `TELEGRAM_BOT_USERNAME`: `foxgen_pro_2027_bot`
- `TELEGRAM_WEBHOOK_SECRET`: سلسلة عشوائية سرية للتحقق من طلبات تلجرام
- `GEMINI_API_KEY`: مفتاح Gemini لتوليد الردود
- `FIRESTORE_DATABASE_ID`: `ai-studio-android-foxgenre-c7b2b8f8-fce4-44cb-8a9c-96b70db2e840`
- `GOOGLE_APPLICATION_CREDENTIALS`: مسار مفتاح Firebase Admin SDK (أو صلاحيات Cloud Run التلقائية)

## تفعيل الـ Webhook في تلجرام
```bash
curl -X POST "https://api.telegram.org/bot$TELEGRAM_BOT_TOKEN/setWebhook" \
  -H "Content-Type: application/json" \
  -d '{
    "url": "https://YOUR_DOMAIN/telegram/webhook",
    "secret_token": "'"$TELEGRAM_WEBHOOK_SECRET"'",
    "allowed_updates": ["message", "business_connection", "business_message"]
  }'
```
