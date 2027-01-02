package com.sxsbsxs.videodownloader.engine

import com.squareup.quickjs.QuickJs

class JsTokenEngine {
    fun execute(script: String, func: String): String {
        val quickJs = QuickJs.create()
        try {
            return quickJs.evaluate(script + "\n" + func).toString()
        } finally {
            quickJs.close()
        }
    }
}
