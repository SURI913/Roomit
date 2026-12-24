package com.example.roomit.data

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

internal fun <T : Any> SavedStateHandle.saved(key: String, initial: T): ReadWriteProperty<Any?, T> =
    object : ReadWriteProperty<Any?, T> {
        private val value = mutableStateOf(get<T>(key) ?: initial)

        override fun getValue(thisRef: Any?, property: KProperty<*>) = value.value

        override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
            this@saved[key] = value
            this.value.value = value
        }
    }
