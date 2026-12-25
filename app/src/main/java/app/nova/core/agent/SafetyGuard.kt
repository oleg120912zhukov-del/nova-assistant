package app.nova.core.agent

object SafetyGuard {

    private val blockedKeywords = listOf(
        "пароль", "password", "пин", "pin", "код", "code",
        "cvv", "cvc", "срок действия", "expiry",
        "карта", "card", "номер карты", "card number",
        "оплатить", "платёж", "payment", "pay",
        "подтверди оплату", "confirm payment",
        "войти", "login", "sign in", "авториза",
        "смс-код", "sms code", "одноразовый",
        "отпечаток", "face id", "разблокируй"
    )

    fun checkPhrase(phrase: String): String? {
        val lower = phrase.lowercase()
        for (keyword in blockedKeywords) {
            if (lower.contains(keyword)) {
                return "Я не могу выполнять действия с паролями, картами и платежами. " +
                        "Это сделано для вашей безопасности."
            }
        }
        return null
    }

    fun checkIntent(intent: AgentIntent): String? {
        val text = when (intent) {
            is AgentIntent.OpenYouTube -> intent.query
            is AgentIntent.OpenMaps -> intent.query
            is AgentIntent.SearchWeb -> intent.query
            is AgentIntent.OpenApp -> intent.appName
            is AgentIntent.ClickText -> intent.text
            is AgentIntent.Unknown -> intent.raw
            is AgentIntent.OpenSettings,
            is AgentIntent.GlobalBack,
            is AgentIntent.GlobalHome -> ""
        }
        return if (text.isBlank()) null else checkPhrase(text)
    }
}
