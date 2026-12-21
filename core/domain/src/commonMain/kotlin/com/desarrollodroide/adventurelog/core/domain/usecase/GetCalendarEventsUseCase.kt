package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.CalendarRepository
import com.desarrollodroide.adventurelog.core.model.CalendarEvent

class GetCalendarEventsUseCase(
    private val calendarRepository: CalendarRepository
) {
    suspend operator fun invoke(
        start: String? = null,
        end: String? = null
    ): Either<String, List<CalendarEvent>> {
        return when (val result = calendarRepository.getEvents(start, end)) {
            is Either.Left -> Either.Left(
                when (result.value) {
                    is ApiResponse.IOException -> CANT_REACH_SERVER
                    is ApiResponse.HttpError -> "日历加载失败，请稍后重试。"
                    is ApiResponse.Forbidden -> "你没有权限执行此操作。"
                    is ApiResponse.InvalidCredentials -> "登录状态已过期，请重新登录。"
                }
            )
            is Either.Right -> Either.Right(result.value)
        }
    }
}
