package com.alfamaniya.ghestyar.core.time

/** Returns UTC epoch milliseconds from the Android platform clock. */
actual fun currentEpochMillis(): Long = System.currentTimeMillis()
