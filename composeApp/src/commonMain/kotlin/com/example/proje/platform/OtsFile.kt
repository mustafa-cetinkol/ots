package com.example.proje.platform

/**
 * Platformdan bağımsız dosya yolu (Android, masaüstü ve web).
 *
 * Dosya işlemleri platforma özel [OtsFs] arka ucu üzerinden yapılır; tüm
 * platformlarda aynı davranır.
 */
class OtsFile(val path: String) {
    constructor(parent: OtsFile, child: String) : this(joinPaths(parent.path, child))

    val absolutePath: String get() = path

    val name: String
        get() = path.trimEnd('/', '\\').substringAfterLast('/').substringAfterLast('\\')

    val parent: OtsFile?
        get() {
            val trimmed = path.trimEnd('/', '\\')
            val idx = maxOf(trimmed.lastIndexOf('/'), trimmed.lastIndexOf('\\'))
            if (idx <= 0) return null
            return OtsFile(trimmed.substring(0, idx))
        }

    fun child(relative: String): OtsFile = OtsFile(this, relative)

    fun exists(): Boolean = try {
        otsFsExists(path)
    } catch (_: Exception) {
        false
    }

    fun mkdirs(): Boolean = try {
        otsFsMkdirs(path)
        true
    } catch (_: Exception) {
        false
    }

    fun delete(): Boolean = try {
        otsFsDelete(path)
        true
    } catch (_: Exception) {
        false
    }

    fun length(): Long = try {
        otsFsLength(path)
    } catch (_: Exception) {
        0L
    }

    /** Son değişiklik zamanı (epoch milisaniye); yoksa 0. */
    fun lastModified(): Long = try {
        otsFsLastModified(path)
    } catch (_: Exception) {
        0L
    }

    fun readText(): String = otsFsRead(path).decodeToString()

    fun writeText(text: String) {
        otsFsWrite(path, text.encodeToByteArray())
    }

    fun readBytes(): ByteArray = otsFsRead(path)

    fun writeBytes(bytes: ByteArray) {
        otsFsWrite(path, bytes)
    }

    fun copyTo(target: OtsFile, overwrite: Boolean = true): OtsFile {
        if (overwrite) {
            try {
                otsFsDelete(target.path)
            } catch (_: Exception) {
            }
        }
        otsFsCopy(path, target.path)
        return target
    }

    /** Bu dosyayı (geçici dosya) hedefin yerine taşır. */
    fun moveReplacing(target: OtsFile) {
        try {
            otsFsDelete(target.path)
        } catch (_: Exception) {
        }
        try {
            otsFsMove(path, target.path)
        } catch (_: Exception) {
            copyTo(target, overwrite = true)
            delete()
        }
    }

    override fun toString(): String = path

    companion object {
        private fun joinPaths(parentPath: String, childName: String): String {
            val cleanChild = childName.trimStart('/', '\\')
            if (parentPath.isEmpty()) return cleanChild
            return parentPath.trimEnd('/', '\\') + "/" + cleanChild
        }
    }
}
