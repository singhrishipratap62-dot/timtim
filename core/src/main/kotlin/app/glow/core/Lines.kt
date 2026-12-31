package app.glow.core

enum class LineTag { ANY, EXAM, WORK, NIGHT, LOW, LOCK, BUDGET, FEED }

data class Line(val text: String, val tag: LineTag)

/**
 * What the mascot says on the block screen. All written for this app.
 *
 * Tone: a funny friend, never an insult. No line may shame someone for paying, skipping an ad or
 * taking a break, and none may mention looks, family money, marks or caste. "%d" is the glow score.
 * The mascot is a jugnu and speaks of itself in the masculine ("raha hoon"), always.
 */
object Lines {
    private fun of(tag: LineTag, vararg t: String) = t.map { Line(it, tag) }

    val all: List<Line> =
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

    /** Lines that fit the moment, most specific first, plus the general ones. */
    fun candidates(goal: Goal, stage: GlowStage, hour: Int, reason: BlockReason): List<Line> {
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
        return all.filter { it.tag in tags }
    }

    /** Picks a line using [seed] (any number), avoiding the texts in [recent]. */
    fun pick(goal: Goal, stage: GlowStage, hour: Int, reason: BlockReason, score: Int, recent: List<String>, seed: Long): Line {
        val fit = candidates(goal, stage, hour, reason)
        val fresh = fit.filter { it.text !in recent }.ifEmpty { fit }
        return fresh[Math.floorMod(seed, fresh.size.toLong()).toInt()]
    }

    fun render(line: Line, score: Int): String =
        line.text.replace("%d", score.toString()).replace("%%", "%")

    /** Typed during the free slow unlock. Calm and true, not a punishment. */
    val typingSentences = listOf(
        "Yeh paanch minute maine soch samajh kar chune hain",
        "Paanch minute, phir wapas apne kaam par",
        "Mujhe pata hai yeh app abhi kyun kholna hai",
    )
}

enum class Goal(val id: String) {
    EXAM("exam"), WORK("work"), LESS_SCROLL("less_scroll");

    companion object { fun byId(id: String?): Goal = entries.firstOrNull { it.id == id } ?: LESS_SCROLL }
}
