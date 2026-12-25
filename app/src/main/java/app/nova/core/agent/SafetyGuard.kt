package app.nova.core.agent

/**
 * Жёсткий фильтр безопасности.
 * Nova никогда не вводит пароли, PIN, CVV, номера карт и не подтверждает платежи.
 */
object SafetyGuard {

    private val blockedKeywords = listOf(
        // Пароли и коды
        "пароль", "password", "пин", "pin", "код", "code",
        "cvv", "cvc", "срок действия", "expiry",
        // Карты и платежи
        "карта", "card", "номер карты", "card number",
        "оплатить", "платёж", "payment", "pay",
        "подтверди оплату", "confirm payment",
        // Авторизация
        "войти", "login", "sign in", "авториза",
        "смс-код", "sms code", "одноразовый",
        // Биометрия / чувствительное
        "отпечаток", "face id", "разблокируй"
    )

    /**
     * Проверяет сырую фразу пользователя.
     * @return null если безопасно, иначе причина блокировки.
     */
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

    /**
     * Дополнительная проверка уже распознанного intent.
     */
    fun checkIntent(intent: AgentIntent): String? {
        val text = when (intent) {
            is AgentIntent.OpenYouTube -> intent.query
            is AgentIntent.OpenMaps -> intent.query
            is AgentIntent.SearchWeb -> intent.query
            is AgentIntent.OpenApp -> intent.appName
            is AgentIntent.Unknown -> intent.raw
            is AgentIntent.OpenSettings -> ""
        }
        return checkPhrase(text)
    }
}