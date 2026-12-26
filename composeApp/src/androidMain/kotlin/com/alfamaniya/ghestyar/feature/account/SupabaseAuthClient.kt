package com.alfamaniya.ghestyar.feature.account

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.FlowType

/**
 * Android Supabase Auth client.
 *
 * The publishable key is intended for use in public clients. Never place a
 * Supabase secret/service-role key in the Android application.
 */
object SupabaseAuthClient {
    private const val SUPABASE_URL = "https://lntinvtsppetohgnkvzl.supabase.co"
    private const val SUPABASE_PUBLISHABLE_KEY = "sb_publishable_T5QBNRn4b4-tDTwl3LK3IA_hadZnlBN"

    val client by lazy {
        createSupabaseClient(
            supabaseUrl = SUPABASE_URL,
            supabaseKey = SUPABASE_PUBLISHABLE_KEY
        ) {
            install(Auth) {
                flowType = FlowType.PKCE
                scheme = "ghestyar"
                host = "auth"
            }
        }
    }
}
