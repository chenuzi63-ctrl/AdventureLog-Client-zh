package com.desarrollodroide.adventurelog.feature.collections

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.components.BasicInfoTransportationSection
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.data.TransportationFormData
import org.junit.Test

/** What the collection editors looked like on a phone, checked from screenshots. */
class FormFieldsTest {

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun theTransportFormSaysRatingOnce() = runComposeUiTest {
        setContent {
            BasicInfoTransportationSection(
                formData = TransportationFormData(name = "Train to Cusco"), transportationTypes = listOf("train"),
                onFormDataChange = {}, onNavigateBack = {}
            )
        }

        onAllNodes(hasText("Rating", substring = false)).assertCountEquals(1)
    }
}
