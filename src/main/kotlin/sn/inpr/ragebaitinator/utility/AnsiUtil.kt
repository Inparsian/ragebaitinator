package sn.inpr.ragebaitinator.utility

object AnsiUtil {
    private val hexCode = Regex("§[xX]((?:§[0-9a-fA-F]){6})")

    private fun hexToAnsi(match: MatchResult): String {
        val digits = match.groupValues[1].replace("§", "")
        val r = digits.substring(0, 2).toInt(16)
        val g = digits.substring(2, 4).toInt(16)
        val b = digits.substring(4, 6).toInt(16)
        return "\u001B[38;2;$r;$g;${b}m"
    }

    private val escapes: Map<String, String> = mapOf(
        // Colors
        "§0" to "\u001B[30m",
        "§1" to "\u001B[34m",
        "§2" to "\u001B[32m",
        "§3" to "\u001B[36m",
        "§4" to "\u001B[31m",
        "§5" to "\u001B[35m",
        "§6" to "\u001B[33m",
        "§7" to "\u001B[37m",
        "§8" to "\u001B[90m",
        "§9" to "\u001B[94m",
        "§a" to "\u001B[92m",
        "§b" to "\u001B[96m",
        "§c" to "\u001B[91m",
        "§d" to "\u001B[95m",
        "§e" to "\u001B[93m",
        "§f" to "\u001B[97m",

        // Formatting
        "§k" to "\u001B[8m",
        "§l" to "\u001B[1m",
        "§m" to "\u001B[9m",
        "§n" to "\u001B[4m",
        "§o" to "\u001B[3m",
        "§r" to "\u001B[0m"
    )

    fun translate(string: String): String
        = escapes.entries.fold(hexCode.replace(string, ::hexToAnsi)) { acc, entry ->
            acc.replace(entry.key, entry.value)
        }

    fun translateAltColorCode(altCodeChar: Char, string: String): String
        = translate(HexUtil.hexifyAndColorCode(altCodeChar, string))
}