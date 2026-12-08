package com.example.data.local

import com.example.data.model.DifficultyLevel
import com.example.data.model.QuestionOrigin
import com.example.data.model.VerificationStatus

/**
 * Verified built-in offline question bank covering major competitive exam and GK subjects.
 * Every question has 4 distinct options, verified answer, concise explanation, and source reference.
 * Stored into Room SQLite on first run so offline play works immediately without internet.
 */
object BuiltinQuestionBank {

    private fun q(
        idx: Int,
        topic: String,
        subtopic: String,
        category: String,
        diff: DifficultyLevel,
        stem: String,
        a: String,
        b: String,
        c: String,
        d: String,
        ans: Int,
        exp: String,
        ref: String,
        lang: String = "en"
    ): QuestionEntity = QuestionEntity(
        id = "builtin_${lang}_${idx.toString().padStart(3, '0')}",
        topic = topic,
        subtopic = subtopic,
        category = category,
        language = lang,
        difficulty = diff.code,
        questionText = stem,
        optionA = a,
        optionB = b,
        optionC = c,
        optionD = d,
        correctIndex = ans,
        explanation = exp,
        sourceReference = ref,
        verificationStatus = VerificationStatus.VERIFIED.name,
        origin = QuestionOrigin.BUILTIN.name,
        normalizedHash = QuestionValidator.computeHash(stem, lang),
        createdAtMillis = 1700000000000L + idx * 1000L
    )

    fun seedQuestions(): List<QuestionEntity> {
        var i = 1
        val list = mutableListOf<QuestionEntity>()
        fun add(
            topic: String,
            sub: String,
            cat: String,
            diff: DifficultyLevel,
            stem: String,
            a: String,
            b: String,
            c: String,
            d: String,
            ans: Int,
            exp: String,
            ref: String
        ) {
            list += q(i++, topic, sub, cat, diff, stem, a, b, c, d, ans, exp, ref)
        }

        val cGeo = "India, Geography & States"
        val cHist = "History & Indian Independence"
        val cArt = "Art, Culture, Temples & Literature"
        val cGk = "General Knowledge & Current Affairs"
        val cDef = "Defence, Polity & Govt. Bodies"
        val cTech = "Technology, Computer & Mobile"
        val cSci = "Science, Space & Environment"
        val cMath = "Mathematics & Logic"
        val cMyth = "Mythology & Folklore"
        val cBiz = "Business, Economics & Lifestyle"
        val cSport = "Sports, Entertainment & Hobbies"

        // --- INDIA, GEOGRAPHY & STATES ---
        add("Geography", "Physical Geography", cGeo, DifficultyLevel.EASY,
            "Which line of latitude passes almost through the middle of India?",
            "Equator", "Tropic of Cancer", "Tropic of Capricorn", "Arctic Circle", 1,
            "The Tropic of Cancer (23°30'N) passes through eight Indian states.", "NCERT Geography Class IX")
        add("Geography", "Mountain Ranges", cGeo, DifficultyLevel.EASY,
            "Which is the highest mountain peak located entirely within India?",
            "Kanchenjunga", "Nanda Devi", "Kamet", "Saltoro Kangri", 1,
            "Nanda Devi (7,816 m) in Uttarakhand is the highest peak situated wholly within India.", "Survey of India")
        add("All Indian States", "State Capitals", cGeo, DifficultyLevel.EASY,
            "Which city serves as the capital of Sikkim?",
            "Kohima", "Gangtok", "Itanagar", "Aizawl", 1,
            "Gangtok is the capital and largest city of Sikkim.", "Government of Sikkim")
        add("All Indian States", "Area & Borders", cGeo, DifficultyLevel.MEDIUM,
            "Which Indian state has the longest coastline on the mainland?",
            "Maharashtra", "Tamil Nadu", "Gujarat", "Andhra Pradesh", 2,
            "Gujarat has the longest mainland coastline in India at approximately 1,600 km.", "Ministry of Home Affairs")
        add("All Indian States", "Union Territories", cGeo, DifficultyLevel.MEDIUM,
            "How many Union Territories does India currently have?",
            "7", "8", "9", "10", 1,
            "India has 28 States and 8 Union Territories following the 2020 merger of Daman & Diu with Dadra & Nagar Haveli.", "Know India Portal")
        add("River", "Indian Rivers", cGeo, DifficultyLevel.EASY,
            "Which river is known as the 'Dakshin Ganga' (Ganga of the South)?",
            "Krishna", "Kaveri", "Godavari", "Mahanadi", 2,
            "Godavari is India's second-longest river and is revered as Dakshin Ganga.", "Central Water Commission")
        add("River", "Origin", cGeo, DifficultyLevel.MEDIUM,
            "At which confluence do the Alaknanda and Bhagirathi rivers meet to form the Ganga?",
            "Rudraprayag", "Devprayag", "Karnaprayag", "Vishnuprayag", 1,
            "The Bhagirathi and Alaknanda unite at Devprayag in Uttarakhand to become the Ganga.", "NCERT Physical Environment")
        add("River", "World Rivers", cGeo, DifficultyLevel.MEDIUM,
            "Which river carries the largest volume of water by discharge in the world?",
            "Nile", "Amazon", "Yangtze", "Congo", 1,
            "The Amazon River accounts for roughly one-fifth of all river water flowing into the oceans.", "Encyclopaedia Britannica")
        add("Sea", "Oceans", cGeo, DifficultyLevel.EASY,
            "In which ocean is the Mariana Trench, the deepest known point on Earth, located?",
            "Atlantic Ocean", "Indian Ocean", "Pacific Ocean", "Southern Ocean", 2,
            "The Challenger Deep in the Mariana Trench lies in the western Pacific Ocean.", "NOAA Ocean Exploration")
        add("Sea", "Straits", cGeo, DifficultyLevel.HARD,
            "Which strait separates the Andaman Islands from the Nicobar Islands?",
            "Palk Strait", "Ten Degree Channel", "Nine Degree Channel", "Duncan Passage", 1,
            "The Ten Degree Channel (10°N) separates Little Andaman from Car Nicobar.", "Hydrographic Office of India")
        add("Vexillology", "National Flags", cGeo, DifficultyLevel.MEDIUM,
            "Which sovereign country has the only non-quadrilateral national flag in the world?",
            "Bhutan", "Switzerland", "Nepal", "Vatican City", 2,
            "Nepal's flag consists of two stacked crimson triangles representing the Himalayas and two religions.", "Vexillology International")

        // --- HISTORY & INDIAN INDEPENDENCE ---
        add("Indian Independence", "Freedom Struggle", cHist, DifficultyLevel.EASY,
            "Who gave the iconic slogan 'Give me blood, and I shall give you freedom'?",
            "Bhagat Singh", "Subhas Chandra Bose", "Bal Gangadhar Tilak", "Chandrashekhar Azad", 1,
            "Netaji Subhas Chandra Bose delivered this call to the Indian National Army in Burma in 1944.", "National Archives of India")
        add("Indian Independence", "Movements", cHist, DifficultyLevel.EASY,
            "In which year did Mahatma Gandhi lead the historic Dandi Salt March?",
            "1928", "1930", "1932", "1942", 1,
            "The 24-day Salt Satyagraha from Sabarmati Ashram to Dandi began on 12 March 1930.", "NCERT Modern India")
        add("Indian Independence", "INC Sessions", cHist, DifficultyLevel.MEDIUM,
            "At which Indian National Congress session in 1929 was the 'Purna Swaraj' resolution passed?",
            "Calcutta", "Lahore", "Karachi", "Lucknow", 1,
            "Presided over by Jawaharlal Nehru, the Lahore Session declared Complete Independence (Purna Swaraj).", "Indian History Congress")
        add("Indian Independence", "Revolutionaries", cHist, DifficultyLevel.HARD,
            "Who was the founder of the Anushilan Samiti in Calcutta in 1902?",
            "Pramathanath Mitra", "Surya Sen", "Khudiram Bose", "Rash Behari Bose", 0,
            "Barrister Pramathanath Mitra founded the Calcutta Anushilan Samiti along with Satish Chandra Basu.", "Bipan Chandra - India's Struggle for Independence")
        add("Indian and World History", "Ancient India", cHist, DifficultyLevel.EASY,
            "Which ancient Indian university flourished in Bihar from the 5th to 12th centuries CE?",
            "Takshashila", "Nalanda", "Vikramashila", "Valabhi", 1,
            "Nalanda Mahavihara was founded under Gupta patronage and attracted scholars across Asia.", "UNESCO World Heritage")
        add("Indian and World History", "Empires", cHist, DifficultyLevel.MEDIUM,
            "Which Mauryan ruler convened the Third Buddhist Council at Pataliputra?",
            "Chandragupta Maurya", "Bindusara", "Ashoka", "Brihadratha", 2,
            "Emperor Ashoka sponsored the Third Buddhist Council around 250 BCE under Moggaliputta-Tissa.", "Archaeological Survey of India")
        add("Indian and World History", "World History", cHist, DifficultyLevel.MEDIUM,
            "In which year did the Berlin Wall fall, symbolizing the end of the Cold War division?",
            "1985", "1987", "1989", "1991", 2,
            "The Berlin Wall fell on 9 November 1989, paving the way for German reunification in 1990.", "Encyclopaedia Britannica")
        add("Numismatics", "Indian Currency", cHist, DifficultyLevel.HARD,
            "Which ruler introduced the silver coin called 'Rupiya' in the 16th century?",
            "Akbar", "Sher Shah Suri", "Babur", "Alauddin Khilji", 1,
            "Sher Shah Suri issued a standardized 178-grain silver Rupiya, the precursor of the modern Rupee.", "RBI Monetary Museum")

        // --- ART, CULTURE, TEMPLES & LITERATURE ---
        add("Temple", "Indian Architecture", cArt, DifficultyLevel.EASY,
            "In which Indian state is the 13th-century Sun Temple of Konark situated?",
            "West Bengal", "Odisha", "Tamil Nadu", "Madhya Pradesh", 1,
            "Built by King Narasimhadeva I of the Eastern Ganga dynasty, Konark Sun Temple is in Puri district, Odisha.", "UNESCO World Heritage")
        add("Temple", "Dravidian Architecture", cArt, DifficultyLevel.MEDIUM,
            "Who built the monumental Brihadeeswarar Temple at Thanjavur?",
            "Rajendra Chola I", "Raja Raja Chola I", "Kulothunga Chola", "Krishnadevaraya", 1,
            "Raja Raja Chola I completed the granite Brihadeeswarar Temple in 1010 CE.", "Archaeological Survey of India")
        add("Temple", "World Heritage", cArt, DifficultyLevel.MEDIUM,
            "Angkor Wat in Cambodia was originally built in the 12th century as a temple dedicated to which deity?",
            "Shiva", "Vishnu", "Brahma", "Indra", 1,
            "Khmer King Suryavarman II constructed Angkor Wat as a state temple dedicated to Lord Vishnu.", "UNESCO World Heritage")
        add("Literature", "Nobel Prize", cArt, DifficultyLevel.EASY,
            "For which collection of poems did Rabindranath Tagore win the Nobel Prize in Literature in 1913?",
            "Sonar Tari", "Gitanjali", "Balaka", "Chitra", 1,
            "Tagore became the first non-European Nobel laureate in Literature for 'Gitanjali' (Song Offerings).", "NobelPrize.org")
        add("Art and Culture", "Classical Dances", cArt, DifficultyLevel.MEDIUM,
            "Sattriya is a classical Indian dance form originating from which state?",
            "Manipur", "Assam", "Tripura", "Odisha", 1,
            "Introduced by saint-scholar Srimanta Sankardev in the 15th century, Sattriya originated in Assam's sattras.", "Sangeet Natak Akademi")
        add("Art and Culture", "UNESCO Sites", cArt, DifficultyLevel.HARD,
            "The rock-cut Kailasa Temple (Cave 16) carved top-down from a single monolith is located at:",
            "Ajanta", "Ellora", "Elephanta", "Badami", 1,
            "Rashtrakuta King Krishna I commissioned the monolithic Kailasa Temple at Ellora, Maharashtra.", "ASI / UNESCO")

        // --- DEFENCE, POLITY & GOVT BODIES ---
        add("Indian Constitution", "Articles", cDef, DifficultyLevel.EASY,
            "Which Article of the Indian Constitution is described by Dr. B.R. Ambedkar as its 'Heart and Soul'?",
            "Article 14", "Article 19", "Article 21", "Article 32", 3,
            "Article 32 guarantees the Right to Constitutional Remedies, enabling citizens to move the Supreme Court.", "Constitution of India")
        add("Indian Constitution", "Amendments", cDef, DifficultyLevel.MEDIUM,
            "Which Constitutional Amendment lowered the voting age in India from 21 to 18 years?",
            "42nd Amendment", "44th Amendment", "61st Amendment", "73rd Amendment", 2,
            "The 61st Amendment Act, 1988 amended Article 326 to lower the voting age to 18.", "Parliament of India")
        add("Indian Constitution", "Schedules", cDef, DifficultyLevel.MEDIUM,
            "Which Schedule of the Indian Constitution lists the 22 officially recognized languages?",
            "Seventh Schedule", "Eighth Schedule", "Ninth Schedule", "Tenth Schedule", 1,
            "The Eighth Schedule currently includes 22 scheduled languages of India.", "Ministry of Law and Justice")
        add("Indian Constitution", "Drafting", cDef, DifficultyLevel.EASY,
            "On which date was the Constitution of India formally adopted by the Constituent Assembly?",
            "15 August 1947", "26 November 1949", "26 January 1950", "9 December 1946", 1,
            "The Constitution was adopted on 26 November 1949 (Constitution Day) and came into effect on 26 January 1950.", "Constitution of India")
        add("Defence and Armed Forces", "Indian Military", cDef, DifficultyLevel.EASY,
            "Who is the Supreme Commander of the Indian Armed Forces?",
            "Prime Minister of India", "Defence Minister", "President of India", "Chief of Defence Staff", 2,
            "Under Article 53(2), the supreme command of the Defence Forces of the Union vests in the President.", "Constitution of India")
        add("Defence and Armed Forces", "Gallantry Awards", cDef, DifficultyLevel.MEDIUM,
            "Which is India's highest military decoration awarded for valor in the presence of the enemy?",
            "Ashoka Chakra", "Maha Vir Chakra", "Param Vir Chakra", "Kirti Chakra", 2,
            "The Param Vir Chakra, designed by Savitri Khanolkar, is India's highest wartime gallantry award.", "Ministry of Defence")
        add("BRO - Border Roads Organisation", "Infrastructure", cDef, DifficultyLevel.MEDIUM,
            "What is the official motto of the Border Roads Organisation (BRO)?",
            "Service Before Self", "Shramena Sarvam Sadhyam", "Satyameva Jayate", "Touch the Sky with Glory", 1,
            "'Shramena Sarvam Sadhyam' translates to 'Everything is achievable through hard work'.", "Border Roads Organisation")
        add("BRO - Border Roads Organisation", "High-Altitude Roads", cDef, DifficultyLevel.HARD,
            "At over 19,024 feet, which mountain pass in Ladakh holds BRO's Guinness record for the world's highest motorable road?",
            "Khardung La", "Umling La", "Chang La", "Zoji La", 1,
            "BRO constructed the 52-km tarmac road across Umling La pass in eastern Ladakh in 2021.", "PIB / Border Roads Organisation")
        add("Indian Railways", "History", cDef, DifficultyLevel.EASY,
            "Between which two places did India's first passenger train run on 16 April 1853?",
            "Howrah and Hooghly", "Bori Bunder (Bombay) and Thane", "Madras and Arakkonam", "Delhi and Agra", 1,
            "The maiden passenger train covered 34 km from Bori Bunder to Thane pulled by locomotives Sahib, Sindh, and Sultan.", "Indian Railways")
        add("Indian Railways", "Engineering", cDef, DifficultyLevel.MEDIUM,
            "Which bridge in Jammu & Kashmir is the world's highest railway arch bridge?",
            "Bogibeel Bridge", "Chenab Rail Bridge", "Pamban Bridge", "Anji Khad Bridge", 1,
            "Rising 359 meters above the Chenab River bed, the Chenab Rail Bridge is part of the USBRL project.", "Ministry of Railways")
        add("Legal Latin Terms", "Jurisprudence", cDef, DifficultyLevel.HARD,
            "What does the legal Latin writ 'Habeas Corpus' literally translate to?",
            "We command", "By what authority", "You shall have the body", "Let the buyer beware", 2,
            "Habeas Corpus protects individual liberty against unlawful detention by requiring a detainee to be brought before a court.", "Black's Law Dictionary")
        add("Forensic Science and Fingerprinting", "History", cDef, DifficultyLevel.EXPERT,
            "Which city hosted the world's first Fingerprint Bureau, established in 1897 under Sir Edward Henry, Azizul Haque, and Hem Chandra Bose?",
            "London", "Calcutta (Kolkata)", "Paris", "New York", 1,
            "The world's first Fingerprint Bureau opened at Writers' Buildings in Calcutta on 12 June 1897.", "National Crime Records Bureau")

        // --- GENERAL KNOWLEDGE & CURRENT AFFAIRS ---
        add("General Knowledge", "International Organizations", cGk, DifficultyLevel.EASY,
            "Where is the headquarters of the International Court of Justice (ICJ) located?",
            "Geneva", "New York", "The Hague", "Vienna", 2,
            "The ICJ is seated at the Peace Palace in The Hague, Netherlands.", "United Nations")
        add("General Knowledge", "Awards", cGk, DifficultyLevel.MEDIUM,
            "Which country awards the Abel Prize, widely regarded as the Nobel equivalent in Mathematics?",
            "Sweden", "Norway", "Switzerland", "United Kingdom", 1,
            "The Abel Prize is awarded annually by the King of Norway through the Norwegian Academy of Science and Letters.", "AbelPrize.no")
        add("General Knowledge", "National Symbols", cGk, DifficultyLevel.EASY,
            "Which aquatic animal is designated as the National Aquatic Animal of India?",
            "Olive Ridley Turtle", "Ganges River Dolphin", "Dugong", "Gharial", 1,
            "The Ganges River Dolphin (Platanista gangetica) was declared India's National Aquatic Animal in 2009.", "MoEFCC India")
        add("General Knowledge", "World Capitals", cGk, DifficultyLevel.MEDIUM,
            "Which city is the administrative capital of Australia?",
            "Sydney", "Melbourne", "Canberra", "Brisbane", 2,
            "Canberra was purpose-built in 1913 as a compromise capital between Sydney and Melbourne.", "Parliament of Australia")
        add("Current Affairs", "Space Milestones", cGk, DifficultyLevel.EASY,
            "Which country became the first nation to soft-land a spacecraft near the lunar south pole with Chandrayaan-3?",
            "United States", "China", "India", "Japan", 2,
            "ISRO's Chandrayaan-3 Vikram lander touched down near the lunar south pole on 23 August 2023 (National Space Day).", "ISRO")
        add("Current Affairs", "Global Summits", cGk, DifficultyLevel.MEDIUM,
            "Which regional union became a permanent member of the G20 during India's 2023 New Delhi Presidency?",
            "ASEAN", "African Union", "Arab League", "MERCOSUR", 1,
            "The 55-member African Union was inducted as a permanent G20 member at the September 2023 summit.", "Ministry of External Affairs")

        // --- TECHNOLOGY, COMPUTER & MOBILE ---
        add("Computer Science and Technology", "Fundamentals", cTech, DifficultyLevel.EASY,
            "In computing, what does HTTP stand for?",
            "HyperText Transfer Protocol", "High Transmission Text Process", "Hyperlink Terminal Transport Protocol", "Host Transfer Tool Protocol", 0,
            "HTTP is the foundational application-layer protocol of the World Wide Web.", "W3C / RFC 9110")
        add("Computer", "Architecture", cTech, DifficultyLevel.MEDIUM,
            "Who proposed the stored-program computer architecture where data and instructions share memory?",
            "Alan Turing", "John von Neumann", "Charles Babbage", "Claude Shannon", 1,
            "The Von Neumann architecture (1945) underpins almost all modern general-purpose computers.", "IEEE Computer Society")
        add("Mobile", "Operating Systems", cTech, DifficultyLevel.EASY,
            "Which Linux-kernel-based mobile operating system was acquired by Google in 2005?",
            "Symbian", "Android", "Tizen", "Sailfish OS", 1,
            "Google acquired Android Inc. in July 2005 and unveiled the Open Handset Alliance in 2007.", "Android Open Source Project")
        add("Artificial Intelligence", "Deep Learning", cTech, DifficultyLevel.MEDIUM,
            "Which landmark 2017 research paper introduced the Transformer architecture?",
            "ImageNet Classification", "Attention Is All You Need", "Playing Atari with Deep RL", "Generative Adversarial Nets", 1,
            "Vaswani et al. (2017) introduced self-attention Transformers, enabling modern large language models.", "NeurIPS 2017")
        add("Cryptography and Secret Ciphers", "Algorithms", cTech, DifficultyLevel.HARD,
            "Which symmetric block cipher was selected by NIST in 2001 as the Advanced Encryption Standard (AES)?",
            "Twofish", "Rijndael", "Blowfish", "Serpent", 1,
            "Belgian cryptographers Joan Daemen and Vincent Rijmen designed Rijndael, standardized as FIPS 197 (AES).", "NIST")

        // --- SCIENCE, SPACE & ENVIRONMENT ---
        add("General Science", "Biology", cSci, DifficultyLevel.EASY,
            "Which organelle is popularly called the 'powerhouse of the cell' because it synthesizes ATP?",
            "Ribosome", "Golgi apparatus", "Mitochondrion", "Lysosome", 2,
            "Mitochondria generate most of the cell's adenosine triphosphate (ATP) through cellular respiration.", "NCERT Biology")
        add("Physics, Chemistry and Biology", "Chemistry", cSci, DifficultyLevel.EASY,
            "Which chemical element has the symbol 'W' on the Periodic Table?",
            "Silver", "Tungsten", "Tin", "Mercury", 1,
            "Tungsten's symbol W comes from its mineral name Wolfram (wolframite).", "IUPAC")
        add("Physics, Chemistry and Biology", "Physics", cSci, DifficultyLevel.MEDIUM,
            "Which phenomenon explains why the daytime sky appears blue on Earth?",
            "Total internal reflection", "Rayleigh scattering", "Doppler shift", "Photoelectric effect", 1,
            "Atmospheric gases scatter shorter blue wavelengths of sunlight much more strongly than longer red wavelengths.", "NCERT Physics")
        add("Space and Astronomy", "Solar System", cSci, DifficultyLevel.EASY,
            "Which planet in our solar system rotates on its side with an axial tilt of about 98 degrees?",
            "Saturn", "Uranus", "Neptune", "Venus", 1,
            "Uranus has an extreme axial tilt of 97.77°, causing extreme 42-year polar seasons.", "NASA Solar System Exploration")
        add("Space and Astronomy", "ISRO Missions", cSci, DifficultyLevel.MEDIUM,
            "What is the name of India's first dedicated solar observatory positioned at the Sun-Earth L1 Lagrange point?",
            "AstroSat", "Aditya-L1", "XPoSat", "Gaganyaan", 1,
            "Aditya-L1 was launched on 2 September 2023 and entered a halo orbit around L1 in January 2024.", "ISRO")
        add("Environment and Agriculture", "Ecology", cSci, DifficultyLevel.MEDIUM,
            "Which international treaty signed in 1987 successfully phased out ozone-depleting CFCs?",
            "Kyoto Protocol", "Montreal Protocol", "Basel Convention", "Ramsar Convention", 1,
            "The Montreal Protocol is widely regarded as the most successful global environmental agreement.", "UNEP")

        // --- MATHEMATICS & LOGIC ---
        add("Mathematics", "Number Theory", cMath, DifficultyLevel.EASY,
            "Which is the only even prime number?",
            "0", "2", "4", "6", 1,
            "2 is divisible only by 1 and itself; every larger even integer is divisible by 2.", "Elementary Number Theory")
        add("Mathematics", "Indian Mathematicians", cMath, DifficultyLevel.MEDIUM,
            "1729 is famously known as the Hardy–Ramanujan number because it is the smallest number expressible as:",
            "Sum of two squares in two ways", "Sum of two positive cubes in two different ways", "Product of three consecutive primes", "A palindromic prime", 1,
            "1729 = 1³ + 12³ = 9³ + 10³, famously remarked upon by Srinivasa Ramanujan to G.H. Hardy.", "Royal Society Archives")
        add("Logic Puzzles and Paradoxes", "Probability", cMath, DifficultyLevel.HARD,
            "In the classic Monty Hall problem with 3 doors, what is your probability of winning if you switch doors?",
            "1/3", "1/2", "2/3", "3/4", 2,
            "Switching wins whenever your initial choice was a goat, which happens with probability 2/3.", "American Statistician")

        // --- MYTHOLOGY & FOLKLORE ---
        add("Norse Mythology", "Deities & Artifacts", cMyth, DifficultyLevel.EASY,
            "What is the name of the enchanted hammer wielded by the Norse god Thor?",
            "Gungnir", "Mjölnir", "Stormbreaker", "Gram", 1,
            "Mjölnir was forged by the dwarven brothers Brokkr and Sindri as Thor's thunder-wielding hammer.", "Prose Edda")
        add("Greek and Roman Deities", "Olympians", cMyth, DifficultyLevel.EASY,
            "Who is the Greek goddess of wisdom, strategic warfare, and handicrafts, patron of Athens?",
            "Hera", "Artemis", "Athena", "Aphrodite", 2,
            "Athena emerged fully armored from Zeus's forehead and gifted the olive tree to Athens.", "Hesiod's Theogony")
        add("Egyptian Gods and Afterlife", "Mythology", cMyth, DifficultyLevel.MEDIUM,
            "Which jackal-headed Egyptian god oversaw mummification and the weighing of the heart?",
            "Horus", "Osiris", "Anubis", "Thoth", 2,
            "Anubis guided souls to the Hall of Two Truths where the heart was weighed against Ma'at's feather.", "Book of the Dead")

        // --- BUSINESS, ECONOMICS & LIFESTYLE ---
        add("Behavioral Economics", "Cognitive Concepts", cBiz, DifficultyLevel.MEDIUM,
            "Which psychologist and economist co-developed Prospect Theory and won the 2002 Nobel Prize in Economics?",
            "Milton Friedman", "Daniel Kahneman", "John Maynard Keynes", "Adam Smith", 1,
            "Daniel Kahneman (with Amos Tversky) showed that people weigh losses more heavily than equivalent gains.", "NobelPrize.org")
        add("Cryptocurrency and Blockchain Basics", "Fundamentals", cBiz, DifficultyLevel.EASY,
            "Under what pseudonym was the original 2008 Bitcoin whitepaper published?",
            "Vitalik Buterin", "Satoshi Nakamoto", "Hal Finney", "Nick Szabo", 1,
            "Satoshi Nakamoto published 'Bitcoin: A Peer-to-Peer Electronic Cash System' in October 2008.", "Bitcoin Whitepaper")
        add("Tea Varieties and Ceremonies", "Indian Tea", cBiz, DifficultyLevel.MEDIUM,
            "Which Indian tea was the very first Indian product to receive a Geographical Indication (GI) tag in 2004?",
            "Assam CTC Tea", "Darjeeling Tea", "Nilgiri Tea", "Kangra Tea", 1,
            "Darjeeling Tea from West Bengal became India's first GI-tagged product in 2004–05.", "GI Registry of India")

        // --- SPORTS, ENTERTAINMENT & HOBBIES ---
        add("Sports", "Olympics", cSport, DifficultyLevel.EASY,
            "Who became the first Indian track-and-field athlete to win an Olympic gold medal?",
            "Abhinav Bindra", "Neeraj Chopra", "Milkha Singh", "P.V. Sindhu", 1,
            "Neeraj Chopra won javelin throw gold at the Tokyo 2020 Olympics with a throw of 87.58 m.", "International Olympic Committee")
        add("Sports", "Cricket", cSport, DifficultyLevel.EASY,
            "Who scored the first-ever double century (200*) in Men's One Day International cricket?",
            "Virender Sehwag", "Rohit Sharma", "Sachin Tendulkar", "Chris Gayle", 2,
            "Sachin Tendulkar scored 200* off 147 balls against South Africa in Gwalior on 24 February 2010.", "ICC Records")
        add("Chess Openings, Tactics, and Endgames", "Tactics", cSport, DifficultyLevel.MEDIUM,
            "In chess, what is the French term for a special pawn capture immediately after an opponent's two-square pawn advance?",
            "Zugzwang", "Fianchetto", "En passant", "Gambit", 2,
            "En passant ('in passing') allows a pawn on the 5th rank to capture an adjacent enemy pawn that just moved two squares.", "FIDE Laws of Chess")
        add("Movies and Entertainment", "Indian Cinema", cSport, DifficultyLevel.MEDIUM,
            "Which Indian filmmaker received an Honorary Academy Award (Oscar) in 1992 for lifetime achievement?",
            "Raj Kapoor", "Satyajit Ray", "Guru Dutt", "Bimal Roy", 1,
            "Master director Satyajit Ray (Pather Panchali) received the Honorary Oscar in 1992.", "Academy of Motion Picture Arts and Sciences")

        return list
    }
}
