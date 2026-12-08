package com.example.data.model

data class TopicItem(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val categoryId: String,
    val categoryNameEn: String,
    val keywords: List<String> = emptyList()
)

data class TopicCategory(
    val id: String,
    val numberLabel: String,
    val titleEn: String,
    val titleBn: String,
    val iconKey: String,
    val accentHex: Long,
    val topics: List<TopicItem>
)

object TopicCatalog {
    private fun cat(
        id: String,
        num: String,
        titleEn: String,
        titleBn: String,
        iconKey: String,
        accentHex: Long,
        items: List<Pair<String, String>>
    ): TopicCategory {
        val topicItems = items.mapIndexed { idx, (en, bn) ->
            TopicItem(
                id = "${id}_$idx",
                nameEn = en,
                nameBn = bn,
                categoryId = id,
                categoryNameEn = titleEn,
                keywords = (en.split(" ", ",", "-", "&", "(", ")") + bn.split(" ", ",", "-", "(", ")"))
                    .map { it.trim().lowercase() }
                    .filter { it.length >= 2 }
            )
        }
        return TopicCategory(id, num, titleEn, titleBn, iconKey, accentHex, topicItems)
    }

    val categories: List<TopicCategory> = listOf(
        cat(
            id = "india_geo",
            num = "01",
            titleEn = "India, Geography & States",
            titleBn = "ভারত পরিচিতি, ভূগোল ও রাজ্যসমূহ",
            iconKey = "public",
            accentHex = 0xFF38BDF8,
            items = listOf(
                "Geography" to "ভূগোল",
                "All Indian States" to "ভারতের সকল রাজ্য ও কেন্দ্রশাসিত অঞ্চল",
                "River" to "ভারত ও বিশ্বের নদ-নদী",
                "Sea" to "সাগর ও মহাসাগর",
                "Vexillology" to "পতাকা সংক্রান্ত বিদ্যা",
                "Heraldry and Coats of Arms" to "বংশীয় প্রতীক"
            )
        ),
        cat(
            id = "history",
            num = "02",
            titleEn = "History & Indian Independence",
            titleBn = "ইতিহাস ও ভারতের স্বাধীনতা সংগ্রাম",
            iconKey = "history_edu",
            accentHex = 0xFFF59E0B,
            items = listOf(
                "Indian and World History" to "ভারত ও বিশ্বের ইতিহাস",
                "Indian Independence" to "ভারতের স্বাধীনতা সংগ্রাম",
                "Numismatics" to "মুদ্রা ও নোট সংগ্রহ",
                "Philately" to "ডাকটিকিট সংগ্রহ",
                "Genealogy and Family Trees" to "বংশলতিকা"
            )
        ),
        cat(
            id = "art_culture",
            num = "03",
            titleEn = "Art, Culture, Temples & Literature",
            titleBn = "শিল্প, সংস্কৃতি, মন্দির ও সাহিত্য",
            iconKey = "temple_hindu",
            accentHex = 0xFFEC4899,
            items = listOf(
                "Art and Culture" to "শিল্প ও সংস্কৃতি",
                "Temple" to "ভারত ও বিশ্বের বিখ্যাত মন্দির ও স্থাপত্য",
                "Literature" to "সাহিত্য",
                "Etiquette and Table Manners Around the World" to "বিভিন্ন দেশের আদবকায়দা"
            )
        ),
        cat(
            id = "gk_current",
            num = "04",
            titleEn = "General Knowledge & Current Affairs",
            titleBn = "সাধারণ জ্ঞান ও সাম্প্রতিক বিষয়",
            iconKey = "lightbulb",
            accentHex = 0xFFF5C542,
            items = listOf(
                "General Knowledge" to "সাধারণ জ্ঞান",
                "Current Affairs" to "সাম্প্রতিক ঘটনাবলী"
            )
        ),
        cat(
            id = "defence_polity",
            num = "05",
            titleEn = "Defence, Polity & Govt. Bodies",
            titleBn = "প্রতিরক্ষা, সংবিধান ও সরকারি সংস্থা",
            iconKey = "gavel",
            accentHex = 0xFF10B981,
            items = listOf(
                "Indian Constitution" to "ভারতীয় সংবিধান",
                "Defence and Armed Forces" to "প্রতিরক্ষা ও সশস্ত্র বাহিনী",
                "BRO - Border Roads Organisation" to "সীমান্ত সড়ক সংস্থা",
                "Indian Railways" to "ভারতীয় রেলওয়ে",
                "Forensic Science and Fingerprinting" to "ফরেনসিক সায়েন্স",
                "Famous Unsolved Mysteries and Cold Cases" to "অমীমাংসিত রহস্য",
                "Legal Latin Terms" to "আইনি ল্যাটিন শব্দ",
                "Famous Heists and Art Thefts" to "বিখ্যাত চুরি ও ডাকাতি",
                "Maritime Law and Piracy Codes" to "সমুদ্র আইন",
                "Espionage Techniques and Spycraft" to "গুপ্তচরবৃত্তি",
                "Copyright, Trademarks, and Patents" to "কপিরাইট ও পেটেন্ট",
                "Famous Courtroom Trials" to "বিখ্যাত মামলা",
                "Criminology and Criminal Profiling" to "অপরাধবিজ্ঞান"
            )
        ),
        cat(
            id = "tech_comp",
            num = "06",
            titleEn = "Technology, Computer & Mobile",
            titleBn = "প্রযুক্তি, কম্পিউটার ও মোবাইল",
            iconKey = "memory",
            accentHex = 0xFF06B6D4,
            items = listOf(
                "Computer Science and Technology" to "কম্পিউটার সায়েন্স ও প্রযুক্তি",
                "Computer" to "কম্পিউটার হার্ডওয়্যার, সফটওয়্যার ও ইতিহাস",
                "Mobile" to "মোবাইল প্রযুক্তি, স্মার্টফোন ও অপারেটিং সিস্টেম",
                "Artificial Intelligence" to "কৃত্রিম বুদ্ধিমত্তা বা AI",
                "Cryptography and Secret Ciphers" to "গোপন সংকেত ও ক্রিপ্টোগ্রাফি"
            )
        ),
        cat(
            id = "engineering",
            num = "07",
            titleEn = "Engineering & Automobile",
            titleBn = "ইঞ্জিনিয়ারিং ও অটোমোবাইল",
            iconKey = "engineering",
            accentHex = 0xFFF97316,
            items = listOf(
                "Automobile Engineering" to "অটোমোবাইল ইঞ্জিনিয়ারিং",
                "Automobile" to "গাড়ি, বাইক ও অটোমোবাইল ব্র্যান্ড",
                "Mechanical, Civil and Electrical Engineering" to "মেকানিক্যাল, সিভিল ও ইলেকট্রিক্যাল ইঞ্জিনিয়ারিং"
            )
        ),
        cat(
            id = "science_space",
            num = "08",
            titleEn = "Science, Space & Environment",
            titleBn = "বিজ্ঞান, মহাকাশ ও পরিবেশ",
            iconKey = "rocket_launch",
            accentHex = 0xFF8B5CF6,
            items = listOf(
                "General Science" to "সাধারণ বিজ্ঞান",
                "Physics, Chemistry and Biology" to "পদার্থ, রসায়ন ও জীববিজ্ঞান",
                "Space and Astronomy" to "মহাকাশ ও জ্যোতির্বিজ্ঞান",
                "Environment and Agriculture" to "পরিবেশ ও কৃষি",
                "Optical Illusions and Visual Perception" to "দৃষ্টিভ্রম"
            )
        ),
        cat(
            id = "math_logic",
            num = "09",
            titleEn = "Mathematics & Logic",
            titleBn = "গণিত ও যুক্তিবিদ্যা",
            iconKey = "calculate",
            accentHex = 0xFF14B8A6,
            items = listOf(
                "Mathematics" to "গণিত",
                "Logic Puzzles and Paradoxes" to "লজিক পাজল ও প্যারাডক্স",
                "Game Theory in Business" to "গেম থিওরি"
            )
        ),
        cat(
            id = "mythology",
            num = "10",
            titleEn = "Mythology & Folklore",
            titleBn = "পুরাণ ও লোককথা",
            iconKey = "auto_stories",
            accentHex = 0xFFA855F7,
            items = listOf(
                "Cryptids and Urban Legends" to "রহস্যময় প্রাণী ও লোককথা",
                "Norse Mythology" to "নর্স পুরাণ",
                "Greek and Roman Deities" to "গ্রিক ও রোমান দেব-দেবী",
                "Japanese Yokai and Folklore" to "জাপানি লোককথা",
                "Egyptian Gods and Afterlife" to "মিশরীয় দেবতা",
                "Arthurian Legends" to "কিং আর্থারের কাহিনী",
                "Celtic Folklore and Fairies" to "সেল্টিক লোককথা",
                "Mythological Creatures and Monsters" to "পৌরাণিক প্রাণী",
                "Creation Myths from Different Cultures" to "সৃষ্টিতত্ত্বের পুরাণ",
                "Slavic Folklore" to "স্লাভিক লোককথা"
            )
        ),
        cat(
            id = "psych_phil",
            num = "11",
            titleEn = "Psychology, Philosophy & Linguistics",
            titleBn = "মনোবিজ্ঞান, দর্শন ও ভাষা",
            iconKey = "psychology",
            accentHex = 0xFF6366F1,
            items = listOf(
                "Cognitive Biases and Logical Fallacies" to "মানসিক পক্ষপাত ও যুক্তির ত্রুটি",
                "Dream Interpretation and Sleep Cycles" to "স্বপ্ন ও ঘুমের চক্র",
                "Famous Psychological Experiments" to "বিখ্যাত মনস্তাত্ত্বিক পরীক্ষা",
                "Body Language and Non-Verbal Cues" to "শারীরিক ভাষা বা বডি ল্যাঙ্গুয়েজ",
                "Personality Archetypes and Traits" to "ব্যক্তিত্বের ধরন",
                "Phobias and Manias" to "ফোবিয়া বা ভীতি",
                "Color Psychology" to "রঙের মনস্তত্ত্ব",
                "Memory Techniques and Mnemonics" to "স্মৃতিশক্তি বাড়ানোর কৌশল",
                "Emotional Intelligence" to "আবেগীয় বুদ্ধিমত্তা",
                "Developmental Psychology Milestones" to "মানব বিকাশের মনস্তত্ত্ব",
                "Stoicism and Ancient Philosophies" to "স্টোয়িসিজম ও প্রাচীন দর্শন",
                "Famous Thought Experiments" to "বিখ্যাত থট এক্সপেরিমেন্ট (ট্রলি প্রবলেম)",
                "Existentialism" to "অস্তিত্ববাদ",
                "Bioethics and Medical Dilemmas" to "চিকিৎসা নৈতিকতা",
                "Eastern Philosophy" to "প্রাচ্য দর্শন - তাওবাদ, জেন, কনফুসিয়াস",
                "Utilitarianism vs. Deontology" to "উপযোগবাদ বনাম কর্তব্যবাদ",
                "Famous Philosophical Quotes" to "বিখ্যাত দার্শনিক উক্তি",
                "Aesthetics and the Philosophy of Beauty" to "নন্দনতত্ত্ব",
                "Epistemology" to "জ্ঞানতত্ত্ব",
                "Etymology of Everyday Words" to "শব্দের উৎপত্তি",
                "Untranslatable Words from Around the World" to "অনুবাদ অযোগ্য শব্দ",
                "Idioms and Their Origins" to "বাগধারা ও তার উৎস",
                "Palindromes, Anagrams, and Wordplay" to "শব্দের খেলা",
                "Constructed Languages" to "কৃত্রিম ভাষা বা Conlangs",
                "Sign Languages and Deaf Culture" to "ইশারা ভাষা",
                "Rare and Obsolete English Words" to "বিরল ইংরেজি শব্দ",
                "Collective Nouns for Animals" to "প্রাণীদের সমষ্টিবাচক নাম",
                "Loanwords and Linguistic Borrowing" to "অন্য ভাষা থেকে আসা শব্দ",
                "Punctuation Marks and Typography" to "বিরাম চিহ্ন ও টাইপোগ্রাফি"
            )
        ),
        cat(
            id = "business_life",
            num = "12",
            titleEn = "Business, Economics & Lifestyle",
            titleBn = "ব্যবসা, অর্থনীতি ও লাইফস্টাইল",
            iconKey = "business_center",
            accentHex = 0xFFEAB308,
            items = listOf(
                "Behavioral Economics" to "আচরণগত অর্থনীতি",
                "Famous Brand Logos and Slogans" to "বিখ্যাত ব্র্যান্ডের লোগো ও স্লোগান",
                "Cryptocurrency and Blockchain Basics" to "ক্রিপ্টোকারেন্সি ও ব্লকচেইন",
                "Supply Chain and Logistics" to "সাপ্লাই চেইন ও লজিস্টিকস",
                "Startup Unicorns and Venture Capital" to "স্টার্টআপ ও ভেঞ্চার ক্যাপিটাল",
                "Economic Theories and Paradoxes" to "অর্থনৈতিক তত্ত্ব",
                "Advertising Campaigns That Changed Marketing" to "বিখ্যাত বিজ্ঞাপন",
                "Personal Finance and Investing Terms" to "ব্যক্তিগত অর্থ ও বিনিয়োগ",
                "Mergers and Acquisitions" to "কোম্পানি অধিগ্রহণ",
                "World Cheeses and Dairy" to "বিশ্বের বিভিন্ন চিজ",
                "Herbs, Spices, and Seasonings" to "মসলা ও ভেষজ",
                "Coffee Brewing Methods and Beans" to "কফি তৈরির পদ্ধতি",
                "Tea Varieties and Ceremonies" to "চায়ের ধরন",
                "Culinary Knife Cuts and Cooking Techniques" to "রান্নার কৌশল",
                "Street Food Around the World" to "বিশ্বের স্ট্রিট ফুড",
                "Artisanal Breads and Baking" to "বেকারি ও রুটি",
                "Chocolate Making and Cacao Varieties" to "চকলেট ও কোকো",
                "Edible Flowers and Foraging" to "ভোজ্য ফুল",
                "Fermented Foods and Pickling" to "ফার্মেন্টেড খাবার ও আচার",
                "Sneaker Culture and Streetwear" to "স্নিকার ও স্ট্রিটওয়্যার ফ্যাশন",
                "Perfume Notes and Fragrance Families" to "পারফিউম ও সুগন্ধি",
                "Interior Design Styles" to "ইন্টেরিয়র ডিজাইন",
                "Horology and Luxury Watches" to "বিলাসবহুল ঘড়ি",
                "Textile Weaves and Fabric Types" to "কাপড় ও বুনন",
                "Graphic Design Principles and Color Theory" to "গ্রাফিক ডিজাইন",
                "Gemstones and Jewelry Cuts" to "রত্নপাথর ও গয়না",
                "Origami and Paper Folding" to "অরিগামি বা কাগজের শিল্প",
                "Gardening and Indoor Houseplants" to "বাগান ও ইনডোর প্ল্যান্ট",
                "Minimalism and Decluttering Methods" to "মিনিমালিজম",
                "Survival Skills and Bushcraft" to "জঙ্গলে টিকে থাকার কৌশল",
                "Superstitions and Lucky Charms" to "কুসংস্কার ও লাকি চার্ম"
            )
        ),
        cat(
            id = "sports_hobbies",
            num = "13",
            titleEn = "Sports, Entertainment & Hobbies",
            titleBn = "খেলাধুলা, বিনোদন ও শখ",
            iconKey = "sports_esports",
            accentHex = 0xFF22C55E,
            items = listOf(
                "Sports" to "খেলাধুলা",
                "Movies and Entertainment" to "সিনেমা ও বিনোদন",
                "Chess Openings, Tactics, and Endgames" to "দাবার চাল ও কৌশল",
                "Classic Board Games and Strategy" to "বোর্ড গেম",
                "Magic Tricks and Illusions" to "জাদুবিদ্যা",
                "Crossword Puzzle Clues and Trivia" to "শব্দজট",
                "Rubik's Cube and Twisty Puzzles" to "রুবিকস কিউব",
                "Poker Hands and Card Game Rules" to "তাসের খেলা",
                "Tabletop Role-Playing Games (TTRPGs)" to "টেবিলটপ আরপিজি গেমস",
                "Jigsaw Puzzle History and Records" to "জিগস পাজল",
                "Geocaching and Treasure Hunting" to "গুপ্তধন খোঁজা বা জিওক্যাশিং",
                "Amateur Radio (Ham Radio) Codes" to "হ্যাম রেডিও কোড",
                "Circus Arts and Acrobatics" to "সার্কাস ও অ্যাক্রোব্যাটিক্স",
                "Custom Topics" to "নিজের পছন্দমতো যেকোনো বিষয়"
            )
        )
    )

    val allTopics: List<TopicItem> = categories.flatMap { it.topics }

    fun search(query: String): List<TopicItem> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allTopics
        return allTopics.filter { item ->
            item.nameEn.lowercase().contains(q) ||
                item.nameBn.lowercase().contains(q) ||
                item.categoryNameEn.lowercase().contains(q) ||
                item.keywords.any { it.contains(q) }
        }
    }
}
