package com.desarrollodroide.adventurelog

import androidx.compose.runtime.Composable
import com.desarrollodroide.adventurelog.feature.ui.di.ProvideImageDependencies
import com.desarrollodroide.adventurelog.feature.ui.di.SessionTokenManager
import com.desarrollodroide.adventurelog.navigation.AdventureLogNavGraph
import io.ktor.client.HttpClient
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.KoinContext
import org.koin.compose.koinInject
import org.koin.core.qualifier.named

@Composable
@Preview
fun App() {
    KoinContext {
        val sessionTokenManager = koinInject<SessionTokenManager>()
        val imageClient = koinInject<HttpClient>(named("imageClient"))

        ProvideImageDependencies(
            sessionTokenManager = sessionTokenManager,
            imageClient = imageClient
        ) {
            AdventureLogNavGraph()
        }
    }
}
