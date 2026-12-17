package org.tabooproject.reflex

import java.util.concurrent.ConcurrentHashMap

/**
 * @author 坏黑
 * @since 2022/1/24 9:27 PM
 */
@Suppress("UNCHECKED_CAST")
class LazyEnum(val source: LazyClass, val name: String) {

    @Volatile
    private var instanceCache: Any? = UNSET

    val instance: Enum<*>
        get() {
            var value = instanceCache
            if (value === UNSET) {
                synchronized(this) {
                    value = instanceCache
                    if (value === UNSET) {
                        value = allOf(source.instance as Class<Enum<*>>)[name]!!
                        instanceCache = value
                    }
                }
            }
            return value as Enum<*>
        }

    override fun toString(): String {
        return "LazyEnum(source=$source, name='$name')"
    }

    companion object {

        val map = ConcurrentHashMap<String, Map<String, Enum<*>>>()

        fun allOf(enumClass: Class<Enum<*>>): Map<String, Enum<*>> {
            return map.getOrPut(enumClass.name) { enumClass.enumConstants.associateBy { (it as Enum<*>).name } }
        }
    }
}