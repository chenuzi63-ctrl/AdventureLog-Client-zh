package com.desarrollodroide.adventurelog.feature.map.ui.screen

import com.desarrollodroide.adventurelog.core.domain.repository.UserRepository
import com.desarrollodroide.adventurelog.core.model.Account
import com.desarrollodroide.adventurelog.core.model.UserDetails
import com.desarrollodroide.adventurelog.core.model.UserStats
import kotlinx.coroutines.flow.flowOf

// AppMap reads the account style even in local mode. Only the map sees this
// empty session, which selects the built-in raster style without account I/O.
internal object LocalMapSession : UserRepository {
    override val activeSession: UserDetails? = null
    override fun getUserSession() = flowOf(activeSession)
    override suspend fun getUserSessionOnce() = activeSession
    override fun isLoggedIn() = flowOf(false)
    override fun getRememberMeCredentials() = flowOf<Account?>(null)
    override fun getUserStatsFlow() = flowOf<UserStats?>(null)
    override suspend fun clearRememberMeCredentials() = Unit
    override suspend fun clearUserSession() = Unit
    override suspend fun clearAllUserData() = Unit
    override suspend fun saveRememberMeCredentials(url: String, username: String): Unit = unsupported()
    override suspend fun saveUserSession(userDetails: UserDetails): Unit = unsupported()
    override fun setActiveSession(userDetails: UserDetails): Unit = unsupported()
    override suspend fun getUserStats(username: String): Nothing = unsupported()

    private fun unsupported(): Nothing = error("Local maps have no account")
}
