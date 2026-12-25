import express from "express";
import admin from "firebase-admin";
import { getFirestore } from "firebase-admin/firestore";
import { GoogleGenAI } from "@google/genai";

const PORT = Number(process.env.PORT || 8080);
const BOT_TOKEN = process.env.TELEGRAM_BOT_TOKEN || "";
const BOT_USERNAME = process.env.TELEGRAM_BOT_USERNAME || "foxgen_pro_2027_bot";
const WEBHOOK_SECRET = process.env.TELEGRAM_WEBHOOK_SECRET || "";
const FIRESTORE_DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-foxgenre-c7b2b8f8-fce4-44cb-8a9c-96b70db2e840";
const GEMINI_API_KEY = process.env.GEMINI_API_KEY || "";

if (!BOT_TOKEN) {
  console.error("Missing TELEGRAM_BOT_TOKEN env var");
  process.exit(1);
}

admin.initializeApp();
const db = getFirestore(FIRESTORE_DATABASE_ID);
const ai = GEMINI_API_KEY ? new GoogleGenAI({ apiKey: GEMINI_API_KEY }) : null;

const app = express();
app.use(express.json({ limit: "1mb" }));

async function sendTelegramMessage(chatId, text, businessConnectionId) {
  const payload = { chat_id: chatId, text };
  if (businessConnectionId) {
    payload.business_connection_id = businessConnectionId;
  }
  const resp = await fetch(`https://api.telegram.org/bot${BOT_TOKEN}/sendMessage`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  if (!resp.ok) {
    const errText = await resp.text();
    console.error("sendMessage failed:", resp.status, errText);
  }
}

async function generateStoreReply(store, knowledgeItems, customerText) {
  const dialectHints = {
    levantine: "باللهجة الشامية المهذبة واللطيفة",
    gulf: "باللهجة الخليجية الودودة والمهذبة",
    egyptian: "باللهجة المصرية اللطيفة والمهذبة",
    iraqi: "باللهجة العراقية المهذبة والترحيبية",
    general_arabic: "بلهجة عربية عامية بيضاء مفهومة للجميع",
  };
  const dialect = dialectHints[store.dialect] || dialectHints.levantine;
  const kbText = knowledgeItems
    .slice(0, 15)
    .map((k) => `- ${k.title}: ${k.content}`)
    .join("\n");

  const systemPrompt = `أنت موظف خدمة عملاء ذكي لمتجر «${store.storeName || "المتجر"}».
رد ${dialect}، بشكل قصير ومباشر ومهذب.
اعتمد فقط على معلومات هذا المتجر ولا تخترع أي سعر أو عرض غير موجود:
- الخدمات والأسعار: ${store.servicesAndPrices || "غير محددة"}
- طرق الدفع: ${store.paymentMethods || "غير محددة"}
- أوقات العمل: ${store.workingHours || "غير محددة"}
- التوصيل: ${store.deliveryMethod || "غير محددة"}
- تعليمات وقواعد البوت: ${store.botRulesAndNotes || "لا توجد"}
${kbText ? `- معلومات إضافية من ذاكرة المتجر:\n${kbText}` : ""}
إذا طلب الزبون موظفاً بشرياً أو كان السؤال خارج معلومات المتجر، اعتذر بلطف وأخبره أن صاحب المتجر سيتابع معه قريباً.`;

  if (!ai) {
    return "أهلاً فيك! وصلتنا رسالتك، ورح يرد عليك صاحب المتجر بأقرب وقت.";
  }

  const response = await ai.models.generateContent({
    model: "gemini-2.5-flash",
    contents: customerText,
    config: {
      systemInstruction: systemPrompt,
      temperature: 0.4,
    },
  });
  return (response.text || "").trim() || "أهلاً فيك! وصلتنا رسالتك ورح نرد عليك قريباً.";
}

app.get("/health", (_req, res) => {
  res.json({ ok: true, bot: `@${BOT_USERNAME}` });
});

app.post("/telegram/webhook", async (req, res) => {
  if (WEBHOOK_SECRET) {
    const incomingSecret = req.get("X-Telegram-Bot-Api-Secret-Token") || "";
    if (incomingSecret !== WEBHOOK_SECRET) {
      return res.status(401).json({ error: "Invalid webhook secret" });
    }
  }

  // Acknowledge Telegram promptly
  res.status(200).json({ ok: true });

  const update = req.body || {};
  try {
    // 1) Linking via /start CODE
    const message = update.message;
    if (message && typeof message.text === "string") {
      const text = message.text.trim();
      const chatId = message.chat?.id;
      const from = message.from || {};
      if (text.startsWith("/start") && chatId) {
        const parts = text.split(/\s+/);
        const code = (parts[1] || "").trim().toUpperCase();
        if (!code) {
          await sendTelegramMessage(
            chatId,
            "أهلاً بك في FOXGEN Reply! لربط حسابك اضغط زر «اربط حسابي بتلجرام» داخل التطبيق."
          );
          return;
        }
        const snap = await db
          .collection("stores")
          .where("businessLinkCode", "==", code)
          .limit(1)
          .get();

        if (snap.empty) {
          await sendTelegramMessage(
            chatId,
            "⚠️ كود الربط غير صالح أو منتهي. اضغط «اربط حسابي بتلجرام» داخل التطبيق وحاول مجدداً."
          );
          return;
        }

        const doc = snap.docs[0];
        await doc.ref.update({
          telegramLinkType: "business",
          telegramConnected: true,
          telegramBotActive: true,
          businessLinked: true,
          businessTelegramUserId: from.id || chatId,
          businessTelegramUsername: (from.username || "").replace(/^@/, ""),
          businessLinkedAtMs: Date.now(),
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        });

        await sendTelegramMessage(
          chatId,
          `✅ انربط حسابك بلوحة التحكم\n\nلإتمام الربط:\n1) الإعدادات\n2) Telegram Business\n3) Chatbots\n4) اكتب @${BOT_USERNAME}\n5) فعّل «الرد على الرسائل» واختر المحادثات`
        );
        return;
      }
    }

    // 2) Telegram Business connection created/updated/disabled
    const bc = update.business_connection;
    if (bc && bc.id && bc.user?.id) {
      const snap = await db
        .collection("stores")
        .where("businessTelegramUserId", "==", bc.user.id)
        .limit(1)
        .get();

      if (!snap.empty) {
        const enabled = Boolean(bc.is_enabled && bc.can_reply);
        const doc = snap.docs[0];
        await doc.ref.update({
          telegramLinkType: "business",
          telegramConnected: enabled,
          telegramBotActive: enabled,
          businessLinked: enabled,
          businessConnectionId: enabled ? bc.id : "",
          businessTelegramUsername: (bc.user.username || "").replace(/^@/, ""),
          businessLinkedAtMs: enabled ? Date.now() : 0,
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        });
        if (enabled && bc.user_chat_id) {
          const store = doc.data();
          await sendTelegramMessage(
            bc.user_chat_id,
            `✅ تم تفعيل الرد التلقائي على Telegram Business لمتجر «${store.storeName || "متجرك"}».`
          );
        }
      }
      return;
    }

    // 3) Incoming customer business_message -> reply strictly from that store's data
    const bizMsg = update.business_message;
    if (bizMsg && bizMsg.business_connection_id && typeof bizMsg.text === "string") {
      if (bizMsg.sender_business_bot) return;
      const chatId = bizMsg.chat?.id;
      const fromId = bizMsg.from?.id;
      // Ignore outgoing messages sent by the store owner themselves
      if (!chatId || (fromId && fromId !== chatId)) return;

      const connId = bizMsg.business_connection_id;
      const snap = await db
        .collection("stores")
        .where("businessConnectionId", "==", connId)
        .limit(1)
        .get();

      if (snap.empty) return;
      const storeDoc = snap.docs[0];
      const store = storeDoc.data();
      if (!store.businessLinked || !store.telegramBotActive) return;

      const storeUid = store.userId || storeDoc.id;
      const kbSnap = await db
        .collection("users")
        .doc(storeUid)
        .collection("knowledge")
        .limit(15)
        .get();
      const knowledgeItems = kbSnap.docs.map((d) => d.data());

      const replyText = await generateStoreReply(store, knowledgeItems, bizMsg.text.trim());
      await sendTelegramMessage(chatId, replyText, connId);
      await storeDoc.ref.update({
        totalRepliesCount: admin.firestore.FieldValue.increment(1),
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
    }
  } catch (err) {
    console.error("Webhook processing error:", err);
  }
});

app.listen(PORT, () => {
  console.log(`FOXGEN Telegram Business webhook listening on :${PORT} for @${BOT_USERNAME}`);
});
