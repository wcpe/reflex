package org.tabooproject.reflex

import java.lang.invoke.MethodHandle

/**
 * @author 坏黑
 * @since 2022/1/21 10:12 PM
 */
@Internal
abstract class JavaClassField(name: String, owner: LazyClass) : ClassField(name, owner) {

    @Volatile
    private var handleGetterCache: Any? = UNSET

    private val handleGetter: MethodHandle
        get() {
            var value = handleGetterCache
            if (value === UNSET) {
                synchronized(this) {
                    value = handleGetterCache
                    if (value === UNSET) {
                        val getter = if (isStatic) {
                            UnsafeAccess.lookup.findStaticGetter(owner.instance, name, fieldType)
                        } else {
                            UnsafeAccess.lookup.findGetter(owner.instance, name, fieldType)
                        }
                        value = getter.asType(getter.type().generic())
                        handleGetterCache = value
                    }
                }
            }
            return value as MethodHandle
        }

    @Volatile
    private var handleSetterCache: Any? = UNSET

    private val handleSetter: MethodHandle
        get() {
            var value = handleSetterCache
            if (value === UNSET) {
                synchronized(this) {
                    value = handleSetterCache
                    if (value === UNSET) {
                        val setter = if (isStatic) {
                            UnsafeAccess.lookup.findStaticSetter(owner.instance, name, fieldType)
                        } else {
                            UnsafeAccess.lookup.findSetter(owner.instance, name, fieldType)
                        }
                        value = setter.asType(setter.type().generic())
                        handleSetterCache = value
                    }
                }
            }
            return value as MethodHandle
        }

    override fun get(src: Any?): Any? {
        if (fieldType == Unknown::class.java) {
            throw NoClassDefFoundError("${type.name}.$name (${owner})")
        }
        return try {
            if (isStatic) {
                handleGetter.invoke()
            } else {
                handleGetter.invoke(src)
            }
        } catch (ex: ClassCastException) {
            if (!isStatic && src == StaticSrc) {
                throw IllegalStateException("$name is not a static field", ex)
            }
            throw ex
        } catch (ex: Throwable) {
            if (ex is RuntimeException || ex is Error) {
                throw ex
            }
            throw RuntimeException(ex)
        }
    }

    override fun set(src: Any?, value: Any?) {
        if (fieldType == Unknown::class.java) {
            throw NoClassDefFoundError("${type.name}.$name (${owner})")
        }
        try {
            if (isStatic) {
                handleSetter.invoke(value)
            } else {
                handleSetter.invoke(src, value)
            }
        } catch (ex: ClassCastException) {
            if (!isStatic && src == StaticSrc) {
                throw IllegalStateException("$name is not a static field", ex)
            }
            throw ex
        } catch (ex: Throwable) {
            if (ex is RuntimeException || ex is Error) {
                throw ex
            }
            throw RuntimeException(ex)
        }
    }
}