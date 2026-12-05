# DecibelForge — سياسة الخصوصية

**آخر تحديث:** 2026-12-03 · **معرّف الحزمة:** `io.appfactory.decibelforge`

> **اللغات:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | **العربية**

## 1. صفر تسجيل أو تخزين للصوت الخام
تُعالج مخازن صوت الميكروفون في الذاكرة فقط لقياسات SPL الفورية وطيف FFT 1/3 أوكتاف وتلاشي RT60. **لا يُسجّل الصوت الخام أو يُحفظ على القرص أو يُرسل إطلاقًا**.

## 2. صفر إعلانات وصفر متعقبات
لا يحتوي DecibelForge على **أي حزم إعلانية SDK**، أو **تحليلات سلوكية**، أو **مكتبات تتبع خارجية**.

## 3. الوضع دون اتصال مفتوح المصدر (نسخة `foss`)
لا تطلب نسخة `foss` مفتوحة المصدر (الموزّعة عبر F-Droid وIzzyOnDroid وGitHub Releases) **أي إذن `INTERNET`**. وتبقى الجلسات العددية المسجلة (`LAeq` و`LMax` و`LMin` و`L90` وأوقات التجاوز والنطاقات السائدة) وقيم المعايرة وتصديرات JSON/CSV/PDF حصريًا على جهازك.

## 4. المزامنة السحابية الاختيارية (نسخة `play`)
تسجيل الدخول اختياري تمامًا. إذا اخترت الدخول عبر Google أو البريد في نسخة Google Play، تُنسخ ملخصات الجلسات العددية وتفضيلات الجهاز فقط إلى مساحة DecibelForge السحابية المعزولة الخاصة بك (قاعدة بيانات Firestore `decibel-forge`). يمكنك تسجيل الخروج بنقرة واحدة أو حذف حسابك السحابي ونسخك المتزامنة نهائيًا في أي وقت من **الإعدادات**.

## 5. التحكم في التخزين المحلي وقابلية نقل البيانات
لديك تحكم كامل في بياناتك في كل الأوقات:
- صدّر جلساتك وتفضيلاتك بصيغة JSON أو تقارير موقّعة CSV/JSON/PDF مباشرة على جهازك.
- امسح ملفات التصدير المؤقتة بنقرة واحدة دون التأثير على الجلسات المحفوظة.
- احذف حسابك السحابي نهائيًا من داخل التطبيق مباشرة.

## 6. إخلاء مسؤولية المعايرة والاستخدام المعلوماتي
يوفّر DecibelForge أدوات تقدير صوتي للأغراض التعليمية وإعداد الاستوديو ومراقبة الصوت المعلوماتية. تختلف ميكروفونات MEMS في الهواتف الذكية حسب الشركة المصنّعة والعمر التشغيلي؛ لذا عاير الجهاز دائمًا بمُعاير صوتي خارجي من الفئة 1 أو 2 عند 94 dB SPL قبل الاعتماد على القراءات للامتثال التنظيمي أو المهني.

## 7. سياسة خصوصية الناشر وبوابة حذف الحساب
- [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#decibel-forge)
- [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#decibel-forge)
