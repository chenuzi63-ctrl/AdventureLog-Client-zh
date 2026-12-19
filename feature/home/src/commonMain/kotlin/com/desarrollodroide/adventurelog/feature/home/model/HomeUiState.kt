package com.desarrollodroide.adventurelog.feature.home.model

import com.desarrollodroide.adventurelog.core.model.ChinaHomeDashboard
import com.desarrollodroide.adventurelog.core.model.ChinaWeather

/** 首页主数据与天气分别维护，天气降级不会覆盖已经展示的仪表盘。 */
sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Error(val message: String) : HomeUiState
    data class Success(
        val userName: String = "旅行者",
        val dashboard: ChinaHomeDashboard = ChinaHomeDashboard(),
        val weather: ChinaWeather? = null,
        val isRefreshing: Boolean = false,
        val isWeatherLoading: Boolean = false,
        val weatherLoadFailed: Boolean = false,
        /** 仅当仓储未更新快照、可以判定为断网回退时为 true。 */
        val isOfflineSnapshot: Boolean = false,
        val isLocationCountLoading: Boolean = false,
    ) : HomeUiState
}
