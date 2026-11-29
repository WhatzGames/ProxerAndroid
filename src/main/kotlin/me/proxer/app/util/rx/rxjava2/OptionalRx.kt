package me.proxer.app.util.rx.rxjava2

import io.reactivex.Observable
import io.reactivex.Single
import me.proxer.app.util.rx.Optional
import me.proxer.app.util.rx.Some

@Suppress("UNCHECKED_CAST")
fun <T : Any> Observable<Optional<T>>.filterSome(): Observable<T> =
    filter { it is Some<*> }.map { (it as Some<T>).value }

@Suppress("UNCHECKED_CAST")
fun <T : Any> Single<Optional<T>>.filterSome(): Single<T> =
    filter { it is Some<*> }.map { (it as Some<T>).value }
