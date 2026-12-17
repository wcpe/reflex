package org.tabooproject.reflex.reflection

import org.tabooproject.reflex.*
import org.tabooproject.reflex.serializer.BinaryWriter
import java.lang.reflect.Method
import java.lang.reflect.Modifier

/**
 * @author 坏黑
 * @since 2022/1/21 7:11 PM
 */
@Internal
class InstantClassMethod(owner: LazyClass, private val method: Method) : JavaClassMethod(method.name, owner) {

    @Volatile
    private var annotationsLocalCache: Any? = UNSET

    val annotationsLocal: List<ClassAnnotation>
        get() {
            var value = annotationsLocalCache
            if (value === UNSET) {
                synchronized(this) {
                    value = annotationsLocalCache
                    if (value === UNSET) {
                        value = method.declaredAnnotations.map { InstantAnnotation(it) }
                        annotationsLocalCache = value
                    }
                }
            }
            @Suppress("UNCHECKED_CAST")
            return value as List<ClassAnnotation>
        }

    @Volatile
    private var parameterLocalCache: Any? = UNSET

    val parameterLocal: List<LazyAnnotatedClass>
        get() {
            var value = parameterLocalCache
            if (value === UNSET) {
                synchronized(this) {
                    value = parameterLocalCache
                    if (value === UNSET) {
                        val parameterAnnotations = method.parameterAnnotations
                        value = method.parameterTypes.mapIndexed { idx, it -> LazyAnnotatedClass.of(it, annotations = parameterAnnotations[idx].map { i -> InstantAnnotation(i) }) }
                        parameterLocalCache = value
                    }
                }
            }
            @Suppress("UNCHECKED_CAST")
            return value as List<LazyAnnotatedClass>
        }

    override val result: LazyClass
        get() = LazyClass.of(method.returnType)

    override val parameter: List<LazyAnnotatedClass>
        get() = parameterLocal

    override val annotations: List<ClassAnnotation>
        get() = annotationsLocal

    override val isStatic: Boolean
        get() = Modifier.isStatic(method.modifiers)

    override val isFinal: Boolean
        get() = Modifier.isFinal(method.modifiers)

    override val isPublic: Boolean
        get() = Modifier.isPublic(method.modifiers)

    override val isProtected: Boolean
        get() = Modifier.isProtected(method.modifiers)

    override val isPrivate: Boolean
        get() = Modifier.isPrivate(method.modifiers)

    override val isNative: Boolean
        get() = Modifier.isNative(method.modifiers)

    override val isAbstract: Boolean
        get() = Modifier.isAbstract(method.modifiers)

    override val isVolatile: Boolean
        get() = Modifier.isVolatile(method.modifiers)

    override val isSynchronized: Boolean
        get() = Modifier.isSynchronized(method.modifiers)

    override fun toString(): String {
        return "InstantClassMethod(method=$method)"
    }

    override fun writeTo(writer: BinaryWriter) {
        error("InstantClassMethod cannot be serialized")
    }
}