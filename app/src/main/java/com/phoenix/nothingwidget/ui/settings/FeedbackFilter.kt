package com.phoenix.nothingwidget.ui.settings

import java.text.Normalizer

/**
 * Checks feedback text before it is sent: length limits and a bad-word filter.
 *
 * Three kinds of match, all on whole words only (so "class", "assume", "cocktail", "spices" pass):
 *  - English: exact spelling with leet swaps (sh1t, f@ck), stretched letters (fuuuck), split letters (f.u.c.k).
 *  - Hindi / Urdu written in English letters: loose spelling (chut / choot / chuut, bhenchod / behenchod).
 *  - Devanagari script and Nepali: exact words.
 * A filter can always be dodged by a determined person; this stops casual abuse.
 */
object FeedbackFilter {
    const val MIN_CONTENT_LENGTH = 10
    const val MAX_LENGTH = 1000
    private val allowedSymbols = setOf('!', '@', '#', '$', '%', '&', '*', '(', ')', '-', '_', '+', '=', '.', ',', '?', ';', ':', '\'', '"', '/')

    private val leet = mapOf(
        '0' to 'o', '1' to 'i', '3' to 'e', '4' to 'a', '5' to 's', '7' to 't',
        '@' to 'a', '$' to 's', '!' to 'i',
    )

    private fun words(raw: String): List<String> =
        raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.distinct()

    // ---------------------------------------------------------------- English (strict spelling)
    private val english = words(
        """
        fuck fucks fucked fucker fuckers fucking fuckin fck fcking fuk fuker fukin fuc phuck phucking
        fuckoff fuckface fuckhead fuckwit fuckboy fucktard fuckup fuckers dumbfuck clusterfuck
        motherfucker motherfuckers motherfucking mofo wtf stfu gtfo omfg
        shit shits shitty shite shitted shitting bullshit bullshitter horseshit dipshit shithead
        shitface shitbag shitshow batshit dogshit apeshit shithole shitstain crap crappy craps bullcrap
        piss pissed pissing pisser pisshead pissoff
        bitch bitches bitchy bitching bitchass sonofabitch
        bastard bastards
        ass asses asshole assholes arse arses arsehole arseholes arsewipe jackass dumbass fatass smartass
        kissass assclown asshat assface assfuck assmunch asswipe badass
        damn damned damnit dammit goddamn goddamned goddammit
        dick dicks dickhead dickheads dickface dickwad dickbag dickish
        cock cocks cocksucker cocksuckers cocksucking cockhead
        cunt cunts cunty
        pussy pussies
        twat twats
        prick pricks
        wank wanker wankers wanking wankstain
        tosser tossers bollocks bollocking bugger buggered bellend knobhead minge slag pillock tosspot
        douche douches douchebag douchebags douchey
        scumbag scumbags turd turds
        slut sluts slutty whore whores whorish whorehouse skank skanks skanky
        tits titties schlong nutsack ballsack
        blowjob blowjobs handjob rimjob footjob jerkoff jackoff cum cums cumshot cumslut jizz jism spunk
        dildo dildos porn porno pornography
        retard retarded retards spastic spaz
        faggot faggots faggy fag fags fagot dyke dykes tranny trannies shemale
        nigger niggers nigga niggas
        kike kikes chink chinks spic spics gook gooks wetback wetbacks beaner beaners
        coon coons paki pakis towelhead towelheads raghead ragheads honky honkey
        cuck cuckold kys
        """,
    )

    // ---------------------------------------------------------------- Hindi / Urdu in English letters (loose)
    private val hindi = words(
        """
        madarchod maderchod madharchod madarchodd madarchot madarjat
        behenchod bhenchod behnchod benchod bhenchodd bahenchod behanchod
        bhosdike bhosdika bhosdi bhosda bhosadi bhosadike bhosri bhosrike bhosd bhonsdi bhonsdike bhonsda
        bhosdiwala bhosdiwale
        chutiya chutiye chutia chutiyapa chut chutad chutmarika chutmarike chutmarani
        lund lauda lawda lavda laude loda lodu lavde
        gaand gand gandu gaandu gandmasti gaandmasti gandfat gaandfat gandwa
        randi randwa raand raandi randibaaz rakhail
        bhadwa bhadwe bhadva bhadwi bhadwagiri
        harami haramkhor haramzada haramzade haramzadi
        kutta kutte kutti kutiya kuttiya
        kamina kamine kameena kamini
        kanjar kanjri kanjra chinal chhinal
        bakchod bakchodi bakland baklol
        jhatu jhant jhaant jhaantu
        tatti tharki ghasti chakka
        chod chodu chodna chodunga chodoge chodenge
        muth mutth mutthal muthal
        saala
        bsdk bkl mkc bhosdk mc bc
        """,
    )

    // ---------------------------------------------------------------- Nepali in English letters (strict)
    private val nepali = words(
        """
        muji mujhi machikne machikney machikni lado rando randiko randiko chikne
        """,
    )

    // ---------------------------------------------------------------- Devanagari script (Hindi / Nepali / Urdu loan words)
    private val devanagari = words(
        """
        मादरचोद मादरचोदो मादरचोदों मादरजात
        बहनचोद बहनचोदो भेनचोद भैनचोद
        भोसड़ी भोसड़ीके भोसड़ीवाले भोसड़ीवाला भोसड़ा भोंसड़ी भोंसड़ीके भोसरी
        चूतिया चुतिया चूतिये चुतिये चूतियापा चूत चुत चूतड़ चूतमारिके
        गांड गाँड गांडू गाँडू गांडफट गांडमस्ती
        लंड लण्ड लौड़ा लौडा लौड़े लौडे लवडा लावडा लौड़ू
        रंडी रण्डी रांड रंडवा रंडीबाज
        भड़वा भड़वे भड़वी भडवा
        हरामी हरामखोर हरामज़ादा हरामजादा हरामज़ादे हरामजादे हरामज़ादी हरामजादी
        कुत्ता कुत्ती कुतिया कुत्ते
        कमीना कमीने कमीनी कमिना
        कंजर कंजरी छिनाल
        बकचोद बकचोदी बकलोल
        झाटू झांट झाँट झांटू
        टट्टी ठरकी चक्का
        चोद चोदू चोदना चोदूंगा चोदुंगा चोदेगा चोदोगे
        मुठ मूठ मुठ्ठल
        साला
        """,
    )

    // ---------------------------------------------------------------- matchers
    private const val LETTER_GAP = "[^a-z]{0,2}"

    /** English: each letter may repeat, longer words may be split by up to two symbols; optional plural "s". */
    private fun strict(word: String): Regex {
        val gap = if (word.length >= 4) LETTER_GAP else ""
        val body = word.map { "$it+" }.joinToString(gap)
        return Regex("(?<![a-z])$body(?:s)?(?![a-z])")
    }

    /** Romanised Hindi: vowels and aspirates are loose because people spell them every way. */
    private fun fuzzy(word: String): Regex {
        val gap = if (word.length >= 4) LETTER_GAP else ""
        val parts = word.mapIndexed { i, c ->
            when (c) {
                'a' -> "a{1,2}"
                'e' -> "(?:e|ai|i|a){1,2}"
                'i' -> "(?:i|ee){1,2}"
                'o' -> "(?:o|oo|u){1,2}"
                'u' -> "(?:u|oo){1,2}"
                'h' -> if (i > 0 && word[i - 1] in "bdgjk") "h?" else "h"
                'k' -> "[kc]+"
                'v', 'w' -> "[vw]+"
                else -> "$c+"
            }
        }
        return Regex("(?<![a-z])" + parts.joinToString(gap) + "(?![a-z])")
    }

    private val englishPatterns = english.map(::strict)
    private val hindiPatterns = hindi.map(::fuzzy)
    private val nepaliPatterns = nepali.map(::strict)

    private val phrases = listOf(
        // English
        "son\\s*of\\s*a\\s*bitch", "piece\\s*of\\s*shit", "kill\\s*your\\s*self", "eat\\s*shit",
        "suck\\s*my\\s*(?:dick|cock|balls|ass)", "go\\s*to\\s*hell", "die\\s*in\\s*a\\s*fire",
        // Hindi / Urdu in English letters
        "teri\\s*(?:maa|ma|mummy|behen|bhen|behan)\\s*(?:ki|ka|ko|ke)",
        "(?:maa|ma|mummy)\\s*(?:ki|ka|ke)\\s*(?:chut|choot|bhosda|bhosdi|laude|lode|lund|aankh)",
        "(?:behen|bhen|behan|bahan)\\s*(?:ke|ki|ka)\\s*(?:lode|loda|lund|chut|choot|laude|bhosda|bhosdi)",
        "gand\\s*(?:mara|maar|marna|marwa|me|mein)", "lund\\s*(?:le|chus|chusle)", "maa\\s*chod",
    ).map { Regex("(?<![a-z])$it(?![a-z])") }

    private val devanagariPatterns = devanagari.map {
        val word = Normalizer.normalize(it, Normalizer.Form.NFC)
        Regex("(?<![\\p{L}\\p{M}])" + Regex.escape(word) + "(?![\\p{L}\\p{M}])")
    }

    /** Lowercase Latin text, accents and invisible characters removed, look-alike digits turned into letters. */
    private fun latin(raw: String): String {
        val plain = Normalizer.normalize(raw, Normalizer.Form.NFKD)
            .replace(Regex("[\\p{Mn}&&[^\\u0900-\\u097F]]+"), "")
            .replace(Regex("[\\u200B-\\u200F\\u2060\\uFEFF]"), "")
            .lowercase()
        return buildString(plain.length) { plain.forEach { append(leet[it] ?: it) } }
    }

    fun containsBadWord(raw: String): Boolean {
        val text = latin(raw)
        if (englishPatterns.any { it.containsMatchIn(text) }) return true
        if (hindiPatterns.any { it.containsMatchIn(text) }) return true
        if (nepaliPatterns.any { it.containsMatchIn(text) }) return true
        if (phrases.any { it.containsMatchIn(text) }) return true
        val deva = Normalizer.normalize(raw, Normalizer.Form.NFC)
            .replace(Regex("[\\u200B-\\u200F\\u2060\\uFEFF]"), "")
        return devanagariPatterns.any { it.containsMatchIn(deva) }
    }

    private fun contentLength(text: String): Int = text.count { it.isLetterOrDigit() }

    private fun hasUnsupportedSymbol(text: String): Boolean =
        text.any { !it.isLetterOrDigit() && !it.isWhitespace() && it !in allowedSymbols }

    private fun hasConsecutiveSymbols(text: String): Boolean {
        var previousWasSymbol = false
        for (char in text) {
            val isSymbol = !char.isLetterOrDigit() && !char.isWhitespace()
            if (isSymbol && previousWasSymbol) return true
            previousWasSymbol = isSymbol
        }
        return false
    }

    /** Returns a message to show the user, or null when the text can be sent. */
    fun validate(raw: String): String? {
        val text = raw.trim()
        val contentCount = contentLength(text)
        return when {
            text.isEmpty() -> "Minimum $MIN_CONTENT_LENGTH letters or numbers."
            text.length > MAX_LENGTH -> "Too long (max $MAX_LENGTH characters)."
            hasUnsupportedSymbol(text) -> "Use letters, numbers, spaces, and basic symbols only."
            hasConsecutiveSymbols(text) -> "Use only one symbol at a time."
            containsBadWord(text) -> "Please remove offensive words and try again."
            contentCount < MIN_CONTENT_LENGTH ->
                "Add ${MIN_CONTENT_LENGTH - contentCount} more letters or numbers (minimum $MIN_CONTENT_LENGTH)."
            else -> null
        }
    }

    fun contentCount(raw: String): Int = contentLength(raw.trim())
}
