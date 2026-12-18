package com.kbyai.facerecognition

/** No activation bypass: face operations are available only after the supplied SDK initializes. */
object SdkState { @Volatile var ready = false }
