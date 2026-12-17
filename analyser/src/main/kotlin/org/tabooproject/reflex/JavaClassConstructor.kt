package org.tabooproject.reflex

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodType

/**
 * @author 坏黑
 * @since 2022/1/21 10:15 PM
 */
@Internal
abstract class JavaClassConstructor(name: String, owner: LazyClass) : ClassConstructor(name, owner) {

    @Volatile
    private var handleCache: Any? = UNSET

    private val handle: MethodHandle
        get() {
            var value = handleCache
            if (value === UNSET) {
                synchronized(this) {
                    value = handleCache
                    if (value === UNSET) {
                        value = UnsafeAccess.lookup.findConstructor(owner.instance, MethodType.methodType(Void.TYPE, parameterTypes))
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
                        value = if (parameterTypes.isEmpty()) {
                            handle.asType(handle.type().changeReturnType(Any::class.java))
                        } else {
                            val spreader = handle.asSpreader(Array<Any?>::class.java, parameterTypes.size)
                            spreader.asType(spreader.type().wrap().changeReturnType(Any::class.java))
                        }
                        optimizedInvokerCache = value
                    }
                }
            }
            return value as MethodHandle
        }

    override fun instance(vararg values: Any?): Any? {
        // 检查无效参数
        if (parameterTypes.any { it == Unknown::class.java }) {
            throw NoClassDefFoundError(parameterTypes.joinToString(";") { it.name })
        }
        return try {
            if (parameterTypes.isEmpty()) {
                optimizedInvoker.invoke()
            } else {
                optimizedInvoker.invoke(values as Array<Any?>)
            }
        } catch (ex: Throwable) {
            if (ex is RuntimeException || ex is Error) {
                throw ex
            }
            throw RuntimeException(ex)
        }
    }
}