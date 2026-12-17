package org.tabooproject.reflex

/**
 * 注解属性表的紧凑实现。
 *
 * 注解属性通常只有 0~3 个键值对，直接用 HashMap 会给每个注解带来
 * 桶数组 + Node + EntrySet 等常驻开销（每个注解百余字节，插件扫描下累计可达数 MB）。
 * 这里用交替存放 key/value 的数组实现，仅在真正写入属性时分配数组。
 */
@Internal
class AnnotationPropertyMap : Map<String, Any> {

    private var table: Array<Any?> = EMPTY
    private var count: Int = 0

    override val size: Int
        get() = count

    override fun isEmpty(): Boolean = count == 0

    override fun containsKey(key: String): Boolean {
        var i = 0
        while (i < count * 2) {
            if (table[i] == key) return true
            i += 2
        }
        return false
    }

    override fun containsValue(value: Any): Boolean {
        var i = 1
        while (i < count * 2) {
            if (table[i] == value) return true
            i += 2
        }
        return false
    }

    override fun get(key: String): Any? {
        var i = 0
        while (i < count * 2) {
            if (table[i] == key) return table[i + 1]
            i += 2
        }
        return null
    }

    override val entries: Set<Map.Entry<String, Any>>
        get() = object : AbstractSet<Map.Entry<String, Any>>() {
            override val size: Int
                get() = count

            override fun iterator(): Iterator<Map.Entry<String, Any>> = object : Iterator<Map.Entry<String, Any>> {
                private var index = 0

                override fun hasNext(): Boolean = index < count

                override fun next(): Map.Entry<String, Any> {
                    @Suppress("UNCHECKED_CAST")
                    val entry = java.util.AbstractMap.SimpleImmutableEntry(table[index * 2] as String, table[index * 2 + 1] as Any)
                    index++
                    return entry
                }
            }
        }

    override val keys: Set<String>
        get() = object : AbstractSet<String>() {
            override val size: Int
                get() = count

            override fun iterator(): Iterator<String> = object : Iterator<String> {
                private var index = 0

                override fun hasNext(): Boolean = index < count

                override fun next(): String {
                    @Suppress("UNCHECKED_CAST")
                    val key = table[index * 2] as String
                    index++
                    return key
                }
            }
        }

    override val values: Collection<Any>
        get() = object : AbstractCollection<Any>() {
            override val size: Int
                get() = count

            override fun iterator(): Iterator<Any> = object : Iterator<Any> {
                private var index = 0

                override fun hasNext(): Boolean = index < count

                override fun next(): Any {
                    @Suppress("UNCHECKED_CAST")
                    val value = table[index * 2 + 1] as Any
                    index++
                    return value
                }
            }
        }

    /**
     * 写入一个属性（同名键覆盖）。
     */
    fun put(key: String, value: Any) {
        var i = 0
        while (i < count * 2) {
            if (table[i] == key) {
                table[i + 1] = value
                return
            }
            i += 2
        }
        val required = (count + 1) * 2
        if (required > table.size) {
            table = table.copyOf(maxOf(required, table.size * 2, 4))
        }
        table[count * 2] = key
        table[count * 2 + 1] = value
        count++
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Map<*, *>) return false
        if (other.size != size) return false
        for (i in 0 until count) {
            val key = table[i * 2] as String
            val value = table[i * 2 + 1] as Any
            val otherValue = other[key]
            if (otherValue != value) return false
            if (otherValue == null && !other.containsKey(key)) return false
        }
        return true
    }

    override fun hashCode(): Int {
        var h = 0
        for (i in 0 until count) {
            h += (table[i * 2] as String).hashCode() xor (table[i * 2 + 1] as Any).hashCode()
        }
        return h
    }

    override fun toString(): String {
        return (0 until count).joinToString(prefix = "{", postfix = "}") { "${table[it * 2]}=${table[it * 2 + 1]}" }
    }

    companion object {
        private val EMPTY: Array<Any?> = emptyArray()
    }
}
