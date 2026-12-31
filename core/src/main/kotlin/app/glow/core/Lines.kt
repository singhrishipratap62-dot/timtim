package app.glow.core

enum class LineTag { ANY, EXAM, WORK, NIGHT, LOW, LOCK, BUDGET, FEED }

data class Line(val text: String, val tag: LineTag)

/** How the mascot talks. The rest of the interface follows the phone's language instead. */
enum class Talk(val id: String) {
    HINGLISH("hinglish"), ENGLISH("english");

    companion object { fun byId(id: String?): Talk = entries.firstOrNull { it.id == id } ?: HINGLISH }
}

/**
 * What the mascot says on the block screen. All written for this app.
 *
 * Tone: a funny friend, never an insult. No line may shame someone for paying, skipping an ad or
 * taking a break, and none may mention looks, family money, marks or caste. "%d" is the glow score.
 * The mascot is a jugnu and speaks of itself in the masculine ("raha hoon"), always.
 */
object Lines {
    private fun of(tag: LineTag, vararg t: String) = t.map { Line(it, tag) }

    private val hinglish: List<Line> =
        of(
            LineTag.ANY,
            "Bas ek reel? Pichhli baar bhi yahi bola tha.",
            "Glow %d%% pe hai. Thoda bacha ke rakhte hain?",
            "Ungli apne aap yahan aa gayi, na?",
            "Main yahin hoon. App thodi der mein bhi yahin rahega.",
            "Kya dekhne aaye the? Yaad nahi? Same.",
            "Feed khatam nahi hoti. Din ho jaata hai.",
            "Paani piya aaj? Pehle woh.",
            "Do minute khidki ke bahar dekh lo. Free hai, HD hai.",
            "Scroll baad mein. Pehle woh kaam jo dimaag mein ghoom raha hai.",
            "Tumne khud mujhe yahan khada kiya tha. Main toh bas duty pe hoon.",
            "Notification nahi aayi thi. Check kar liya maine.",
            "Ek lambi saans. Phir decide karte hain.",
            "Yeh app itna bhi interesting nahi hai. Tum ho.",
            "Phone neeche, chai upar.",
            "Trend kal tak purana ho jaayega. Tumhara kaam nahi.",
            "Shaam ko dekh lena, abhi roshni bachao.",
            "Thumb ko bhi chhutti chahiye.",
            "Kisi dost ko call kar lo. Asli wali baat-cheet.",
            "Algorithm ko thoda miss karne do tumhe.",
            "Yahan tak aaye ho toh stretch hi kar lo.",
            "Bore ho rahe ho? Achha hai. Ideas wahin se aate hain.",
        ) + of(
            LineTag.EXAM,
            "Ek chapter, phir ek chai. Deal?",
            "Mock test mein reels ka section nahi aata.",
            "Jo topic taal rahe ho, wahi khol lo. Bas 10 minute.",
            "Formula sheet bhi scroll hoti hai, waise.",
            "Aaj ke 25 minute, exam wale din ka sukoon.",
            "NCERT ko bhi thoda screen time do.",
            "Pichhle saal ke paper ka ek sawaal. Bas ek.",
            "Revision chhota rakho, par rakho.",
            "Doubt likh lo, phir solve karte hain.",
            "Library mode on. Main chup, tum shuru.",
            "Ek page padh ke wapas aana. Main ginta hoon.",
            "Syllabus bada hai, par aaj ka hissa chhota hai.",
        ) + of(
            LineTag.WORK,
            "Woh mail abhi bhi draft mein hai.",
            "Ek task tick karo, phir break mazedaar lagega.",
            "Deadline scroll nahi karti, seedha aati hai.",
            "25 minute bina tab badle. Try karein?",
            "Laptop khula hai, dimaag bhi khol lete hain.",
            "Meeting se pehle ke 10 minute sone jaise hain.",
            "Kaam ka sabse mushkil hissa: shuru karna. Chalo.",
            "Pehle kaam ka done, phir feed ka fun.",
        ) + of(
            LineTag.NIGHT,
            "Raat ho gayi. Dono ki battery charge karte hain.",
            "Neend wali reel sabse achhi hoti hai. Aankhein band karke.",
            "Subah wala tum, abhi wale tum ko thank you bolega.",
            "Itni raat ko sirf main chamakta hoon. Tum so jao.",
            "Takiya bula raha hai. Seen pe mat chhodo.",
            "Aaj ke liye itna kaafi hai. Good night.",
        ) + of(
            LineTag.LOW,
            "Sirf %d%% roshni bachi hai. Ek focus session se wapas aa jaunga.",
            "Thoda dhundhla ho gaya hoon. 25 minute de do?",
            "Glow %d%%. Low hai, khatam nahi.",
            "Andhera thoda zyada ho gaya. Chalo wapas jalte hain.",
            "Abhi tim ho raha hai, tim-tim nahi. Madad karo.",
            "Din abhi baaki hai. Yahan se bhi sambhal jaayega.",
        ) + of(
            LineTag.LOCK,
            "Lock tumne lagaya tha. Matlab baat zaroori thi.",
            "Yeh waqt tumne apne liye bachaya tha.",
            "Thodi der aur. Main ginti rakh raha hoon.",
            "Lock chal raha hai. Bahar sab theek hai.",
            "Itna door aa gaye ho. Aaram se poora karte hain.",
            "Focus lock on. Duniya wait kar legi.",
        ) + of(
            LineTag.BUDGET,
            "Aaj ka budget poora. Kal naya milega.",
            "Aaj ka kota khatam. Ab roshni bachate hain.",
            "Limit tumne chuni thi. Main bas yaad dila raha hoon.",
            "Itna screen time kaafi tha. Ab thoda real time.",
        ) + of(
            LineTag.FEED,
            "Yeh gali band hai. Baaki app mein aaram se ghoomo.",
            "Message dekhne aaye the na? Woh khula hai.",
            "Swipe karne ko kuch nahi hai yahan. Sirf main hoon.",
            "Agli video bhi pichhli jaisi hi thi.",
            "Yeh feed kabhi khatam nahi hoti, toh maine hi khatam kar di.",
            "Jo dhoondhne aaye the, woh search mein milega.",
            "Ek aur video, phir ek ghanta. Yeh kahani suni hui hai.",
        )

    /** Written on their own, not translated line by line: a joke rarely survives that. */
    private val english: List<Line> =
        of(
            LineTag.ANY,
            "Just one reel? That's what we said last time.",
            "Glow is at %d%%. Shall we save some of it?",
            "Your thumb came here on its own, didn't it?",
            "I'm staying right here. So is the app. It can wait.",
            "What did you come here for? Can't remember? Same.",
            "The feed never ends. The day does.",
            "Had any water today? That first.",
            "Look out of the window for two minutes. It's free, and it's in HD.",
            "Scroll later. First, the thing that's been on your mind.",
            "You put me on this door yourself. I'm only doing my job.",
            "There was no notification. I checked.",
            "One long breath. Then we decide.",
            "This app isn't that interesting. You are.",
            "Phone down, chai up.",
            "Today's trend is old by tomorrow. Your work isn't.",
            "Watch it this evening. Let's save the light for now.",
            "Thumbs need a day off too.",
            "Call a friend instead. A real conversation.",
            "Let the algorithm miss you for a bit.",
            "Since you're here, how about a stretch?",
            "Bored? Good. That's where ideas come from.",
        ) + of(
            LineTag.EXAM,
            "One chapter, then one chai. Deal?",
            "There's no reels section in the mock test.",
            "Open the topic you've been avoiding. Just 10 minutes.",
            "You can scroll a formula sheet too, you know.",
            "25 minutes today, a calmer exam day later.",
            "Give your textbook some screen time as well.",
            "One question from last year's paper. Just one.",
            "Keep the revision short, but keep it.",
            "Write the doubt down. Then we solve it.",
            "Library mode on. I'll be quiet, you begin.",
            "Read one page and come back. I'm counting.",
            "The syllabus is big. Today's part of it is small.",
        ) + of(
            LineTag.WORK,
            "That mail is still in your drafts.",
            "Tick off one task. The break feels better after.",
            "Deadlines don't scroll. They come straight at you.",
            "25 minutes without changing tabs. Shall we try?",
            "The laptop is open. Let's open the mind too.",
            "Ten minutes before a meeting are pure gold.",
            "The hardest part of work is starting. Come on.",
            "First the work gets done, then the feed gets fun.",
        ) + of(
            LineTag.NIGHT,
            "It's late. Let's both charge our batteries.",
            "The best show right now is sleep. Eyes closed.",
            "Morning you will thank tonight's you.",
            "Only fireflies glow this late. Go to sleep.",
            "Your pillow is calling. Don't leave it on seen.",
            "That's enough for today. Good night.",
        ) + of(
            LineTag.LOW,
            "Only %d%% of my light is left. One focus session brings me back.",
            "I've gone a little dim. Can you spare 25 minutes?",
            "Glow %d%%. Low, but not over.",
            "It's getting dark in here. Let's light it up again.",
            "I'm more of a flicker than a glow today. Help me out?",
            "The day isn't over. We can still turn it around.",
        ) + of(
            LineTag.LOCK,
            "You set this lock. So it must have mattered.",
            "You saved this time for yourself.",
            "A little longer. I'm keeping count.",
            "The lock is running. All is well outside.",
            "You've come this far. Let's finish it calmly.",
            "Focus lock on. The world can wait.",
        ) + of(
            LineTag.BUDGET,
            "Today's time is used up. You get a new one tomorrow.",
            "That was today's share. Let's keep the light we have.",
            "You picked this limit. I'm only reminding you.",
            "That was enough screen time. Now some real time.",
        ) + of(
            LineTag.FEED,
            "This lane is closed. The rest of the app is all yours.",
            "You came for a message, right? That part is open.",
            "Nothing to swipe here. Only me.",
            "The next video was just like the last one.",
            "This feed never ends, so I ended it for you.",
            "Whatever you came to find, search will find it.",
            "One more video, then one more hour. We know that story.",
        )

    fun all(talk: Talk): List<Line> = if (talk == Talk.ENGLISH) english else hinglish

    /** Lines that fit the moment, most specific first, plus the general ones. */
    fun candidates(talk: Talk, goal: Goal, stage: GlowStage, hour: Int, reason: BlockReason): List<Line> {
        val tags = buildSet {
            if (reason == BlockReason.FOCUS_LOCK) add(LineTag.LOCK)
            if (reason == BlockReason.BUDGET_SPENT) add(LineTag.BUDGET)
            if (reason == BlockReason.SHORT_FEED) add(LineTag.FEED)
            if (hour >= 23 || hour < 5) add(LineTag.NIGHT)
            if (stage == GlowStage.DIM || stage == GlowStage.EMBER) add(LineTag.LOW)
            when (goal) {
                Goal.EXAM -> add(LineTag.EXAM)
                Goal.WORK -> add(LineTag.WORK)
                Goal.LESS_SCROLL -> Unit
            }
            // The general lines are about closing the whole app, which is not what happens to a feed
            if (reason != BlockReason.FOCUS_LOCK && reason != BlockReason.SHORT_FEED) add(LineTag.ANY)
        }
        return all(talk).filter { it.tag in tags }
    }

    /** Picks a line using [seed] (any number), avoiding the texts in [recent]. */
    fun pick(talk: Talk, goal: Goal, stage: GlowStage, hour: Int, reason: BlockReason, score: Int, recent: List<String>, seed: Long): Line {
        val fit = candidates(talk, goal, stage, hour, reason)
        val fresh = fit.filter { it.text !in recent }.ifEmpty { fit }
        return fresh[Math.floorMod(seed, fresh.size.toLong()).toInt()]
    }

    fun render(line: Line, score: Int): String =
        line.text.replace("%d", score.toString()).replace("%%", "%")

    /** Typed during the free slow unlock. Calm and true, not a punishment. */
    fun typingSentences(talk: Talk): List<String> = if (talk == Talk.ENGLISH) listOf(
        "I chose these five minutes on purpose",
        "Five minutes and then back to my own things",
        "I know why I want to open this app right now",
    ) else listOf(
        "Yeh paanch minute maine soch samajh kar chune hain",
        "Paanch minute, phir wapas apne kaam par",
        "Mujhe pata hai yeh app abhi kyun kholna hai",
    )

    /** What the mascot says about itself on the home page. */
    fun mood(talk: Talk, stage: GlowStage): String = if (talk == Talk.ENGLISH) when (stage) {
        GlowStage.BRIGHT -> "Full glow. Keep it just like this."
        GlowStage.STEADY -> "Going well."
        GlowStage.FLICKER -> "I'm flickering a bit. Keep an eye on me."
        GlowStage.DIM -> "My light is getting low, friend."
        GlowStage.EMBER -> "Just one spark left. We start again tomorrow."
    } else when (stage) {
        GlowStage.BRIGHT -> "Poori roshni. Aise hi chalte raho."
        GlowStage.STEADY -> "Achha chal raha hai."
        GlowStage.FLICKER -> "Thoda jhilmila raha hoon. Dekh lena."
        GlowStage.DIM -> "Roshni kam ho rahi hai yaar."
        GlowStage.EMBER -> "Bas ek chingaari bachi hai. Kal phir se."
    }

    fun breathe(talk: Talk, inward: Boolean): String =
        if (talk == Talk.ENGLISH) (if (inward) "Breathe in" else "Breathe out") else (if (inward) "Saans andar" else "Saans bahar")

    /** Under the countdown of a running session. */
    fun running(talk: Talk): String = if (talk == Talk.ENGLISH) "Phone down. You've got this." else "Phone neeche, kaam upar."

    fun shareTitle(talk: Talk): String = if (talk == Talk.ENGLISH) "Today's glow" else "Aaj ka glow"
}

enum class Goal(val id: String) {
    EXAM("exam"), WORK("work"), LESS_SCROLL("less_scroll");

    companion object { fun byId(id: String?): Goal = entries.firstOrNull { it.id == id } ?: LESS_SCROLL }
}
