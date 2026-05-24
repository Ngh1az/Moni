package com.example.moni



import java.text.SimpleDateFormat

import java.util.Date

import java.util.Locale



data class AppNotification @JvmOverloads constructor(

    val title: String,

    val body: String,

    val noteId: String? = null,

    val timeMillis: Long = System.currentTimeMillis(),

    val read: Boolean = false

) {

    fun formattedTime(): String {

        return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(timeMillis))

    }

}



object NotificationStore {

    private val items = mutableListOf<AppNotification>()

    private val listeners = mutableListOf<Runnable>()



    @Synchronized

    fun add(notification: AppNotification) {

        items.add(0, notification)

        if (items.size > 50) {

            items.removeAt(items.size - 1)

        }

        notifyListeners()

    }



    @Synchronized

    fun getAll(): List<AppNotification> = items.toList()



    @Synchronized

    fun hasUnread(): Boolean = items.any { !it.read }



    @Synchronized

    fun markAllRead() {

        var changed = false

        for (i in items.indices) {

            if (!items[i].read) {

                items[i] = items[i].copy(read = true)

                changed = true

            }

        }

        if (changed) {

            notifyListeners()

        }

    }



    @Synchronized

    fun clear() {

        items.clear()

        notifyListeners()

    }



    fun addListener(listener: Runnable) {

        listeners.add(listener)

    }



    fun removeListener(listener: Runnable) {

        listeners.remove(listener)

    }



    private fun notifyListeners() {

        listeners.forEach { it.run() }

    }

}


