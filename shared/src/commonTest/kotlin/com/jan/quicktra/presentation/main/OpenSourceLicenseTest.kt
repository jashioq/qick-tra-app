package com.jan.quicktra.presentation.main

import com.jan.quicktra.presentation.main.legal.paragraphs
import kotlin.test.Test
import kotlin.test.assertEquals

class OpenSourceLicenseTest {

    @Test
    fun paragraphsLoseTheLineBreaksOfTheFile() {
        assertEquals(
            listOf("MIT License", "Permission is hereby granted", "THE END"),
            paragraphs("\n  MIT License\n\nPermission is\n   hereby granted\n \n\nTHE END\n"),
        )
    }
}
