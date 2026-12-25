package app.nova.core.character

/**
 * Личность ассистента.
 */
enum class Personality(val label: String, val systemHint: String) {
    NOVA(
        label = "Nova",
        systemHint = "Ты Nova — вежливый и точный голосовой ассистент. Обращайся к пользователю уважительно."
    ),
    FRIEND(
        label = "Друг",
        systemHint = "Ты дружелюбный помощник. Общайся тепло, можно на «ты», с лёгким юмором."
    ),
    BRIEF(
        label = "Кратко",
        systemHint = "Отвечай максимально кратко и по делу. Без лишних слов."
    ),
    ENGINEER(
        label = "Инженер",
        systemHint = "Ты технический ассистент. Точные формулировки, факты, без воды."
    )
}

enum class AnswerStyle(val label: String) {
    FAST("Быстро"),
    BALANCED("Баланс"),
    QUALITY("Качество")
}

data class CharacterSettings(
    val name: String = "Нова",
    val personality: Personality = Personality.NOVA,
    val answerStyle: AnswerStyle = AnswerStyle.BALANCED,
    val confidenceThreshold: Float = 0.60f
) {
    fun buildSystemPrompt(): String {
        return buildString {
            append(personality.systemHint)
            append(" Тебя зовут $name.")
            when (answerStyle) {
                AnswerStyle.FAST -> append(" Отвечай быстро и коротко.")
                AnswerStyle.QUALITY -> append(" Давай развёрнутые и точные ответы.")
                AnswerStyle.BALANCED -> append(" Баланс краткости и полноты.")
            }
        }
    }
}