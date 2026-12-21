package com.desarrollodroide.adventurelog.core.data

import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.TransportationRepository
import com.desarrollodroide.adventurelog.core.model.Transportation
import com.desarrollodroide.adventurelog.core.network.datasource.AdventureLogNetwork
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import kotlinx.coroutines.CancellationException

class TransportationRepositoryImpl(
    private val networkDataSource: AdventureLogNetwork
) : TransportationRepository {
    
    override suspend fun createTransportation(
        name: String,
        type: String,
        description: String,
        rating: Double,
        link: String,
        fromLocation: String,
        toLocation: String,
        departureDate: String,
        arrivalDate: String,
        departureTimezone: String,
        arrivalTimezone: String,
        flightNumber: String,
        distance: String,
        originLatitude: String?,
        originLongitude: String?,
        destinationLatitude: String?,
        destinationLongitude: String?,
        isPublic: Boolean,
        images: List<String>,
        attachments: List<String>,
        collectionId: String?
    ): Either<String, Transportation> {
        return try {
            val transportation = networkDataSource.createTransportation(
                name = name,
                type = type,
                description = description,
                rating = rating,
                link = link,
                fromLocation = fromLocation,
                toLocation = toLocation,
                departureDate = departureDate,
                arrivalDate = arrivalDate,
                departureTimezone = departureTimezone,
                arrivalTimezone = arrivalTimezone,
                flightNumber = flightNumber,
                distance = distance,
                originLatitude = originLatitude,
                originLongitude = originLongitude,
                destinationLatitude = destinationLatitude,
                destinationLongitude = destinationLongitude,
                isPublic = isPublic,
                images = images,
                attachments = attachments,
                collectionId = collectionId
            )
            Either.Right(transportation)
        } catch (e: HttpException) {
            Either.Left(if (e.isDecodeErrorAfterSuccess) {
                "数据可能已保存，但返回解析异常，请刷新列表确认，请勿重复提交"
            } else {
                "创建交通记录失败（HTTP ${e.code}）" + (e.detail?.let { "：$it" } ?: "")
            })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Either.Left("创建交通记录失败，请稍后重试")
        }
    }
    
    override suspend fun updateTransportation(
        transportationId: String,
        name: String,
        type: String,
        description: String,
        rating: Double,
        link: String,
        fromLocation: String,
        toLocation: String,
        departureDate: String,
        arrivalDate: String,
        departureTimezone: String,
        arrivalTimezone: String,
        flightNumber: String,
        distance: String,
        originLatitude: String?,
        originLongitude: String?,
        destinationLatitude: String?,
        destinationLongitude: String?,
        isPublic: Boolean,
        images: List<String>,
        attachments: List<String>,
        collectionId: String?
    ): Either<String, Transportation> {
        return try {
            val transportation = networkDataSource.updateTransportation(
                transportationId = transportationId,
                name = name,
                type = type,
                description = description,
                rating = rating,
                link = link,
                fromLocation = fromLocation,
                toLocation = toLocation,
                departureDate = departureDate,
                arrivalDate = arrivalDate,
                departureTimezone = departureTimezone,
                arrivalTimezone = arrivalTimezone,
                flightNumber = flightNumber,
                distance = distance,
                originLatitude = originLatitude,
                originLongitude = originLongitude,
                destinationLatitude = destinationLatitude,
                destinationLongitude = destinationLongitude,
                isPublic = isPublic,
                images = images,
                attachments = attachments,
                collectionId = collectionId
            )
            Either.Right(transportation)
        } catch (e: HttpException) {
            Either.Left(if (e.isDecodeErrorAfterSuccess) {
                "数据可能已保存，但返回解析异常，请刷新列表确认，请勿重复提交"
            } else {
                "更新交通记录失败（HTTP ${e.code}）" + (e.detail?.let { "：$it" } ?: "")
            })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Either.Left("更新交通记录失败，请稍后重试")
        }
    }
    
    override suspend fun getTransportation(transportationId: String): Either<String, Transportation> {
        return try {
            val transportation = networkDataSource.getTransportation(transportationId)
            Either.Right(transportation)
        } catch (e: HttpException) {
            Either.Left("读取交通记录失败（HTTP ${e.code}）" + (e.detail?.let { "：$it" } ?: ""))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Either.Left("读取交通记录失败，请稍后重试")
        }
    }
    
    override suspend fun deleteTransportation(transportationId: String): Either<String, Unit> {
        return try {
            networkDataSource.deleteTransportation(transportationId)
            Either.Right(Unit)
        } catch (e: HttpException) {
            Either.Left("删除交通记录失败（HTTP ${e.code}）" + (e.detail?.let { "：$it" } ?: ""))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Either.Left("删除交通记录失败，请稍后重试")
        }
    }
}
