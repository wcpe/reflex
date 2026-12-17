package org.tabooproject.reflex

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ReflexClassMapFileTest {

    @Test
    fun testDeserializeFromFileMatchesBytes(@TempDir tempDir: File) {
        val clazz = ReflexClassMapFileTest::class.java
        val reflexClass = ReflexClass.of(clazz, saving = false)
        val bytes = ReflexClassMap.serializeToBytes(mapOf(clazz.name to reflexClass))
        val file = File(tempDir, "ReflexClassMapFileTest.cache")
        file.writeBytes(bytes)

        // 从内存字节反序列化（旧行为）
        val fromBytes = ReflexClassMap.deserializeFromBytes(bytes, null)
        // 从文件按需反序列化（新行为，不常驻整份字节）
        val fromFile = ReflexClassMap.deserializeFromFile(file, null)

        assertEquals(fromBytes.keys, fromFile.keys)
        assertEquals(fromBytes.size, fromFile.size)
        val a = fromBytes[clazz.name]
        val b = fromFile[clazz.name]
        assertNotNull(a)
        assertNotNull(b)
        assertEquals(a!!.name, b!!.name)
        assertEquals(a!!.structure.methods.size, b!!.structure.methods.size)
        assertEquals(a!!.structure.fields.size, b!!.structure.fields.size)
        assertEquals(a!!.structure.annotations.size, b!!.structure.annotations.size)
    }
}
