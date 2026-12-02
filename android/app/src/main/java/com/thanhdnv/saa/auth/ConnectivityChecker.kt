package com.thanhdnv.saa.auth

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/** Answers "is there a working internet connection right now?" before the account picker opens. */
fun interface ConnectivityChecker {
    fun isOnline(): Boolean
}

/** Online = the active network has internet access that Android has validated. Needs ACCESS_NETWORK_STATE. */
class AndroidConnectivityChecker(context: Context) : ConnectivityChecker {
    private val connectivityManager = context.applicationContext.getSystemService(ConnectivityManager::class.java)

    override fun isOnline(): Boolean {
        val manager = connectivityManager ?: return false
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
