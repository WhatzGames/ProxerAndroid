package me.proxer.app.util.rx.rxjava2

import io.reactivex.Flowable
import io.reactivex.Maybe
import io.reactivex.Observable
import io.reactivex.Single
import me.proxer.app.util.rx.Optional
import me.proxer.app.util.rx.Some

@Suppress("UNCHECKED_CAST")
fun <T : Any> Observable<Optional<T>>.filterSome(): Observable<T> =
    filter { it is Some<*> }.map { (it as Some<T>).value }

@Suppress("UNCHECKED_CAST")
fun <T : Any> Single<Optional<T>>.filterSome(): Maybe<T> =
    flatMapMaybe { optional ->
        if (optional is Some<*>) {
            Maybe.just((optional as Some<T>).value)
        } else {
            Maybe.empty()
        }
    }

@Suppress("UNCHECKED_CAST")
fun <T : Any> Flowable<Optional<T>>.filterSome(): Flowable<T> =
    filter { it is Some<*> }.map { (it as Some<T>).value }

@Suppress("UNCHECKED_CAST")
fun <T : Any> Maybe<Optional<T>>.filterSome(): Maybe<T> =
    filter { it is Some<*> }.map { (it as Some<T>).value }
