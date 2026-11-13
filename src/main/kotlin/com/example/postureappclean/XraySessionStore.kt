package com.example.postureappclean

object XraySessionStore {
    var xrayImageUri: String = ""
    var medGemmaXraySummary: String = "X-ray MedGemma Summary: Pending integration"

    fun clearXray() {
        xrayImageUri = ""
        medGemmaXraySummary = "X-ray MedGemma Summary: Pending integration"
    }
}