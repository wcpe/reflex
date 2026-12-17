package org.tabooproject.reflex

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodType

/**
 * @author 坏黑
 * @since 2022/1/21 10:17 PM
 */
@Internal
abstract class JavaClassMethod(name: String, owner: LazyClass) : ClassMethod(name, owner) {

    @Volatile
    private var handleCache: Any? = UNSET

    private val handle: MethodHandle
        get() {
            var value = handleCache
            if (value === UNSET) {
                synchronized(this) {
                    value = handleCache
                    if (value === UNSET) {
                        value = if (isStatic) {
                            UnsafeAccess.lookup.findStatic(owner.instance, name, MethodType.methodType(returnType, parameterTypes))
                        } else {
                            UnsafeAccess.lookup.findVirtual(owner.instance, name, MethodType.methodType(returnType, parameterTypes))
                        }
                        handleCache = value
                    }
                }
            }
            return value as MethodHandle
        }

    @Volatile
    private var optimizedInvokerCache: Any? = UNSET

    private val optimizedInvoker: MethodHandle
        get() {
            var value = optimizedInvokerCache
            if (value === UNSET) {
                synchronized(this) {
                    value = optimizedInvokerCache
                    if (value === UNSET) {
                        value = when {
                            isStatic -> {
                                if (parameterTypes.isEmpty()) {
                                    handle.asType(handle.type().generic())
                                } else {
                                    val spreader = handle.asSpreader(Array<Any?>::class.java, parameterTypes.size)
                                    spreader.asType(spreader.type().generic())
                                }
                            }
                            parameterTypes.isEmpty() -> {
                                handle.asType(handle.type().generic())
                            }
                            else -> {
                                val spreader = handle.asSpreader(Array<Any?>::class.java, parameterTypes.size)
                                spreader.asType(spreader.type().generic())
                            }
                        }
                        optimizedInvokerCache = value
                    }
                }
            }
            return value as MethodHandle
        }

    override fun invoke(src: Any, vararg values: Any?): Any? {
        if (returnType == Unknown::class.java) {
            throw NoClassDefFoundError(result.name)
        }
        if (parameterTypes.any { it == Unknown::class.java }) {
            throw NoClassDefFoundError(parameterTypes.joinToString(";") { it.name })
        }
        return try {
            when {
                isStatic -> {
                    if (parameterTypes.isEmpty()) {
                        optimizedInvoker.invoke()
                    } else {
                        optimizedInvoker.invoke(values as Array<Any?>)
                    }
                }
                parameterTypes.isEmpty() -> {
                    optimizedInvoker.invoke(src)
                }
                else -> {
                    // 泛化 spreader 的签名为 (Object, Object[])Object：接收者在前，参数数组在后。
                    // 直接传入 src，避免每次 invoke 都执行 bindTo 产生 BoundMethodHandle 分配
                    optimizedInvoker.invoke(src, values as Array<Any?>)
                }
            }
        } catch (ex: ClassCastException) {
            if (!isStatic && src == StaticSrc) {
                throw IllegalStateException("$name is not a static method", ex)
            } else if (!isStatic) {
                throw IllegalStateException("${src.javaClass.name} is not an instance of ${owner.name}", ex)
            } else {
                throw ex
            }
        } catch (ex: Throwable) {
            if (ex is RuntimeException || ex is Error) {
                throw ex
            }
            throw RuntimeException(ex)
        }
    }

    override fun invokeStatic(vararg values: Any?): Any? {
        return invoke(StaticSrc, *values)
    }
}