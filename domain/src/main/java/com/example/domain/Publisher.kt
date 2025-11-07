package com.example.domain

abstract class Publisher {
    val subscribers = mutableListOf<Subscriber>()

    fun attach(subscriber: Subscriber) {
        subscribers.add(subscriber)
    }

    fun detach(subscriber: Subscriber) {
        subscribers.remove(subscriber)
    }

    fun notifySubscribers() {
        subscribers.forEach { it.update() }
    }
}