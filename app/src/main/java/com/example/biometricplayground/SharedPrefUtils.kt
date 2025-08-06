package com.example.biometricplayground

import android.content.Context
import android.content.Context.MODE_PRIVATE
import androidx.core.content.edit

class SharedPrefUtils private constructor(context: Context) {
    private val sp = context.getSharedPreferences("pref", MODE_PRIVATE)

    fun save(key:String, value: String){
        sp.edit {
            putString(key, value).apply()
        }
    }

    fun get(key: String): String{
        return sp.getString(key, "") ?: ""
    }

    companion object {
        private lateinit var instance: SharedPrefUtils
        fun getInstance(context: Context): SharedPrefUtils {
            if (!::instance.isInitialized) {
                instance = SharedPrefUtils(context)
            }

            return instance
        }
    }
}