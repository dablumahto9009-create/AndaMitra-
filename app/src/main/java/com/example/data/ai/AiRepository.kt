package com.example.data.ai

import com.example.i18n.AppLanguage

data class AiAdvisoryResponse(
    val title: String,
    val body: String,
    val isPlaceholder: Boolean = true
)

/**
 * Abstraction for generative poultry disease & feed formulation AI calls.
 * When Firebase AI Logic is enabled, a Firebase-backed implementation can replace
 * PlaceholderAiRepository without changing any ViewModel or UI code.
 */
interface AiRepository {
    suspend fun getPoultryAdvisory(
        question: String,
        language: AppLanguage,
        flockContextSummary: String
    ): AiAdvisoryResponse
}

/**
 * Placeholder implementation used when Firebase is not enabled.
 * Returns clearly labeled sample poultry advisory responses in Hindi, English, or Hinglish.
 */
class PlaceholderAiRepository : AiRepository {
    override suspend fun getPoultryAdvisory(
        question: String,
        language: AppLanguage,
        flockContextSummary: String
    ): AiAdvisoryResponse {
        val q = question.lowercase()
        val isFeedQuestion = q.contains("feed") || q.contains("dana") || q.contains("ration") ||
            q.contains("calcium") || q.contains("shell") || q.contains("protein") ||
            q.contains("दाना") || q.contains("कैल्शियम") || q.contains("छिलका")

        val isSummerHeat = q.contains("heat") || q.contains("garmi") || q.contains("summer") ||
            q.contains("गर्मी") || q.contains("pani") || q.contains("water")

        return when (language) {
            AppLanguage.HINDI -> when {
                isFeedQuestion -> AiAdvisoryResponse(
                    title = "[सैंपल AI सलाह] लेयर दाना व कैल्शियम फॉर्मूलेशन",
                    body = "यह एक सैंपल ऑफ़लाइन संदर्भ सलाह है (लाइव Gemini AI के लिए Firebase चालू करें):\n\n" +
                        "• पीक लेयर (20–45 सप्ताह): प्रति 100 किग्रा दाने में मक्का ~52 किग्रा, सोया खली (DOC) ~22 किग्रा, राइस ब्रान/डीओआरबी ~14 किग्रा, स्टोन ग्रिट/लाइमस्टोन ~8.5 किग्रा, DCP 1.2 किग्रा, नमक 0.35 किग्रा, मिनरल-विटामिन प्रीमिक्स व लाइसिन/मेथियोनिन। \n" +
                        "• अंडे का छिलका पतला हो तो शाम को अतिरिक्त 1–2 ग्राम मोटा लाइमस्टोन ग्रिट प्रति मुर्गी दें।\n" +
                        "• फार्म स्थिति: $flockContextSummary"
                )
                isSummerHeat -> AiAdvisoryResponse(
                    title = "[सैंपल AI सलाह] गर्मी (Heat Stress) प्रबंधन",
                    body = "यह एक सैंपल ऑफ़लाइन संदर्भ सलाह है (लाइव Gemini AI के लिए Firebase चालू करें):\n\n" +
                        "• दोपहर 12 से 4 बजे के बीच पानी में इलेक्ट्रोलाइट्स व विटामिन C (1g/लीटर) चलाएं।\n" +
                        "• छत पर स्प्रिंकलर/फोगर या बोरी बिछाएं और ठंडा ताजा पानी (दिन में 3 बार टंकी फ्लश) रखें।\n" +
                        "• फार्म स्थिति: $flockContextSummary"
                )
                else -> AiAdvisoryResponse(
                    title = "[सैंपल AI सलाह] सामान्य मुर्गी स्वास्थ्य व बायोसिक्योरिटी",
                    body = "यह एक सैंपल ऑफ़लाइन संदर्भ सलाह है (लाइव Gemini AI के लिए Firebase चालू करें):\n\n" +
                        "• अचानक अंडा गिरने या सुस्ती पर बीट (droppings), नाक/आंख से स्राव और सांस की आवाज जांचें।\n" +
                        "• समय पर Lasota/ND बूस्टर और डिवर्मिंग कैलेंडर का पालन करें।\n" +
                        "• बीमार पक्षी को तुरंत अलग करें और नजदीकी पशु चिकित्सक से संपर्क करें।\n" +
                        "• फार्म स्थिति: $flockContextSummary"
                )
            }

            AppLanguage.HINGLISH -> when {
                isFeedQuestion -> AiAdvisoryResponse(
                    title = "[Sample AI Advisory] Layer Feed & Shell Quality",
                    body = "Yeh ek labeled sample reference response hai (live Gemini AI ke liye Firebase enable karein):\n\n" +
                        "• Peak Layer Phase-1 (16-17% CP, ~2700 kcal ME): 100kg batch me Makka ~52kg, Soya DOC ~22kg, DORB ~14kg, Limestone Grit ~8.5kg, DCP 1.2kg, Salt 0.35kg + Layer Premix & Amino Acids.\n" +
                        "• Patle chhilke (thin shell) ke liye shaam ko coarse marble grit 2g/bird add karein.\n" +
                        "• Aapka Farm Context: $flockContextSummary"
                )
                isSummerHeat -> AiAdvisoryResponse(
                    title = "[Sample AI Advisory] Summer Heat Stress Control",
                    body = "Yeh ek labeled sample reference response hai (live Gemini AI ke liye Firebase enable karein):\n\n" +
                        "• Dopahar me drinking water me Electrolytes + Vitamin C chalayein.\n" +
                        "• Dana subah 5-8 baje aur shaam 5 baje ke baad dein, dopahar me sirf thanda paani.\n" +
                        "• Aapka Farm Context: $flockContextSummary"
                )
                else -> AiAdvisoryResponse(
                    title = "[Sample AI Advisory] Poultry Health & Biosecurity",
                    body = "Yeh ek labeled sample reference response hai (live Gemini AI ke liye Firebase enable karein):\n\n" +
                        "• Lay % achanak girne par water intake, feed intake (105-115g/bird) aur respiratory sound check karein.\n" +
                        "• Schedule ke hisab se Lasota/ND booster aur Deworming time par karein.\n" +
                        "• Gambhir lakshan dikhne par veterinary doctor se turant consult karein.\n" +
                        "• Aapka Farm Context: $flockContextSummary"
                )
            }

            AppLanguage.ENGLISH -> when {
                isFeedQuestion -> AiAdvisoryResponse(
                    title = "[Sample AI Advisory] Layer Feed & Shell Formulation",
                    body = "This is a clearly labeled sample reference response (enable Firebase for live Gemini AI):\n\n" +
                        "• Peak Layer Phase-1 (~16.5% CP, 2700 kcal/kg): Maize ~52%, Soybean Meal ~22%, DORB ~14%, Limestone/Shell Grit ~8.5%, DCP 1.2%, Salt 0.35%, plus Layer Vitamin-Mineral Premix & Methionine.\n" +
                        "• For thin shells, offer coarse calcium grit in the afternoon.\n" +
                        "• Farm Context: $flockContextSummary"
                )
                isSummerHeat -> AiAdvisoryResponse(
                    title = "[Sample AI Advisory] Heat Stress Management",
                    body = "This is a clearly labeled sample reference response (enable Firebase for live Gemini AI):\n\n" +
                        "• Provide cool, flushed drinking water with Vitamin C & Electrolytes during peak afternoon hours.\n" +
                        "• Shift main feeding to cool early morning and evening hours.\n" +
                        "• Farm Context: $flockContextSummary"
                )
                else -> AiAdvisoryResponse(
                    title = "[Sample AI Advisory] Flock Health & Biosecurity",
                    body = "This is a clearly labeled sample reference response (enable Firebase for live Gemini AI):\n\n" +
                        "• Monitor daily feed intake (target ~105–115 g/bird) and water-to-feed ratio (~2:1) for early stress signals.\n" +
                        "• Keep Lasota/ND boosters and deworming current in your Vaccination Calendar.\n" +
                        "• Isolate symptomatic birds and consult a qualified poultry veterinarian for clinical diagnosis.\n" +
                        "• Farm Context: $flockContextSummary"
                )
            }
        }
    }
}
