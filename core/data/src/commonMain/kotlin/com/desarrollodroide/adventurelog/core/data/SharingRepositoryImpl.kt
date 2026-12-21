package com.desarrollodroide.adventurelog.core.data

import kotlinx.coroutines.CancellationException
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.SharingRepository
import com.desarrollodroide.adventurelog.core.model.PublicUser
import com.desarrollodroide.adventurelog.core.network.datasource.AdventureLogNetwork
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.io.IOException

class SharingRepositoryImpl(
    private val networkDataSource: AdventureLogNetwork,
    private val ioDispatcher: CoroutineDispatcher
) : SharingRepository {

    override suspend fun getPublicUsers(): Either<String, List<PublicUser>> =
        call("加载服务器用户") {
            networkDataSource.getPublicUsers().map { dto ->
                PublicUser(
                    uuid = dto.uuid,
                    username = dto.username,
                    firstName = dto.firstName.orEmpty(),
                    lastName = dto.lastName.orEmpty(),
                    profilePic = dto.profilePic
                )
            }
        }

    override suspend fun share(collectionId: String, userUuid: String) =
        call("发送邀请") { networkDataSource.shareCollection(collectionId, userUuid) }

    override suspend fun unshare(collectionId: String, userUuid: String) =
        call("停止共享") { networkDataSource.unshareCollection(collectionId, userUuid) }

    override suspend fun revokeInvite(collectionId: String, userUuid: String) =
        call("撤销邀请") { networkDataSource.revokeInvite(collectionId, userUuid) }

    private suspend fun <T> call(action: String, block: suspend () -> T): Either<String, T> =
        withContext(ioDispatcher) {
            try {
                Either.Right(block())
            } catch (e: HttpException) {
                Either.Left(
                    if (e.isDecodeErrorAfterSuccess) {
                        "数据可能已保存，但返回解析异常，请刷新列表确认，请勿重复提交"
                    } else {
                        "操作失败：$action（HTTP ${e.code}）" +
                            (e.detail?.let { "：$it" } ?: "")
                    }
                )
            } catch (e: IOException) {
                Either.Left("无法连接服务器，请稍后重试。")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Either.Left("操作失败：$action。")
            }
        }
}
