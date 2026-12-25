package app.nova.core.llm

data class ChatMessage(
    val role: String,   // "system" | "user" | "assistant"
    val content: String
)

class LlmException(
    message: String,
    val provider: String? = null,
    cause: Throwable? = null
) : Exception(message, cause)