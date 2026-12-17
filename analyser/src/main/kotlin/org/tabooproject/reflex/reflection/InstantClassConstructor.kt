package org.tabooproject.reflex.reflection

import org.tabooproject.reflex.*
import org.tabooproject.reflex.serializer.BinaryWriter
import java.lang.reflect.Constructor
import java.lang.reflect.Modifier

/**
 * @author 坏黑
 * @since 2022/1/21 7:11 PM
 */
@Internal
class InstantClassConstructor(owner: LazyClass, private val constructor: Constructor<*>) : JavaClassConstructor("<init>", owner) {

    @Volatile
    private var annotationsLocalCache: Any? = UNSET

    val annotationsLocal: List<ClassAnnotation>
        get() {
            var value = annotationsLocalCache
            if (value === UNSET) {
                synchronized(this) {
                    value = annotationsLocalCache
                    if (value === UNSET) {
                        value = constructor.declaredAnnotations.map { InstantAnnotation(it) }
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
                        val parameterAnnotations = constructor.parameterAnnotations
                        value = constructor.parameterTypes.mapIndexed { idx, it -> LazyAnnotatedClass.of(it, annotations = parameterAnnotations[idx].map { i -> InstantAnnotation(i) }) }
                        parameterLocalCache = value
                    }
                }
            }
            @Suppress("UNCHECKED_CAST")
            return value as List<LazyAnnotatedClass>
        }

    override val isStatic: Boolean
        get() = true

    override val isFinal: Boolean
        get() = true

    override val isPublic: Boolean
        get() = Modifier.isPublic(constructor.modifiers)

    override val isProtected: Boolean
        get() = Modifier.isProtected(constructor.modifiers)

    override val isPrivate: Boolean
        get() = Modifier.isPrivate(constructor.modifiers)

    override val parameter: List<LazyAnnotatedClass>
        get() = parameterLocal

    override val annotations: List<ClassAnnotation>
        get() = annotationsLocal

    override fun toString(): String {
        return "InstantClassConstructor(constructor=$constructor)"
    }

    override fun writeTo(writer: BinaryWriter) {
        error("InstantClassConstructor cannot be serialized")
    }
}