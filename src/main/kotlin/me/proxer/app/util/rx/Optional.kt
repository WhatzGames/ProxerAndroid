package me.proxer.app.util.rx

/**
 * Minimal replacement for the late koptional library's API surface used by this app
 * (the library is no longer available on public Maven repositories).
 */
sealed class Optional<out T : Any> {

    companion object {
        fun <T : Any> toOptional(t: T?): Optional<T> = if (t == null) None else Some(t)
    }
}

class Some<out T : Any>(val value: T) : Optional<T>()

object None : Optional<Nothing>()

fun <T : Any> T?.toOptional(): Optional<T> = Optional.toOptional(this)

@Suppress("UNCHECKED_CAST")
fun <T : Any> Optional<T>.toNullable(): T? = (this as? Some<T>)?.value
