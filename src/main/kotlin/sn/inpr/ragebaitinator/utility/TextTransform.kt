package sn.inpr.ragebaitinator.utility

import java.security.MessageDigest
import kotlin.random.Random

object TextTransform {
    private val sentenceRegex = Regex("""[^.!?]*[.!?]+\s*|[^.!?]+""")
    private val wordRegex = Regex("""[A-Za-z]+(?:'[A-Za-z]+)*""")

    fun splitAtLength(string: String, length: Int, append: String?): MutableList<String> {
        // split between words
        val strings: MutableList<String> = mutableListOf()
        val words = string.split(" ".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
        var index = 0
        var lastIndex = 0

        for (word in words) {
            index += word.length + 1

            if (index > length * (strings.size + 1)) {
                strings.add(append + string.substring(lastIndex, index - word.length - 1))
                lastIndex = index - word.length - 1
            }
        }

        strings.add(append + string.substring(lastIndex))

        return strings
    }

    fun md5(message: String, random: Random = Random.Default): String {
        val salt = (1..8).joinToString("") { "0123456789abcdef"[random.nextInt(16)].toString() }
        val digest = MessageDigest.getInstance("MD5").digest((message + salt).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun uwu(message: String, chance: Double = 0.5, random: Random = Random.Default): String
        = sentenceRegex.replace(message) { match ->
            val trimmed = match.value.trimEnd()
            if (trimmed.isBlank())
                return@replace match.value

            val trailing = match.value.substring(trimmed.length)
            val suffix = when {
                random.nextDouble() >= chance -> ""
                random.nextBoolean() -> "~"
                else -> " UwU"
            }

            uwuify(trimmed) + suffix + trailing
        }

    private fun uwuify(text: String): String = text
        .replace(Regex("[nN][aeiouAEIOU]")) { it.value[0] + "y" + it.value[1] }
        .replace(Regex("ove"), "uv")
        .replace('r', 'w').replace('l', 'w')
        .replace('R', 'W').replace('L', 'W')

    fun pigLatin(message: String): String = wordRegex.replace(message) { pigLatinWord(it.value) }

    private fun pigLatinWord(word: String): String {
        // y counts as a vowel unless it opens the word
        var split = word.indexOfFirst { it.lowercaseChar() in "aeiou" }
            .let { vowel -> word.indexOfFirst { it.lowercaseChar() == 'y' }.takeIf { it > 0 && (vowel == -1 || it < vowel) } ?: vowel }
        if (split == 0)
            return word + "way"
        if (split == -1)
            return word + "ay"

        // the u in qu is a consonant
        if (word[split - 1].lowercaseChar() == 'q' && word[split].lowercaseChar() == 'u' && split + 1 < word.length)
            split++

        val head = word.substring(0, split)
        val tail = word.substring(split)
        return when {
            word.length > 1 && word.all { !it.isLowerCase() } -> (tail + head + "ay").uppercase()
            head.first().isUpperCase() -> tail.replaceFirstChar { it.uppercaseChar() } + head.lowercase() + "ay"
            else -> tail + head + "ay"
        }
    }

    fun garble(message: String, random: Random = Random.Default): String = message
        .split(' ')
        .filter { it.isNotEmpty() }
        .map { garbleWord(it, random) }
        .shuffled(random)
        .joinToString(" ")

    private fun garbleWord(word: String, random: Random): String {
        if (word.length < 4)
            return word

        val inside = word.substring(1, word.length - 1).toList()
        // a few extra tries so short insides don't shuffle back to themselves too often
        val shuffled = (1..4).map { inside.shuffled(random) }.firstOrNull { it != inside } ?: inside
        return word.first() + shuffled.joinToString("") + word.last()
    }

    private val leetLetters = mapOf('a' to '4', 'e' to '3', 'i' to '1', 'o' to '0', 's' to '5', 't' to '7')

    fun mock(message: String): String {
        var upper = false
        return buildString {
            for (char in message) {
                if (!char.isLetter()) {
                    append(char)
                    continue
                }
                append(if (upper) char.uppercaseChar() else char.lowercaseChar())
                upper = !upper
            }
        }
    }

    fun leet(message: String): String = message.map { leetLetters[it.lowercaseChar()] ?: it }.joinToString("")

    fun clap(message: String): String = message.split(' ').filter { it.isNotEmpty() }.joinToString(" *clap* ")

    fun censor(message: String, chance: Double = 0.3, random: Random = Random.Default): String
        = Regex("""\S+""").replace(message) { if (random.nextDouble() < chance) "*".repeat(it.value.length) else it.value }

    private val pirateWords = mapOf(
        "hello" to "ahoy", "hi" to "ahoy", "hey" to "ahoy", "yes" to "aye", "yeah" to "aye", "yep" to "aye",
        "no" to "nay", "nope" to "nay", "my" to "me", "your" to "yer", "you" to "ye", "you're" to "ye be",
        "friend" to "matey", "friends" to "mateys", "buddy" to "matey", "is" to "be", "are" to "be", "am" to "be",
        "the" to "th'", "of" to "o'", "to" to "t'", "for" to "fer", "there" to "thar", "money" to "doubloons",
        "gold" to "booty", "treasure" to "booty", "stop" to "avast", "wait" to "avast", "boss" to "cap'n",
        "admin" to "cap'n", "idiot" to "scallywag", "noob" to "landlubber", "drink" to "grog", "beer" to "grog",
        "wow" to "shiver me timbers", "omg" to "blimey", "sorry" to "beggin' yer pardon", "thanks" to "thank ye",
        "please" to "if ye please", "lol" to "yo ho ho", "kill" to "keelhaul", "dead" to "in Davy Jones' locker"
    )
    private val pirateEndings = listOf("arr!", "yarr!", "yo ho ho!", "har har!", "avast!", "ye scurvy dog!")

    fun pirate(message: String, endingChance: Double = 0.35, random: Random = Random.Default): String {
        val translated = wordRegex.replace(message) { match ->
            val word = match.value
            val replacement = pirateWords[word.lowercase()]
                ?: if (word.length > 4 && word.endsWith("ing", ignoreCase = true)) word.dropLast(1) + "'" else return@replace word
            matchCase(word, replacement)
        }

        return if (random.nextDouble() < endingChance) translated.trimEnd() + " " + pirateEndings.random(random) else translated
    }

    private fun matchCase(original: String, replacement: String): String = when {
        original.length > 1 && original.all { !it.isLowerCase() } -> replacement.uppercase()
        original.first().isUpperCase() -> replacement.replaceFirstChar { it.uppercaseChar() }
        else -> replacement
    }

    fun stutter(message: String, chance: Double = 0.4, random: Random = Random.Default): String
        = wordRegex.replace(message) { match ->
            val word = match.value
            if (random.nextDouble() >= chance)
                return@replace word

            val lead = word.first()
            "$lead-".repeat(random.nextInt(1, 4)) + word
        }

    fun typo(word: String, random: Random = Random.Default): String {
        if (word.length < 2)
            return word

        repeat(8) {
            val chars = word.toMutableList()
            val i = random.nextInt(chars.size - 1)
            when (random.nextInt(3)) {
                0 -> chars[i] = chars[i + 1].also { chars[i + 1] = chars[i] }
                1 -> chars.removeAt(i + 1)
                else -> chars.add(i, chars[i])
            }

            val result = chars.joinToString("")
            if (result != word)
                return result
        }

        return word + word.last()
    }
}
