package com.secretai.keyboard.keyboard

import com.secretai.keyboard.R

/**
 * Static key layouts. The controller composes these with the current
 * shift/layout state and the target editor's input type.
 */
object KeyboardLayouts {

    fun letters(): List<List<Key>> = listOf(
        listOf(
            key("Q"), key("W"), key("E"), key("R"), key("T"),
            key("Y"), key("U"), key("I"), key("O"), key("P")
        ),
        listOf(
            key("A"), key("S"), key("D"), key("F"), key("G"),
            key("H"), key("J"), key("K"), key("L")
        ),
        listOf(
            Key("shift", type = KeyType.SHIFT, widthWeight = 1.5f, iconRes = R.drawable.ic_shift),
            key("Z"), key("X"), key("C"), key("V"), key("B"),
            key("N"), key("M"),
            Key("back", type = KeyType.BACKSPACE, widthWeight = 1.5f, iconRes = R.drawable.ic_backspace)
        ),
        listOf(
            Key("?123", type = KeyType.MODE_SYMBOLS, widthWeight = 1.2f),
            Key("☺", type = KeyType.MODE_EMOJI, widthWeight = 1.2f),
            Key(",", output = ",", type = KeyType.COMMA, widthWeight = 1f),
            Key("Space", output = " ", type = KeyType.SPACE, widthWeight = 3.6f),
            Key(".", output = ".", type = KeyType.DOT, widthWeight = 1f),
            Key("enter", type = KeyType.ENTER, widthWeight = 1.4f, iconRes = R.drawable.ic_enter)
        )
    )

    fun symbols(): List<List<Key>> = listOf(
        listOf(
            key("1"), key("2"), key("3"), key("4"), key("5"),
            key("6"), key("7"), key("8"), key("9"), key("0")
        ),
        listOf(
            key("-"), key("/"), key(":"), key(";"), key("("),
            key(")"), key("$"), key("&"), key("@"), key("\"")
        ),
        listOf(
            Key("=\\<", type = KeyType.MODE_SYMBOLS, widthWeight = 1.5f),
            key("."), key(","), key("?"), key("!"), key("'"),
            key("["), key("]"),
            Key("back", type = KeyType.BACKSPACE, widthWeight = 1.5f, iconRes = R.drawable.ic_backspace)
        ),
        listOf(
            Key("ABC", type = KeyType.MODE_ABC, widthWeight = 1.2f),
            Key("☺", type = KeyType.MODE_EMOJI, widthWeight = 1.2f),
            Key(",", output = ",", type = KeyType.COMMA, widthWeight = 1f),
            Key("Space", output = " ", type = KeyType.SPACE, widthWeight = 3.6f),
            Key(".", output = ".", type = KeyType.DOT, widthWeight = 1f),
            Key("enter", type = KeyType.ENTER, widthWeight = 1.4f, iconRes = R.drawable.ic_enter)
        )
    )

    fun symbols2(): List<List<Key>> = listOf(
        listOf(
            key("1"), key("2"), key("3"), key("4"), key("5"),
            key("6"), key("7"), key("8"), key("9"), key("0")
        ),
        listOf(
            key("!"), key("?"), key("="), key("%"), key("#"),
            key("^"), key("~"), key("_"), key("\\"), key("|")
        ),
        listOf(
            Key("123", type = KeyType.MODE_SYMBOLS, widthWeight = 1.5f),
            key("*"), key("+"), key("<"), key(">"), key("{"),
            key("}"), key("`"),
            Key("back", type = KeyType.BACKSPACE, widthWeight = 1.5f, iconRes = R.drawable.ic_backspace)
        ),
        listOf(
            Key("ABC", type = KeyType.MODE_ABC, widthWeight = 1.2f),
            Key("☺", type = KeyType.MODE_EMOJI, widthWeight = 1.2f),
            Key(",", output = ",", type = KeyType.COMMA, widthWeight = 1f),
            Key("Space", output = " ", type = KeyType.SPACE, widthWeight = 3.6f),
            Key(".", output = ".", type = KeyType.DOT, widthWeight = 1f),
            Key("enter", type = KeyType.ENTER, widthWeight = 1.4f, iconRes = R.drawable.ic_enter)
        )
    )

    fun numbers(): List<List<Key>> = listOf(
        listOf(
            key("1"), key("2"), key("3"), key("4"), key("5"),
            key("6"), key("7"), key("8"), key("9"), key("0")
        ),
        listOf(
            Key("ABC", type = KeyType.MODE_ABC, widthWeight = 1.5f),
            key("."), key("-"), key(","),
            Key("Space", output = " ", type = KeyType.SPACE, widthWeight = 4f),
            Key("back", type = KeyType.BACKSPACE, widthWeight = 1.5f, iconRes = R.drawable.ic_backspace)
        ),
        listOf(
            Key("?123", type = KeyType.MODE_SYMBOLS, widthWeight = 1.5f),
            Key(",", output = ",", type = KeyType.COMMA, widthWeight = 1f),
            Key("Space", output = " ", type = KeyType.SPACE, widthWeight = 3.5f),
            Key(".", output = ".", type = KeyType.DOT, widthWeight = 1f),
            Key("enter", type = KeyType.ENTER, widthWeight = 1.5f, iconRes = R.drawable.ic_enter)
        )
    )

    fun phone(): List<List<Key>> = listOf(
        listOf(
            key("1"), key("2"), key("3")
        ),
        listOf(
            key("4"), key("5"), key("6")
        ),
        listOf(
            key("7"), key("8"), key("9")
        ),
        listOf(
            Key("*", output = "*", type = KeyType.SPECIAL),
            key("0"),
            Key("#", output = "#", type = KeyType.SPECIAL)
        ),
        listOf(
            Key("ABC", type = KeyType.MODE_ABC, widthWeight = 1.4f),
            Key("+", output = "+", type = KeyType.SPECIAL, widthWeight = 1f),
            Key("Space", output = " ", type = KeyType.SPACE, widthWeight = 2f),
            Key(",", output = ",", type = KeyType.COMMA, widthWeight = 1f),
            Key("back", type = KeyType.BACKSPACE, widthWeight = 1.4f, iconRes = R.drawable.ic_backspace),
            Key("enter", type = KeyType.ENTER, widthWeight = 1.4f, iconRes = R.drawable.ic_enter)
        )
    )

    fun emojis(): List<List<Key>> = listOf(
        listOf(
            Key("😀", output = "😀", type = KeyType.EMOJI),
            Key("😂", output = "😂", type = KeyType.EMOJI),
            Key("😍", output = "😍", type = KeyType.EMOJI),
            Key("😎", output = "😎", type = KeyType.EMOJI),
            Key("🤔", output = "🤔", type = KeyType.EMOJI),
            Key("😴", output = "😴", type = KeyType.EMOJI),
            Key("👍", output = "👍", type = KeyType.EMOJI),
            Key("🙏", output = "🙏", type = KeyType.EMOJI),
            Key("🔥", output = "🔥", type = KeyType.EMOJI),
            Key("❤️", output = "❤️", type = KeyType.EMOJI)
        ),
        listOf(
            Key("🎉", output = "🎉", type = KeyType.EMOJI),
            Key("✅", output = "✅", type = KeyType.EMOJI),
            Key("💡", output = "💡", type = KeyType.EMOJI),
            Key("⭐", output = "⭐", type = KeyType.EMOJI),
            Key("🚀", output = "🚀", type = KeyType.EMOJI),
            Key("🐱", output = "🐱", type = KeyType.EMOJI),
            Key("🌙", output = "🌙", type = KeyType.EMOJI),
            Key("☀️", output = "☀️", type = KeyType.EMOJI),
            Key("⚡", output = "⚡", type = KeyType.EMOJI),
            Key("🍕", output = "🍕", type = KeyType.EMOJI)
        ),
        listOf(
            Key("ABC", type = KeyType.MODE_ABC, widthWeight = 1.5f),
            Key(",", output = ",", type = KeyType.COMMA, widthWeight = 1f),
            Key("Space", output = " ", type = KeyType.SPACE, widthWeight = 4f),
            Key(".", output = ".", type = KeyType.DOT, widthWeight = 1f),
            Key("back", type = KeyType.BACKSPACE, widthWeight = 1.5f, iconRes = R.drawable.ic_backspace)
        )
    )

    private fun key(label: String): Key {
        val type = when {
            label.length == 1 && label[0].isLetter() -> KeyType.LETTER
            label.length == 1 && label[0].isDigit() -> KeyType.NUMBER
            else -> KeyType.SPECIAL
        }
        return Key(label, output = label, type = type)
    }
}
