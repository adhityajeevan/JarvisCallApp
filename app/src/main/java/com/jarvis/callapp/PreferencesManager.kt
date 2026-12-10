package com.jarvis.callapp

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.rxjava3.RxDataStore
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Single
import kotlinx.coroutines.tasks.await

object PreferencesManager {
    private const val DATA_STORE_NAME = "jarvis_call_prefs"
    private val FCM_TOKEN_KEY = stringPreferencesKey("fcm_token")
    private val USER_ID_KEY = stringPreferencesKey("user_id")
    private val SIGNALING_SERVER_KEY = stringPreferencesKey("signaling_server")
    private val AUTO_ANSWER_KEY = booleanPreferencesKey("auto_answer")

    private val Context.dataStore by preferencesDataStore(name = DATA_STORE_NAME)

    fun saveFcmToken(token: String) {
        JarvisCallApplication.getContext()?.let { context ->
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[FCM_TOKEN_KEY] = token
                }
            }
        }
    }

    suspend fun getFcmToken(): String? = JarvisCallApplication.getContext()?.dataStore?.data
        .map { it[FCM_TOKEN_KEY] }
        .firstOrNull()

    fun saveUserId(userId: String) {
        JarvisCallApplication.getContext()?.let { context ->
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[USER_ID_KEY] = userId
                }
            }
        }
    }

    suspend fun getUserId(): String? = JarvisCallApplication.getContext()?.dataStore?.data
        .map { it[USER_ID_KEY] }
        .firstOrNull()

    fun saveSignalingServer(url: String) {
        JarvisCallApplication.getContext()?.let { context ->
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[SIGNALING_SERVER_KEY] = url
                }
            }
        }
    }

    suspend fun getSignalingServer(): String? = JarvisCallApplication.getContext()?.dataStore?.data
        .map { it[SIGNALING_SERVER_KEY] }
        .firstOrNull()

    fun saveAutoAnswer(enabled: Boolean) {
        JarvisCallApplication.getContext()?.let { context ->
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[AUTO_ANSWER_KEY] = enabled
                }
            }
        }
    }

    suspend fun getAutoAnswer(): Boolean = JarvisCallApplication.getContext()?.dataStore?.data
        .map { it[AUTO_ANSWER_KEY] ?: false }
        .firstOrNull() ?: false
}