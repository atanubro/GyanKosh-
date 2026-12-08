package com.example.data.model

data class LocalizedUiCopy(
    val appTitle: String,
    val home: String,
    val topics: String,
    val categories: String,
    val bank: String,
    val quizmaster: String,
    val leaderboard: String,
    val history: String,
    val settings: String,
    val startCompetition: String,
    val resumeQuiz: String,
    val lockAnswer: String,
    val nextQuestion: String,
    val correctBanner: String,
    val incorrectBanner: String,
    val explanationLabel: String,
    val sourceLabel: String,
    val searchTopicsHint: String,
    val scoreLabel: String,
    val accuracyLabel: String,
    val lifelinesLabel: String,
    val howToUse: String,
    val aboutApp: String
)

object UiStrings {
    private val english = LocalizedUiCopy(
        appTitle = "GyanKosh",
        home = "Home",
        topics = "Topics",
        categories = "Categories",
        bank = "Bank",
        quizmaster = "Host",
        leaderboard = "Rankings",
        history = "History",
        settings = "Settings",
        startCompetition = "Launch Quiz",
        resumeQuiz = "Resume Interrupted Quiz",
        lockAnswer = "Lock Answer",
        nextQuestion = "Next Question",
        correctBanner = "Correct Answer!",
        incorrectBanner = "Incorrect Answer",
        explanationLabel = "Explanation",
        sourceLabel = "Reference",
        searchTopicsHint = "Search 120+ topics or type any custom subject...",
        scoreLabel = "Score",
        accuracyLabel = "Accuracy",
        lifelinesLabel = "Lifelines",
        howToUse = "How to Use",
        aboutApp = "About App"
    )

    private val hindi = LocalizedUiCopy(
        appTitle = "ज्ञानकोष",
        home = "होम",
        topics = "विषय",
        categories = "श्रेणियाँ",
        bank = "प्रश्न बैंक",
        quizmaster = "होस्ट",
        leaderboard = "लीडरबोर्ड",
        history = "इतिहास",
        settings = "सेटिंग्स",
        startCompetition = "क्विज़ शुरू करें",
        resumeQuiz = "अधूरा क्विज़ जारी रखें",
        lockAnswer = "उत्तर लॉक करें",
        nextQuestion = "अगला प्रश्न",
        correctBanner = "सही उत्तर!",
        incorrectBanner = "गलत उत्तर",
        explanationLabel = "व्याख्या",
        sourceLabel = "संदर्भ",
        searchTopicsHint = "120+ विषय खोजें या कोई कस्टम विषय लिखें...",
        scoreLabel = "स्कोर",
        accuracyLabel = "सटीकता",
        lifelinesLabel = "लाइफलाइन",
        howToUse = "उपयोग कैसे करें",
        aboutApp = "ऐप के बारे में"
    )

    private val bengali = LocalizedUiCopy(
        appTitle = "জ্ঞানকোষ",
        home = "হোম",
        topics = "বিষয়",
        categories = "বিভাগসমূহ",
        bank = "প্রশ্নভাণ্ডার",
        quizmaster = "হোস্ট",
        leaderboard = "লিডারবোর্ড",
        history = "ইতিহাস",
        settings = "সেটিংস",
        startCompetition = "কুইজ শুরু করুন",
        resumeQuiz = "অসমাপ্ত কুইজ চালু করুন",
        lockAnswer = "উত্তর লক করুন",
        nextQuestion = "পরবর্তী প্রশ্ন",
        correctBanner = "সঠিক উত্তর!",
        incorrectBanner = "ভুল উত্তর",
        explanationLabel = "ব্যাখ্যা",
        sourceLabel = "তথ্যসূত্র",
        searchTopicsHint = "১২০+ বিষয় খুঁজুন বা নিজের পছন্দের বিষয় লিখুন...",
        scoreLabel = "স্কোর",
        accuracyLabel = "সঠিকতা",
        lifelinesLabel = "লাইফলাইন",
        howToUse = "ব্যবহারের নিয়ম",
        aboutApp = "অ্যাপ সম্পর্কে"
    )

    private val tamil = english.copy(
        appTitle = "குவிஸ்அரீனா ப்ரோ",
        home = "அரங்கம்",
        topics = "தலைப்புகள்",
        bank = "கேள்விகள்",
        settings = "அமைப்புகள்",
        startCompetition = "போட்டியைத் தொடங்கு",
        lockAnswer = "பதிலை பூட்டு",
        nextQuestion = "அடுத்த கேள்வி",
        correctBanner = "சரியான பதில்!",
        incorrectBanner = "தவறான பதில்"
    )

    private val telugu = english.copy(
        appTitle = "క్విజ్‌అరీనా ప్రో",
        home = "అరీనా",
        topics = "అంశాలు",
        bank = "ప్రశ్నలు",
        settings = "సెట్టింగ్స్",
        startCompetition = "క్విజ్ ప్రారంభించు",
        lockAnswer = "సమాధానం లాక్ చేయి",
        nextQuestion = "తదుపరి ప్రశ్న",
        correctBanner = "సరైన సమాధానం!",
        incorrectBanner = "తప్పు సమాధానం"
    )

    private val marathi = english.copy(
        appTitle = "क्विझअरेना प्रो",
        home = "अरेना",
        topics = "विषय",
        bank = "प्रश्नसंच",
        settings = "सेटिंग्ज",
        startCompetition = "स्पर्धा सुरू करा",
        lockAnswer = "उत्तर लॉक करा",
        nextQuestion = "पुढील प्रश्न",
        correctBanner = "बरोबर उत्तर!",
        incorrectBanner = "चुकीचे उत्तर"
    )

    private val gujarati = english.copy(
        appTitle = "ક્વિઝઅરેના પ્રો",
        home = "અરેના",
        topics = "વિષયો",
        bank = "પ્રશ્ન બેંક",
        settings = "સેટિંગ્સ",
        startCompetition = "ક્વિઝ શરૂ કરો",
        lockAnswer = "જવાબ લોક કરો",
        nextQuestion = "આગળનો પ્રશ્ન",
        correctBanner = "સાચો જવાબ!",
        incorrectBanner = "ખોટો જવાબ"
    )

    private val kannada = english.copy(
        appTitle = "ಕ್ವಿಜ್‌ಅರೇನಾ ಪ್ರೋ",
        home = "ಅರೇನಾ",
        topics = "ವಿಷಯಗಳು",
        bank = "ಪ್ರಶ್ನೆ ಬ್ಯಾಂಕ್",
        settings = "ಸೆಟ್ಟಿಂಗ್ಸ್",
        startCompetition = "ಕ್ವಿಜ್ ಪ್ರಾರಂಭಿಸಿ",
        lockAnswer = "ಉತ್ತರ ಲಾಕ್ ಮಾಡಿ",
        nextQuestion = "ಮುಂದಿನ ಪ್ರಶ್ನೆ",
        correctBanner = "ಸರಿಯಾದ ಉತ್ತರ!",
        incorrectBanner = "ತಪ್ಪಾದ ಉತ್ತರ"
    )

    private val malayalam = english.copy(
        appTitle = "ക്വിസ്അരീന പ്രോ",
        home = "അരീന",
        topics = "വിഷയങ്ങൾ",
        bank = "ചോദ്യങ്ങൾ",
        settings = "ക്രമീകരണങ്ങൾ",
        startCompetition = "ക്വിസ് ആരംഭിക്കുക",
        lockAnswer = "ഉത്തരം ലോക്ക് ചെയ്യുക",
        nextQuestion = "അടുത്ത ചോദ്യം",
        correctBanner = "ശരിയായ ഉത്തരം!",
        incorrectBanner = "തെറ്റായ ഉത്തരം"
    )

    private val punjabi = english.copy(
        appTitle = "ਕੁਇਜ਼ਅਰੀਨਾ ਪ੍ਰੋ",
        home = "ਅਰੀਨਾ",
        topics = "ਵਿਸ਼ੇ",
        bank = "ਪ੍ਰਸ਼ਨ ਬੈਂਕ",
        settings = "ਸੈਟਿੰਗਾਂ",
        startCompetition = "ਕੁਇਜ਼ ਸ਼ੁਰੂ ਕਰੋ",
        lockAnswer = "ਜਵਾਬ ਲਾਕ ਕਰੋ",
        nextQuestion = "ਅਗਲਾ ਪ੍ਰਸ਼ਨ",
        correctBanner = "ਸਹੀ ਜਵਾਬ!",
        incorrectBanner = "ਗਲਤ ਜਵਾਬ"
    )

    private val odia = english.copy(
        appTitle = "କୁଇଜ୍‌ଆରେନା ପ୍ରୋ",
        home = "ଆରେନା",
        topics = "ବିଷୟ",
        bank = "ପ୍ରଶ୍ନ ବ୍ୟାଙ୍କ",
        settings = "ସେଟିଂସ୍",
        startCompetition = "କୁଇଜ୍ ଆରମ୍ଭ କରନ୍ତୁ",
        lockAnswer = "ଉତ୍ତର ଲକ୍ କରନ୍ତୁ",
        nextQuestion = "ପରବର୍ତ୍ତୀ ପ୍ରଶ୍ନ",
        correctBanner = "ସଠିକ୍ ଉତ୍ତର!",
        incorrectBanner = "ଭୁଲ୍ ଉତ୍ତର"
    )

    private val assamese = english.copy(
        appTitle = "কুইজএৰিনা প্ৰ'",
        home = "এৰিনা",
        topics = "বিষয়",
        bank = "প্ৰশ্নভাণ্ডাৰ",
        settings = "ছেটিংছ",
        startCompetition = "কুইজ আৰম্ভ কৰক",
        lockAnswer = "উত্তৰ লক কৰক",
        nextQuestion = "পৰৱৰ্তী প্ৰশ্ন",
        correctBanner = "সঠিক উত্তৰ!",
        incorrectBanner = "ভুল উত্তৰ"
    )

    private val urdu = english.copy(
        appTitle = "کوئز ایرینا پرو",
        home = "ایرینا",
        topics = "موضوعات",
        bank = "سوالات",
        settings = "ترتیبات",
        startCompetition = "کوئز شروع کریں",
        lockAnswer = "جواب لاک کریں",
        nextQuestion = "اگلا سوال",
        correctBanner = "درست جواب!",
        incorrectBanner = "غلط جواب"
    )

    private val sanskrit = english.copy(
        appTitle = "प्रश्नमञ्चः प्रो",
        home = "मञ्चः",
        topics = "विषयाः",
        bank = "प्रश्नकोशः",
        settings = "विन्यासः",
        startCompetition = "प्रतियोगितां प्रारभत",
        lockAnswer = "उत्तरं निश्चिनुत",
        nextQuestion = "अग्रिमः प्रश्नः",
        correctBanner = "सम्यग् उत्तरम्!",
        incorrectBanner = "अशुद्धम् उत्तरम्"
    )

    fun forLanguage(code: String): LocalizedUiCopy = when (code.lowercase()) {
        "hi" -> hindi
        "bn" -> bengali
        "ta" -> tamil
        "te" -> telugu
        "mr" -> marathi
        "gu" -> gujarati
        "kn" -> kannada
        "ml" -> malayalam
        "pa" -> punjabi
        "or" -> odia
        "as" -> assamese
        "ur" -> urdu
        "sa" -> sanskrit
        else -> english
    }
}
