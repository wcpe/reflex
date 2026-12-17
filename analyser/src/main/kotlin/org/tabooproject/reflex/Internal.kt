package org.tabooproject.reflex

@Target(AnnotationTarget.CLASS, AnnotationTarget.FILE)
annotation class Internal

/**
 * 「尚未计算」哨兵值。
 *
 * 用于替代 `by lazy`：Kotlin 的 `by lazy` 会为每个属性在构造期分配一个 Lazy 委托对象
 * 和一个 lambda 对象（reflex 每个插件会构造数十万个元数据对象，这部分开销相当可观）。
 * 这里改为普通字段 + 哨兵值 + 双检锁，按需计算且不产生额外对象。
 */
internal val UNSET: Any = Any()
