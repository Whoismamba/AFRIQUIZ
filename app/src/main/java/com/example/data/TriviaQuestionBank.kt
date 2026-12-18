package com.example.data

import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.ScoreBreakdown
import com.example.model.ShuffledQuestion
import com.example.model.TriviaCategory
import com.example.model.TriviaQuestion
import kotlin.math.min
import kotlin.random.Random

object QuizEngine {
    const val QUESTIONS_PER_ROUND = 10
    const val QUESTION_TIME_SEC = 20
    const val BASE_POINTS = 100
    const val TIME_BONUS_PER_SEC = 5
    const val STREAK_BONUS_STEP = 25
    const val MAX_STREAK_MULTIPLIER = 5

    fun buildSessionQuestions(
        mode: GameMode,
        category: TriviaCategory?,
        dailyDateKey: String,
        random: Random = Random.Default
    ): List<ShuffledQuestion> {
        return when (mode) {
            GameMode.DAILY_CHALLENGE -> {
                val seed = dailyDateKey.hashCode().toLong()
                val seededRandom = Random(seed)
                val picked = TriviaQuestionBank.allQuestions
                    .shuffled(seededRandom)
                    .take(QUESTIONS_PER_ROUND)
                picked.map { shuffleOptions(it, seededRandom) }
            }
            GameMode.CATEGORY -> {
                val pool = if (category != null) {
                    TriviaQuestionBank.questionsFor(category)
                } else {
                    TriviaQuestionBank.allQuestions
                }
                pool.shuffled(random)
                    .take(QUESTIONS_PER_ROUND)
                    .map { shuffleOptions(it, random) }
            }
            GameMode.QUICK_PLAY -> {
                TriviaQuestionBank.allQuestions
                    .shuffled(random)
                    .take(QUESTIONS_PER_ROUND)
                    .map { shuffleOptions(it, random) }
            }
        }
    }

    fun shuffleOptions(question: TriviaQuestion, random: Random = Random.Default): ShuffledQuestion {
        val correctText = question.options[question.correctIndex]
        val shuffled = question.options.shuffled(random)
        val newCorrectIndex = shuffled.indexOf(correctText)
        return ShuffledQuestion(
            id = question.id,
            category = question.category,
            prompt = question.prompt,
            options = shuffled,
            correctIndex = newCorrectIndex,
            explanation = question.explanation,
            difficulty = question.difficulty
        )
    }

    fun calculateScore(isCorrect: Boolean, timeLeftSec: Int, newStreak: Int): ScoreBreakdown {
        if (!isCorrect) return ScoreBreakdown(0, 0, 0)
        val clampedTime = timeLeftSec.coerceIn(0, QUESTION_TIME_SEC)
        val timeBonus = clampedTime * TIME_BONUS_PER_SEC
        val streakSteps = if (newStreak >= 2) min(newStreak - 1, MAX_STREAK_MULTIPLIER) else 0
        val streakBonus = streakSteps * STREAK_BONUS_STEP
        return ScoreBreakdown(
            basePoints = BASE_POINTS,
            timeBonus = timeBonus,
            streakBonus = streakBonus
        )
    }
}

object TriviaQuestionBank {

    fun questionsFor(category: TriviaCategory): List<TriviaQuestion> =
        allQuestions.filter { it.category == category }

    fun countFor(category: TriviaCategory): Int =
        allQuestions.count { it.category == category }

    val allQuestions: List<TriviaQuestion> = listOf(
        // ==================== AFRICAN HISTORY (10) ====================
        TriviaQuestion(
            id = "hist_1",
            category = TriviaCategory.HISTORY,
            prompt = "Which 14th-century ruler of the Mali Empire became legendary for his 1324 pilgrimage to Mecca?",
            options = listOf("Mansa Musa", "Sundiata Keita", "Askia Muhammad", "Sonni Ali"),
            correctIndex = 0,
            explanation = "Mansa Musa ruled the Mali Empire at its height and put Timbuktu and Mali prominently on medieval world maps.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "hist_2",
            category = TriviaCategory.HISTORY,
            prompt = "In 1957, which country became the first sub-Saharan African nation to gain independence from British colonial rule?",
            options = listOf("Ghana", "Nigeria", "Kenya", "Tanzania"),
            correctIndex = 0,
            explanation = "Led by Kwame Nkrumah, Ghana (formerly the Gold Coast) achieved independence on March 6, 1957.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "hist_3",
            category = TriviaCategory.HISTORY,
            prompt = "The monumental dry-stone ruins of Great Zimbabwe were built between the 11th and 15th centuries by ancestors of which people?",
            options = listOf("Shona", "Zulu", "Yoruba", "Amhara"),
            correctIndex = 0,
            explanation = "Great Zimbabwe served as the royal capital of a thriving Shona trading kingdom linked to the Swahili coast.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "hist_4",
            category = TriviaCategory.HISTORY,
            prompt = "At which 1896 battle did Ethiopian forces under Emperor Menelik II defeat an invading Italian army?",
            options = listOf("Battle of Adwa", "Battle of Isandlwana", "Battle of Omdurman", "Battle of Mai Ceu"),
            correctIndex = 0,
            explanation = "Ethiopia's decisive victory at Adwa secured its sovereignty and inspired anti-colonial movements worldwide.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "hist_5",
            category = TriviaCategory.HISTORY,
            prompt = "Queen Nzinga Mbande fiercely resisted Portuguese colonization in the 17th century while ruling which kingdoms?",
            options = listOf("Ndongo and Matamba", "Kush and Aksum", "Benin and Oyo", "Buganda and Bunyoro"),
            correctIndex = 0,
            explanation = "Queen Nzinga ruled Ndongo and Matamba in present-day Angola and is celebrated as a master strategist and diplomat.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "hist_6",
            category = TriviaCategory.HISTORY,
            prompt = "Which ancient Malian city housed the famed Sankore Madrasah and hundreds of thousands of medieval manuscripts?",
            options = listOf("Timbuktu", "Gao", "Djenné", "Kumbi Saleh"),
            correctIndex = 0,
            explanation = "Timbuktu flourished as a premier center of Islamic scholarship, astronomy, law, and poetry in West Africa.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "hist_7",
            category = TriviaCategory.HISTORY,
            prompt = "Who served as the first democratically elected Prime Minister of the Republic of the Congo in 1960?",
            options = listOf("Patrice Lumumba", "Thomas Sankara", "Julius Nyerere", "Jomo Kenyatta"),
            correctIndex = 0,
            explanation = "Patrice Lumumba became the Congo's first prime minister upon independence on June 30, 1960.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "hist_8",
            category = TriviaCategory.HISTORY,
            prompt = "Which ancient East African kingdom minted its own gold, silver, and bronze coins and erected tall stone stelae?",
            options = listOf("Kingdom of Aksum", "Songhai Empire", "Kingdom of Kongo", "Bornu Empire"),
            correctIndex = 0,
            explanation = "Centered in northern Ethiopia and Eritrea, Aksum was a major maritime power trading with Rome and India.",
            difficulty = Difficulty.HARD
        ),
        TriviaQuestion(
            id = "hist_9",
            category = TriviaCategory.HISTORY,
            prompt = "Thomas Sankara renamed Upper Volta to Burkina Faso in 1984. What does 'Burkina Faso' mean?",
            options = listOf("Land of Upright People", "Land of Golden Rivers", "Home of the Sun", "Union of Free Nations"),
            correctIndex = 0,
            explanation = "'Burkina' (Mossi) means upright/honest and 'Faso' (Dioula) means homeland or fatherland.",
            difficulty = Difficulty.HARD
        ),
        TriviaQuestion(
            id = "hist_10",
            category = TriviaCategory.HISTORY,
            prompt = "The famous bronze plaques of the Edo people adorned the royal palace of which pre-colonial kingdom?",
            options = listOf("Kingdom of Benin", "Ashanti Empire", "Kingdom of Dahomey", "Kanem-Bornu"),
            correctIndex = 0,
            explanation = "Master brass-casters of the Kingdom of Benin (in modern-day Nigeria) crafted intricate plaques chronicling court history.",
            difficulty = Difficulty.EASY
        ),

        // ==================== GEOGRAPHY (10) ====================
        TriviaQuestion(
            id = "geo_1",
            category = TriviaCategory.GEOGRAPHY,
            prompt = "Which country is the largest in Africa by total land area?",
            options = listOf("Algeria", "Democratic Republic of the Congo", "Sudan", "Libya"),
            correctIndex = 0,
            explanation = "Covering roughly 2.38 million square kilometers, Algeria became Africa's largest nation by area in 2011.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "geo_2",
            category = TriviaCategory.GEOGRAPHY,
            prompt = "Mount Kilimanjaro, Africa's highest mountain, is located in which country?",
            options = listOf("Tanzania", "Kenya", "Uganda", "Ethiopia"),
            correctIndex = 0,
            explanation = "Kilimanjaro rises to 5,895 meters in northeastern Tanzania near the Kenyan border.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "geo_3",
            category = TriviaCategory.GEOGRAPHY,
            prompt = "Victoria Falls, known locally as Mosi-oa-Tunya ('The Smoke That Thunders'), lies on the border between which two countries?",
            options = listOf("Zambia and Zimbabwe", "Botswana and Namibia", "Malawi and Mozambique", "Angola and Zambia"),
            correctIndex = 0,
            explanation = "Located along the Zambezi River, Victoria Falls straddles the border of Zambia and Zimbabwe.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "geo_4",
            category = TriviaCategory.GEOGRAPHY,
            prompt = "Which African country is completely surrounded by a single other country (South Africa)?",
            options = listOf("Lesotho", "Eswatini", "Botswana", "Malawi"),
            correctIndex = 0,
            explanation = "Lesotho is an enclave completely encircled by South Africa and is nicknamed the 'Kingdom in the Sky'.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "geo_5",
            category = TriviaCategory.GEOGRAPHY,
            prompt = "Which is Africa's deepest lake and the second-deepest freshwater lake in the world?",
            options = listOf("Lake Tanganyika", "Lake Victoria", "Lake Malawi", "Lake Turkana"),
            correctIndex = 0,
            explanation = "Lake Tanganyika reaches depths of 1,470 meters along the western branch of the East African Rift.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "geo_6",
            category = TriviaCategory.GEOGRAPHY,
            prompt = "The Okavango Delta, one of the world's largest inland deltas, empties into the Kalahari Basin in which nation?",
            options = listOf("Botswana", "Namibia", "Mozambique", "Zambia"),
            correctIndex = 0,
            explanation = "The Okavango River spreads across northern Botswana, sustaining rich seasonal wetlands without reaching the sea.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "geo_7",
            category = TriviaCategory.GEOGRAPHY,
            prompt = "Which island nation off East Africa is the smallest African country by land area?",
            options = listOf("Seychelles", "Mauritius", "Comoros", "Cabo Verde"),
            correctIndex = 0,
            explanation = "Seychelles spans about 459 square kilometers across 115 islands in the Indian Ocean.",
            difficulty = Difficulty.HARD
        ),
        TriviaQuestion(
            id = "geo_8",
            category = TriviaCategory.GEOGRAPHY,
            prompt = "Which major African river crosses the Equator twice as it arcs through Central Africa?",
            options = listOf("Congo River", "Niger River", "Zambezi River", "Orange River"),
            correctIndex = 0,
            explanation = "The Congo River bends northward across the Equator and curves southward back across it before reaching the Atlantic.",
            difficulty = Difficulty.HARD
        ),
        TriviaQuestion(
            id = "geo_9",
            category = TriviaCategory.GEOGRAPHY,
            prompt = "The Atlas Mountains stretch across which three North African countries?",
            options = listOf("Morocco, Algeria, and Tunisia", "Egypt, Libya, and Sudan", "Morocco, Mauritania, and Mali", "Algeria, Niger, and Chad"),
            correctIndex = 0,
            explanation = "The Atlas range spans about 2,500 km across Morocco, Algeria, and Tunisia, peaking at Jebel Toubkal.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "geo_10",
            category = TriviaCategory.GEOGRAPHY,
            prompt = "What is the capital city of Morocco?",
            options = listOf("Rabat", "Casablanca", "Marrakesh", "Fez"),
            correctIndex = 0,
            explanation = "While Casablanca is Morocco's largest city, Rabat on the Atlantic coast is the nation's capital.",
            difficulty = Difficulty.EASY
        ),

        // ==================== FOOTBALL (10) ====================
        TriviaQuestion(
            id = "foot_1",
            category = TriviaCategory.FOOTBALL,
            prompt = "Which national team has won the most Africa Cup of Nations (AFCON) titles with seven championships?",
            options = listOf("Egypt", "Cameroon", "Ghana", "Nigeria"),
            correctIndex = 0,
            explanation = "Egypt's Pharaohs hold the all-time AFCON record with 7 titles, including a historic three-peat (2006, 2008, 2010).",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "foot_2",
            category = TriviaCategory.FOOTBALL,
            prompt = "Who became the first and so far only African player to win the Ballon d'Or in 1995?",
            options = listOf("George Weah", "Samuel Eto'o", "Didier Drogba", "Roger Milla"),
            correctIndex = 0,
            explanation = "Liberian striker George Weah won the 1995 Ballon d'Or and later served as President of Liberia.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "foot_3",
            category = TriviaCategory.FOOTBALL,
            prompt = "Which African country made history at the 2022 FIFA World Cup by becoming the first to reach the semi-finals?",
            options = listOf("Morocco", "Senegal", "Ghana", "Cameroon"),
            correctIndex = 0,
            explanation = "Morocco's Atlas Lions defeated Belgium, Spain, and Portugal on their unforgettable run to the 2022 semi-finals.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "foot_4",
            category = TriviaCategory.FOOTBALL,
            prompt = "Which nation hosted and won the 2023 Africa Cup of Nations (played in early 2024)?",
            options = listOf("Ivory Coast", "Nigeria", "Senegal", "South Africa"),
            correctIndex = 0,
            explanation = "Côte d'Ivoire staged a dramatic comeback in the tournament and beat Nigeria 2-1 in the Abidjan final.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "foot_5",
            category = TriviaCategory.FOOTBALL,
            prompt = "Cameroonian striker Samuel Eto'o holds the all-time scoring record in AFCON history with how many goals?",
            options = listOf("18 goals", "12 goals", "24 goals", "15 goals"),
            correctIndex = 0,
            explanation = "Samuel Eto'o scored 18 goals across six AFCON tournaments between 2000 and 2010.",
            difficulty = Difficulty.HARD
        ),
        TriviaQuestion(
            id = "foot_6",
            category = TriviaCategory.FOOTBALL,
            prompt = "Which club holds the record for the most CAF Champions League titles?",
            options = listOf("Al Ahly (Egypt)", "TP Mazembe (DR Congo)", "Espérance de Tunis (Tunisia)", "Zamalek (Egypt)"),
            correctIndex = 0,
            explanation = "Cairo powerhouse Al Ahly leads Africa with over a dozen CAF Champions League trophies.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "foot_7",
            category = TriviaCategory.FOOTBALL,
            prompt = "Who famously celebrated his 1990 World Cup goals for Cameroon by dancing at the corner flag?",
            options = listOf("Roger Milla", "Abedi Pele", "Nwankwo Kanu", "Rashidi Yekini"),
            correctIndex = 0,
            explanation = "At age 38, Roger Milla scored four goals at Italia '90 and pioneered the iconic corner-flag makossa dance.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "foot_8",
            category = TriviaCategory.FOOTBALL,
            prompt = "Which Senegalese forward scored the winning penalty in the 2021 AFCON final against Egypt?",
            options = listOf("Sadio Mané", "Kalidou Koulibaly", "Ismaïla Sarr", "Edouard Mendy"),
            correctIndex = 0,
            explanation = "Sadio Mané converted the decisive spot-kick in Yaoundé to deliver Senegal's first-ever AFCON crown.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "foot_9",
            category = TriviaCategory.FOOTBALL,
            prompt = "Which Nigerian women's national team holds the record for the most Women's Africa Cup of Nations titles?",
            options = listOf("Super Falcons", "Banyana Banyana", "Black Queens", "Indomitable Lionesses"),
            correctIndex = 0,
            explanation = "Nigeria's Super Falcons have dominated women's African football with double-digit WAFCON championships.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "foot_10",
            category = TriviaCategory.FOOTBALL,
            prompt = "In 1996, which African country stunned Brazil and Argentina to win the Olympic men's football gold medal?",
            options = listOf("Nigeria", "Cameroon", "Ghana", "Egypt"),
            correctIndex = 0,
            explanation = "Nigeria's 'Dream Team' won Olympic gold at Atlanta 1996, followed by Cameroon winning gold in Sydney 2000.",
            difficulty = Difficulty.MEDIUM
        ),

        // ==================== MUSIC (10) ====================
        TriviaQuestion(
            id = "mus_1",
            category = TriviaCategory.MUSIC,
            prompt = "Which Nigerian multi-instrumentalist and activist pioneered the Afrobeat genre in the late 1960s and 1970s?",
            options = listOf("Fela Kuti", "King Sunny Adé", "Ebenezer Obey", "Hugh Masekela"),
            correctIndex = 0,
            explanation = "Fela Anikulapo Kuti fused Yoruba rhythms, jazz, funk, and highlife with politically charged lyrics to create Afrobeat.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "mus_2",
            category = TriviaCategory.MUSIC,
            prompt = "South African singer Miriam Makeba, famous for 'Pata Pata', was affectionately known around the world as what?",
            options = listOf("Mama Africa", "Queen of Highlife", "Voice of the Sahel", "Lady of Soul"),
            correctIndex = 0,
            explanation = "Grammy-winning vocalist and civil rights activist Miriam Makeba earned the enduring title 'Mama Africa'.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "mus_3",
            category = TriviaCategory.MUSIC,
            prompt = "Amapiano, characterized by its deep log-drum basslines and jazzy piano chords, originated in which country?",
            options = listOf("South Africa", "Nigeria", "Ghana", "Kenya"),
            correctIndex = 0,
            explanation = "Amapiano emerged in South African townships around Gauteng in the 2010s before sweeping global dance charts.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "mus_4",
            category = TriviaCategory.MUSIC,
            prompt = "Which Beninese singer-songwriter has won five Grammy Awards and collaborated with icons from Alicia Keys to Philip Glass?",
            options = listOf("Angélique Kidjo", "Oumou Sangaré", "Fatoumata Diawara", "Cesária Évora"),
            correctIndex = 0,
            explanation = "Angélique Kidjo is one of Africa's most acclaimed global ambassadors, celebrated for her powerhouse voice and activism.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "mus_5",
            category = TriviaCategory.MUSIC,
            prompt = "Which Senegalese superstar helped popularize the percussion-driven 'mbalax' sound worldwide?",
            options = listOf("Youssou N'Dour", "Salif Keita", "Ali Farka Touré", "Baaba Maal"),
            correctIndex = 0,
            explanation = "Youssou N'Dour fused traditional Sabar drumming with pop, rock, and soul to bring Senegalese mbalax to global stages.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "mus_6",
            category = TriviaCategory.MUSIC,
            prompt = "Which Nigerian artist won the 2021 Grammy Award for Best Global Music Album with 'Twice as Tall'?",
            options = listOf("Burna Boy", "Wizkid", "Davido", "Tems"),
            correctIndex = 0,
            explanation = "Burna Boy's 'Twice as Tall' earned Best Global Music Album, marking a milestone for contemporary Afrobeats.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "mus_7",
            category = TriviaCategory.MUSIC,
            prompt = "Soukous, a joyful guitar-driven dance music genre, evolved from rumba primarily in which two neighboring countries?",
            options = listOf("DR Congo and Republic of the Congo", "Ghana and Togo", "Ethiopia and Eritrea", "Tanzania and Uganda"),
            correctIndex = 0,
            explanation = "Kinshasa and Brazzaville birthed Congolese rumba and soukous, shaping guitar styles across the continent.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "mus_8",
            category = TriviaCategory.MUSIC,
            prompt = "Which South African DJ and producer won a Grammy in 2022 for Best Dance/Electronic Album with 'Subconsciously'?",
            options = listOf("Black Coffee", "Master KG", "Kabza De Small", "DJ Maphorisa"),
            correctIndex = 0,
            explanation = "Black Coffee became the first African artist to win Best Dance/Electronic Album at the Grammy Awards.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "mus_9",
            category = TriviaCategory.MUSIC,
            prompt = "Highlife, blending Akan rhythms with brass and guitar melodies, originated along the coast of which country?",
            options = listOf("Ghana", "Senegal", "Cameroon", "Zimbabwe"),
            correctIndex = 0,
            explanation = "Highlife began in Ghana in the early 20th century and deeply influenced West African popular music.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "mus_10",
            category = TriviaCategory.MUSIC,
            prompt = "Known as the 'Golden Voice of Africa', which Malian singer rose from noble Keita lineage to become an Afro-pop pioneer?",
            options = listOf("Salif Keita", "Toumani Diabaté", "Rokia Traoré", "Vieux Farka Touré"),
            correctIndex = 0,
            explanation = "Salif Keita broke social taboos to become a musician and pioneered electric Manding pop in Bamako and Paris.",
            difficulty = Difficulty.HARD
        ),

        // ==================== ENTERTAINMENT (10) ====================
        TriviaQuestion(
            id = "ent_1",
            category = TriviaCategory.ENTERTAINMENT,
            prompt = "What nickname is used globally for Nigeria's massive film industry, one of the largest producers of movies in the world?",
            options = listOf("Nollywood", "Ghallywood", "Riverwood", "Kannywood"),
            correctIndex = 0,
            explanation = "Nollywood produces thousands of films annually and reaches audiences across Africa and the global diaspora.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "ent_2",
            category = TriviaCategory.ENTERTAINMENT,
            prompt = "Which Kenyan-Mexican actress won the Academy Award for Best Supporting Actress for her role in '12 Years a Slave'?",
            options = listOf("Lupita Nyong'o", "Danai Gurira", "Thuso Mbedu", "Genevieve Nnaji"),
            correctIndex = 0,
            explanation = "Raised in Kenya, Lupita Nyong'o won the 2014 Oscar and later starred in 'Black Panther' and 'Us'.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "ent_3",
            category = TriviaCategory.ENTERTAINMENT,
            prompt = "Who wrote the landmark 1958 novel 'Things Fall Apart', one of the most widely read books in African literature?",
            options = listOf("Chinua Achebe", "Wole Soyinka", "Ngũgĩ wa Thiong'o", "Ben Okri"),
            correctIndex = 0,
            explanation = "Nigerian author Chinua Achebe's debut novel tells the story of Okonkwo in pre-colonial and colonial Igboland.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "ent_4",
            category = TriviaCategory.ENTERTAINMENT,
            prompt = "In 1986, which Nigerian playwright and poet became the first African laureate of the Nobel Prize in Literature?",
            options = listOf("Wole Soyinka", "Naguib Mahfouz", "Nadine Gordimer", "Abdulrazak Gurnah"),
            correctIndex = 0,
            explanation = "Wole Soyinka won the 1986 Nobel Prize in Literature, followed by Egypt's Naguib Mahfouz in 1988.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "ent_5",
            category = TriviaCategory.ENTERTAINMENT,
            prompt = "South African comedian Trevor Noah chronicled his childhood under apartheid in which bestselling 2016 memoir?",
            options = listOf("Born a Crime", "Long Walk to Freedom", "Cry, the Beloved Country", "My Traitor's Heart"),
            correctIndex = 0,
            explanation = "'Born a Crime' tells Trevor Noah's story growing up in South Africa with humor and heartfelt detail.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "ent_6",
            category = TriviaCategory.ENTERTAINMENT,
            prompt = "Which South African film won the Academy Award for Best Foreign Language Film in 2006?",
            options = listOf("Tsotsi", "District 9", "Sarafina!", "Yesterday"),
            correctIndex = 0,
            explanation = "Directed by Gavin Hood and based on Athol Fugard's novel, 'Tsotsi' won South Africa's first Foreign Language Oscar.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "ent_7",
            category = TriviaCategory.ENTERTAINMENT,
            prompt = "FESPACO, Africa's largest and oldest biennial film festival, has been hosted since 1969 in which city?",
            options = listOf("Ouagadougou, Burkina Faso", "Dakar, Senegal", "Cairo, Egypt", "Nairobi, Kenya"),
            correctIndex = 0,
            explanation = "Ouagadougou hosts FESPACO every two years, celebrating African cinema with the prestigious Étalon d'or de Yennenga.",
            difficulty = Difficulty.HARD
        ),
        TriviaQuestion(
            id = "ent_8",
            category = TriviaCategory.ENTERTAINMENT,
            prompt = "Which real South African language was spoken in the Marvel film 'Black Panther' as the official tongue of Wakanda?",
            options = listOf("Xhosa", "Swahili", "Yoruba", "Amharic"),
            correctIndex = 0,
            explanation = "Actor John Kani suggested using his native isiXhosa, and Chadwick Boseman learned Xhosa dialogue for T'Challa.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "ent_9",
            category = TriviaCategory.ENTERTAINMENT,
            prompt = "Chimamanda Ngozi Adichie wrote 'Half of a Yellow Sun' and which bestselling 2013 novel about migration and identity?",
            options = listOf("Americanah", "Homegoing", "Stay with Me", "Purple Hibiscus"),
            correctIndex = 0,
            explanation = "'Americanah' follows Ifemelu and Obinze across Nigeria, the United States, and the United Kingdom.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "ent_10",
            category = TriviaCategory.ENTERTAINMENT,
            prompt = "Ousmane Sembène, often hailed as the 'Father of African Cinema', directed the 1966 classic 'Black Girl' from which country?",
            options = listOf("Senegal", "Mali", "Tunisia", "Cameroon"),
            correctIndex = 0,
            explanation = "Senegalese filmmaker and novelist Ousmane Sembène directed 'La Noire de...' (Black Girl), a landmark of African cinema.",
            difficulty = Difficulty.HARD
        ),

        // ==================== CULTURE (10) ====================
        TriviaQuestion(
            id = "cult_1",
            category = TriviaCategory.CULTURE,
            prompt = "Handwoven Kente cloth, famous for its vibrant symbolic patterns, originates with the Ashanti and Ewe peoples of which nation?",
            options = listOf("Ghana", "Kenya", "Ethiopia", "Morocco"),
            correctIndex = 0,
            explanation = "Every color and geometric pattern in Ghanaian Kente cloth carries a distinct proverb or historical meaning.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "cult_2",
            category = TriviaCategory.CULTURE,
            prompt = "Injera, a spongy sourdough flatbread made from nutrient-rich teff flour, is a staple dish in which region?",
            options = listOf("Ethiopia and Eritrea", "Nigeria and Ghana", "Morocco and Tunisia", "South Africa and Zimbabwe"),
            correctIndex = 0,
            explanation = "Injera serves as both plate and utensil for rich stews (wat) across Ethiopian and Eritrean cuisine.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "cult_3",
            category = TriviaCategory.CULTURE,
            prompt = "What is the Southern African humanist philosophy often summarized as 'I am because we are'?",
            options = listOf("Ubuntu", "Harambee", "Ujamaa", "Teranga"),
            correctIndex = 0,
            explanation = "Ubuntu emphasizes shared humanity, compassion, and community interconnectedness.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "cult_4",
            category = TriviaCategory.CULTURE,
            prompt = "Which iconic West African goblet-shaped hand drum is traditionally carved from hardwood and topped with goatskin?",
            options = listOf("Djembe", "Mbira", "Kora", "Talking Drum"),
            correctIndex = 0,
            explanation = "Originating in the Mandinka tradition of West Africa, the djembe produces deep bass, open tone, and crisp slap sounds.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "cult_5",
            category = TriviaCategory.CULTURE,
            prompt = "In East Africa, the Maasai people are renowned for wearing checked or striped cloth wraps known by what name?",
            options = listOf("Shuka", "Boubou", "Dashiki", "Kanga"),
            correctIndex = 0,
            explanation = "Maasai shukas—often vivid red, blue, or plaid—are iconic symbols of pastoralist heritage in Kenya and Tanzania.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "cult_6",
            category = TriviaCategory.CULTURE,
            prompt = "Adinkra symbols, such as 'Gye Nyame' and 'Sankofa', come from which cultural tradition?",
            options = listOf("Akan (Ghana)", "Yoruba (Nigeria)", "Zulu (South Africa)", "Berber (Morocco)"),
            correctIndex = 0,
            explanation = "Sankofa ('go back and fetch it') is an Akan Adinkra symbol teaching the wisdom of learning from the past.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "cult_7",
            category = TriviaCategory.CULTURE,
            prompt = "Which 21-string West African bridge-harp is traditionally played by griot storytellers (jali)?",
            options = listOf("Kora", "Kalimba", "Balafon", "Oud"),
            correctIndex = 0,
            explanation = "Built from a large calabash gourd and rosewood neck, the kora accompanies oral history across Mali, Senegal, and Guinea.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "cult_8",
            category = TriviaCategory.CULTURE,
            prompt = "The Senegalese cultural value of 'Teranga' translates most closely to what virtue?",
            options = listOf("Warm hospitality", "Fearless courage", "Musical mastery", "Agricultural wisdom"),
            correctIndex = 0,
            explanation = "Teranga embodies generosity, respect, and welcoming guests—even lending Senegal's national football team its nickname, Lions of Teranga.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "cult_9",
            category = TriviaCategory.CULTURE,
            prompt = "In Swahili, the common Kenyan national motto 'Harambee' literally means what?",
            options = listOf("Let us all pull together", "Peace and prosperity", "Land of the rising sun", "Forward ever"),
            correctIndex = 0,
            explanation = "Harambee represents community self-help and collective action for public good.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "cult_10",
            category = TriviaCategory.CULTURE,
            prompt = "Which West African spiced tomato-and-pepper rice dish sparks a famous friendly culinary rivalry across the region?",
            options = listOf("Jollof rice", "Thieboudienne", "Waakye", "Fufu"),
            correctIndex = 0,
            explanation = "Inspired by Senegambian thieboudienne, Jollof rice is fiercely celebrated across Nigeria, Ghana, Senegal, and beyond.",
            difficulty = Difficulty.EASY
        ),

        // ==================== GENERAL KNOWLEDGE (10) ====================
        TriviaQuestion(
            id = "gen_1",
            category = TriviaCategory.GENERAL,
            prompt = "How many sovereign countries in Africa are recognized as member states of the United Nations?",
            options = listOf("54", "48", "58", "50"),
            correctIndex = 0,
            explanation = "Africa has 54 UN-recognized sovereign nations—more than any other continent on Earth.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "gen_2",
            category = TriviaCategory.GENERAL,
            prompt = "Which city serves as the headquarters of the African Union (AU)?",
            options = listOf("Addis Ababa", "Nairobi", "Cairo", "Abuja"),
            correctIndex = 0,
            explanation = "The African Union headquarters is located in Addis Ababa, Ethiopia—the same city where the OAU was founded in 1963.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "gen_3",
            category = TriviaCategory.GENERAL,
            prompt = "Which African country is the most populous on the continent, with over 220 million residents?",
            options = listOf("Nigeria", "Ethiopia", "Egypt", "South Africa"),
            correctIndex = 0,
            explanation = "Nigeria is Africa's most populous nation, followed by Ethiopia and Egypt.",
            difficulty = Difficulty.EASY
        ),
        TriviaQuestion(
            id = "gen_4",
            category = TriviaCategory.GENERAL,
            prompt = "South Africa is unique in having three capital cities. Which city serves as its legislative capital (home of Parliament)?",
            options = listOf("Cape Town", "Pretoria", "Bloemfontein", "Johannesburg"),
            correctIndex = 0,
            explanation = "Cape Town is the legislative capital, Pretoria is the executive capital, and Bloemfontein is the judicial capital.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "gen_5",
            category = TriviaCategory.GENERAL,
            prompt = "What is the official currency of Kenya, Tanzania, and Uganda (each using its own national version)?",
            options = listOf("Shilling", "Franc", "Pound", "Kwacha"),
            correctIndex = 0,
            explanation = "Kenya, Tanzania, Uganda, and Somalia all use the Shilling, reflecting shared East African economic history.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "gen_6",
            category = TriviaCategory.GENERAL,
            prompt = "Founded in 859 CE in Morocco, Al-Qarawiyyin is recognized by UNESCO as the oldest continually operating what?",
            options = listOf("University", "Observatory", "Railway station", "Botanical garden"),
            correctIndex = 0,
            explanation = "Founded by Fatima al-Fihri in Fez, Morocco, Al-Qarawiyyin is celebrated as the world's oldest continuously operating university.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "gen_7",
            category = TriviaCategory.GENERAL,
            prompt = "Which Kenyan environmentalist became the first African woman to win the Nobel Peace Prize in 2004?",
            options = listOf("Wangari Maathai", "Ellen Johnson Sirleaf", "Ngozi Okonjo-Iweala", "Leymah Gbowee"),
            correctIndex = 0,
            explanation = "Wangari Maathai founded the Green Belt Movement, planting tens of millions of trees across Kenya.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "gen_8",
            category = TriviaCategory.GENERAL,
            prompt = "Which African country became the first on the continent to elect a female head of state in modern times (2005)?",
            options = listOf("Liberia", "Rwanda", "Tanzania", "Namibia"),
            correctIndex = 0,
            explanation = "Ellen Johnson Sirleaf was elected President of Liberia in 2005 and won the Nobel Peace Prize in 2011.",
            difficulty = Difficulty.MEDIUM
        ),
        TriviaQuestion(
            id = "gen_9",
            category = TriviaCategory.GENERAL,
            prompt = "Which East African country is home to the world's highest share of women in national parliament?",
            options = listOf("Rwanda", "Kenya", "Uganda", "Mauritius"),
            correctIndex = 0,
            explanation = "Rwanda consistently leads the world in female parliamentary representation, exceeding 60% in its Chamber of Deputies.",
            difficulty = Difficulty.HARD
        ),
        TriviaQuestion(
            id = "gen_10",
            category = TriviaCategory.GENERAL,
            prompt = "Which iconic Kenyan capital city is the only major metropolis in the world with a full wildlife national park inside its borders?",
            options = listOf("Nairobi", "Kigali", "Gaborone", "Kampala"),
            correctIndex = 0,
            explanation = "Nairobi National Park sits just kilometers from downtown Nairobi, home to lions, giraffes, and rhinos.",
            difficulty = Difficulty.EASY
        )
    )
}
