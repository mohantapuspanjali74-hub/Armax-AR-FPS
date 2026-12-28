package com.promyth74.armax

import android.app.Application

/**
 * Armax application entrypoint (created by promyth 74).
 *
 * Phase 1 keeps initialization lightweight and 100% offline-safe so non-ARCore
 * Android 11 devices (e.g. OPPO F11) and Android 15 devices (e.g. iQOO Z10x) boot fast.
 */
class ArmaxApplication : Application()
