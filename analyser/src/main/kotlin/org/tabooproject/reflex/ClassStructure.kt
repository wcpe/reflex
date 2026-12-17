package org.tabooproject.reflex

import org.tabooproject.reflex.serializer.BinarySerializable
import java.lang.reflect.Modifier

/**
 * @author 坏黑
 * @since 2022/1/21 6:41 PM
 */
abstract class ClassStructure(
    val type: Type,
    val owner: LazyClass,
    val access: Int,
    val superclass: LazyClass?,
    interfaces: List<LazyClass>,
    annotations: List<ClassAnnotation>,
    fields: List<ClassField>,
    methods: List<ClassMethod>,
    constructors: List<ClassConstructor>,
) : BinarySerializable {

    @Volatile
    private var nameCache: Any? = UNSET

    // 类名
    val name: String?
        get() {
            var value = nameCache
            if (value === UNSET) {
                synchronized(this) {
                    value = nameCache
                    if (value === UNSET) {
                        value = runCatching { owner.name }.getOrNull()
                        nameCache = value
                    }
                }
            }
            return value as String?
        }

    @Volatile
    private var simpleNameCache: Any? = UNSET

    // 简单类名
    val simpleName: String?
        get() {
            var value = simpleNameCache
            if (value === UNSET) {
                synchronized(this) {
                    value = simpleNameCache
                    if (value === UNSET) {
                        value = runCatching { owner.simpleName }.getOrNull()
                        simpleNameCache = value
                    }
                }
            }
            return value as String?
        }

    // 接口
    val interfaces = interfaces.toList()
    val annotations = annotations.toList()

    // 字段
    val fields = fields.toList()

    @Volatile
    private var fieldsMapCache: Any? = UNSET

    val fieldsMap: Map<String, ClassField>
        get() {
            var value = fieldsMapCache
            if (value === UNSET) {
                synchronized(this) {
                    value = fieldsMapCache
                    if (value === UNSET) {
                        value = fields.associateBy { it.name }
                        fieldsMapCache = value
                    }
                }
            }
            @Suppress("UNCHECKED_CAST")
            return value as Map<String, ClassField>
        }

    // 方法
    val methods = methods.toList()

    @Volatile
    private var methodsMapCache: Any? = UNSET

    val methodsMap: Map<String, List<ClassMethod>>
        get() {
            var value = methodsMapCache
            if (value === UNSET) {
                synchronized(this) {
                    value = methodsMapCache
                    if (value === UNSET) {
                        value = methods.groupBy { it.name }
                        methodsMapCache = value
                    }
                }
            }
            @Suppress("UNCHECKED_CAST")
            return value as Map<String, List<ClassMethod>>
        }

    // 构造函数
    val constructors = constructors.toList()

    val isStatic: Boolean
        get() = Modifier.isStatic(access)

    val isFinal: Boolean
        get() = Modifier.isFinal(access)

    val isPublic: Boolean
        get() = Modifier.isPublic(access)

    val isProtected: Boolean
        get() = Modifier.isProtected(access)

    val isPrivate: Boolean
        get() = Modifier.isPrivate(access)

    val isAbstract: Boolean
        get() = Modifier.isAbstract(access)

    val isInterface: Boolean
        get() = Modifier.isInterface(access)

    val isStrict: Boolean
        get() = Modifier.isStrict(access)

    abstract fun getField(name: String): ClassField

    abstract fun getFieldSilently(name: String): ClassField?

    abstract fun getMethod(name: String, vararg parameter: Any?): ClassMethod

    abstract fun getMethodSilently(name: String, vararg parameter: Any?): ClassMethod?

    abstract fun getMethodByType(name: String, vararg parameter: Class<*>): ClassMethod

    abstract fun getMethodByTypeSilently(name: String, vararg parameter: Class<*>): ClassMethod?

    abstract fun getConstructor(vararg parameter: Any?): ClassConstructor

    abstract fun getConstructorSilently(vararg parameter: Any?): ClassConstructor?

    abstract fun getConstructorByType(vararg parameter: Class<*>): ClassConstructor

    abstract fun getConstructorByTypeSilently(vararg parameter: Class<*>): ClassConstructor?

    abstract fun getAnnotation(annotation: Class<out Annotation>): ClassAnnotation

    abstract fun isAnnotationPresent(annotation: Class<out Annotation>): Boolean

    override fun toString(): String {
        return "ClassStructure(owner=$owner, superclass=$superclass, interfaces=$interfaces, annotations=$annotations, fields=$fields, methods=$methods, constructors=$constructors)"
    }
}
