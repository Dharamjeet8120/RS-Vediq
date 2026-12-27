package com.rsvediq.config;

import java.util.Map;

/**
 * Hindi versions of the main website texts (language switch on the website).
 * Applied only while the English text is still the original one, so admin
 * changes are never overwritten. Admins can edit every Hindi text.
 */
public final class HindiDefaults {

    private HindiDefaults() {
    }

    public static final Map<String, String> TEXTS = Map.ofEntries(
            Map.entry("company.tagline", "मोज़े · घरेलू और निर्यात"),
            Map.entry("topbar.text", "घरेलू होलसेल · निर्यात · OEM"),
            Map.entry("contact.hours", "फ़ोन और WhatsApp · सोमवार से शनिवार"),
            Map.entry("footer.about", "घरेलू होलसेल और निर्यात के लिए मोज़े। OEM और प्राइवेट लेबल का स्वागत है।"),
            Map.entry("footer.registrations", "IEC · GST पंजीकृत"),
            Map.entry("cta.title", "भरोसेमंद मोज़ा सप्लायर चाहिए?"),
            Map.entry("cta.body", "अपनी ज़रूरत बताएँ — डिज़ाइन, मात्रा और डिलीवरी की जगह — हम आपको कोटेशन भेजेंगे।"),
            Map.entry("catalogue.label", "कैटलॉग डाउनलोड करें (PDF)"),
            Map.entry("home.kicker", "मोज़ा सप्लायर · भारत और निर्यात"),
            Map.entry("home.title", "रिटेलर, डिस्ट्रीब्यूटर और इम्पोर्टर के लिए क्वालिटी मोज़े"),
            Map.entry("home.lead", "RS Vediq International रोज़मर्रा, फ़ैशन, स्पोर्ट्स, स्कूल और बच्चों के मोज़े पूरे भारत और दुनिया भर के खरीदारों को देता है — तैयार डिज़ाइनों में या आपके अपने ब्रांड के नाम से।"),
            Map.entry("home.facts", "IEC पंजीकृत निर्यातक\nGST पंजीकृत\nOEM और प्राइवेट लेबल"),
            Map.entry("home.buy.title", "हमसे खरीदने के दो तरीके"),
            Map.entry("home.buy.lead", "चाहे आप भारत में बेचते हों या विदेश में इम्पोर्ट करते हों, हमारे पास आपके लिए आसान प्रक्रिया है।"),
            Map.entry("home.range.title", "हमारी रेंज"),
            Map.entry("home.range.lead", "हर खरीदार के लिए रोज़मर्रा, फ़ैशन, स्पोर्ट्स, स्कूल और बच्चों के मोज़े।"),
            Map.entry("home.who.title", "हम किसे सप्लाई करते हैं"),
            Map.entry("home.who.lead", "हर आकार के खरीदार — एक दुकान से लेकर इम्पोर्ट हाउस तक।"),
            Map.entry("home.why.title", "खरीदार हमारे साथ क्यों काम करते हैं"),
            Map.entry("home.steps.title", "ऑर्डर कैसे होता है"),
            Map.entry("home.testimonials.title", "हमारे खरीदार क्या कहते हैं"),
            Map.entry("products.title", "प्रोडक्ट रेंज"),
            Map.entry("products.lead", "हर स्टाइल आपके रंग, साइज़ और पैकिंग में बन सकता है। हमारा नया कैटलॉग और रेट लिस्ट माँगें।"),
            Map.entry("products.note", "दिखाई गई जानकारी एक सामान्य रेंज है; अंतिम यार्न, GSM और पैकिंग हर ऑर्डर पर तय होती है।"),
            Map.entry("products.extra.title", "ऑर्डर पर भी बनाते हैं"),
            Map.entry("products.extra.body", "ऊनी और थर्मल मोज़े तथा कम्प्रेशन मोज़े — अपनी ज़रूरत बताएँ, हम कोटेशन देंगे।"),
            Map.entry("designs.title", "डिज़ाइन कैटलॉग"),
            Map.entry("designs.lead", "हर डिज़ाइन दिखाए गए रंगों में मिलता है। बड़ा देखने के लिए डिज़ाइन पर टैप करें और पूछताछ में उसका नंबर लिखें।"),
            Map.entry("wholesale.title", "पूरे भारत में होलसेल सप्लाई"),
            Map.entry("wholesale.lead", "दुकानों, डिस्ट्रीब्यूटरों, स्कूल व कॉर्पोरेट यूनिफ़ॉर्म सप्लायरों और ऑनलाइन विक्रेताओं के लिए भरोसेमंद स्टॉक।"),
            Map.entry("wholesale.cta", "होलसेल रेट लिस्ट माँगें"),
            Map.entry("wholesale.who.title", "हम किसे सप्लाई करते हैं"),
            Map.entry("wholesale.get.title", "आपको क्या मिलता है"),
            Map.entry("wholesale.terms.title", "होलसेल की सामान्य शर्तें"),
            Map.entry("export.title", "भारत से मोज़ों का निर्यात"),
            Map.entry("export.lead", "हम विदेश के इम्पोर्टर, ब्रांड, होलसेलर और रिटेल चेन के साथ काम करते हैं — पहले सैंपल से लेकर शिपिंग डॉक्यूमेंट तक।"),
            Map.entry("export.cta", "निर्यात पूछताछ भेजें"),
            Map.entry("export.services.title", "निर्यात सेवाएँ"),
            Map.entry("export.price.title", "कीमत की शर्तें"),
            Map.entry("export.price.note", "भुगतान T/T या लेटर ऑफ़ क्रेडिट से, हर ऑर्डर पर तय।"),
            Map.entry("export.docs.title", "शिपिंग डॉक्यूमेंट"),
            Map.entry("export.regs.title", "पंजीकरण"),
            Map.entry("export.regs.note", "माँगने पर खरीदारों को कॉपी उपलब्ध।"),
            Map.entry("export.markets.title", "हम इन देशों से पूछताछ का स्वागत करते हैं"),
            Map.entry("oem.title", "OEM और प्राइवेट लेबल मोज़े"),
            Map.entry("oem.lead", "अपनी मोज़ों की लाइन शुरू करें। हम आपके डिज़ाइन में बनाकर आपके ब्रांड से पैक करते हैं।"),
            Map.entry("oem.cta", "कस्टम ऑर्डर शुरू करें"),
            Map.entry("oem.customise.title", "हम क्या-क्या कस्टमाइज़ कर सकते हैं"),
            Map.entry("oem.steps.title", "आइडिया से शेल्फ़ तक"),
            Map.entry("about.title", "RS Vediq International के बारे में"),
            Map.entry("about.lead", "एक भारतीय ट्रेडिंग और एक्सपोर्ट कंपनी, जो देश-विदेश के खरीदारों तक अच्छे और सही दाम वाले प्रोडक्ट पहुँचाती है।"),
            Map.entry("about.body", "मोज़े हमारी मुख्य लाइन में से एक हैं। हम रोज़मर्रा, स्पोर्ट्स और मौसमी मोज़े सप्लाई करते हैं, और अपने लेबल वाले ब्रांड के लिए कस्टम रेंज बनाते हैं।\n\nहम चीज़ें सरल रखते हैं: साफ़ स्पेसिफ़िकेशन, बल्क से पहले सैंपल, पारदर्शी कीमत और हर ऑर्डर में लगातार बातचीत।"),
            Map.entry("about.values.title", "हमारे मूल्य"),
            Map.entry("about.beyond.title", "मोज़ों के अलावा"),
            Map.entry("about.beyond.body", "RS Vediq International हर्बल प्रोडक्ट और होम डेकोर आइटम भी देता है। एक ही शिपमेंट में कई लाइन जोड़नी हों तो हमसे पूछें।"),
            Map.entry("contact.title", "कोटेशन माँगें"),
            Map.entry("contact.lead", "बताइए आपको क्या चाहिए। हम कीमत, न्यूनतम मात्रा और सैंपल की जानकारी के साथ जवाब देंगे।"),
            Map.entry("contact.form_types", "घरेलू होलसेल\nनिर्यात ऑर्डर\nOEM / प्राइवेट लेबल"),
            Map.entry("contact.success", "धन्यवाद! आपकी पूछताछ हमें मिल गई है, हम एक कार्यदिवस में जवाब देंगे।"),
            Map.entry("contact.faq.title", "अक्सर पूछे जाने वाले सवाल")
    );
}
