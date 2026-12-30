package com.echomusic.android.core

sealed interface AsyncState<out T> {
    data object Loading : AsyncState<Nothing>
    data class Ready<T>(val data: T) : AsyncState<T>
    data class Failed(val message: String) : AsyncState<Nothing>
}
