package com.sxsbsxs.videodownloader.engine

class NdkBridge {
    companion object {
        init {
            System.loadLibrary("ndk_bridge")
        }
    }
    external fun nativeGetVersion(): String
}
