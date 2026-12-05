# DecibelForge — गोपनीयता नीति

**अंतिम अद्यतन:** 2026-12-03 · **पैकेज ID:** `io.appfactory.decibelforge`

> **भाषाएं:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. कच्चा ऑडियो रिकॉर्ड या संग्रहीत नहीं किया जाता
माइक्रोफ़ोन ऑडियो बफ़र रीयल-टाइम SPL, 1/3-ऑक्टेव FFT स्पेक्ट्रम और RT60 क्षय माप के लिए केवल मेमोरी में संसाधित होते हैं। कच्चा ऑडियो **कभी रिकॉर्ड नहीं किया जाता, डिस्क पर सहेजा नहीं जाता या भेजा नहीं जाता**।

## 2. शून्य विज्ञापन और शून्य ट्रैकर
DecibelForge में **कोई विज्ञापन SDK**, **कोई व्यवहार विश्लेषण** और **कोई तृतीय-पक्ष ट्रैकिंग लाइब्रेरी** नहीं है।

## 3. ओपन-सोर्स ऑफ़लाइन मोड (`foss` फ़्लेवर)
ओपन-सोर्स `foss` बिल्ड (F-Droid, IzzyOnDroid और GitHub Releases पर वितरित) **शून्य `INTERNET` अनुमति** घोषित करता है। लॉग किए गए स्केलर सेशन (`LAeq`, `LMax`, `LMin`, `L90`, उल्लंघन समय और प्रमुख आवृत्ति बैंड), कैलिब्रेशन ऑफ़सेट और JSON/CSV/PDF निर्यात केवल आपके डिवाइस पर रहते हैं।

## 4. वैकल्पिक क्लाउड सिंक (`play` फ़्लेवर)
खाता साइन-इन पूरी तरह वैकल्पिक है। यदि आप Google Play बिल्ड में Google या ईमेल से साइन इन करते हैं, तो केवल स्केलर सेशन सारांश और उपकरण प्राथमिकताएं आपके पृथक DecibelForge क्लाउड कार्यक्षेत्र (`decibel-forge` Firestore डेटाबेस) में बैकअप की जाती हैं। आप **सेटिंग्स** से कभी भी एक टैप से लॉग आउट कर सकते हैं या अपना क्लाउड खाता और बैकअप स्थायी रूप से हटा सकते हैं।

## 5. स्थानीय संग्रहण नियंत्रण और डेटा पोर्टेबिलिटी
आपका अपने डेटा पर हर समय पूरा नियंत्रण रहता है:
- सीधे अपने डिवाइस पर सेशन और प्राथमिकताएं JSON या हस्ताक्षरित CSV/JSON/PDF रिपोर्ट के रूप में निर्यात करें।
- सहेजे गए सेशन को प्रभावित किए बिना एक टैप से कैश की गई निर्यात फ़ाइलें साफ़ करें।
- सीधे ऐप के अंदर अपना क्लाउड खाता स्थायी रूप से हटाएं।

## 6. कैलिब्रेशन और सूचनात्मक अस्वीकरण
DecibelForge शैक्षिक, स्टूडियो सेटअप और सूचनात्मक ध्वनि निगरानी के लिए ध्वनिक अनुमान उपकरण प्रदान करता है। स्मार्टफ़ोन MEMS माइक्रोफ़ोन हार्डवेयर और उम्र के अनुसार भिन्न होते हैं; नियामक या व्यावसायिक अनुपालन के लिए रीडिंग पर निर्भर करने से पहले हमेशा बाहरी Class 1/Class 2 94 dB SPL ध्वनिक कैलिब्रेटर से कैलिब्रेट करें।

## 7. प्रकाशक गोपनीयता नीति और खाता विलोपन पोर्टल
- [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#decibel-forge)
- [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#decibel-forge)
