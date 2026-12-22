package io.github.tutushubham.phoneoptimizer.spike

import android.app.Activity
import android.os.Bundle
import android.os.Environment
import android.util.Log
import java.io.File

/** F9.0 spike, never merged: lists what a plain File walk of shared storage can see. Reads only. */
class SpikeScanActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Thread {
            val root = Environment.getExternalStorageDirectory()
            log("manager=${Environment.isExternalStorageManager()}")
            val start = System.currentTimeMillis()
            var files = 0
            var dirs = 0
            val empty = mutableListOf<String>()
            val unreadable = mutableListOf<String>()
            val hits = mutableListOf<String>()
            val queue = ArrayDeque(listOf(root))
            while (queue.isNotEmpty()) {
                val dir = queue.removeFirst()
                val children = dir.listFiles()
                if (children == null) {
                    unreadable += rel(root, dir)
                    continue
                }
                if (children.isEmpty()) empty += rel(root, dir)
                for (child in children) {
                    if (child.isDirectory) {
                        dirs++
                        queue.add(child)
                    } else {
                        files++
                        val path = rel(root, child)
                        if (path.contains("seed") || child.extension in setOf("tmp", "log", "apk") || "thumb" in path) {
                            hits += "$path ${child.length()}"
                        }
                    }
                }
            }
            log("files=$files dirs=$dirs ms=${System.currentTimeMillis() - start}")
            hits.sorted().forEach { log("hit $it") }
            log("empty=${empty.size}")
            empty.sorted().take(80).forEach { log("empty $it") }
            unreadable.forEach { log("unreadable $it") }
            listOf("Android", "Android/data", "Android/obb", "Android/media", "Android/data/com.example.gone", "Android/obb/com.example.gone").forEach {
                val dir = File(root, it)
                log("probe $it exists=${dir.exists()} canRead=${dir.canRead()} list=${dir.list()?.sorted()}")
            }
            log("done")
        }.start()
    }

    private fun rel(root: File, file: File) = file.path.removePrefix(root.path + "/")

    private fun log(line: String) {
        Log.i("F9SPIKE", line)
    }
}
