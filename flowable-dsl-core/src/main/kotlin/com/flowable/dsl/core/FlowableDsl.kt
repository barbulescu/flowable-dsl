package com.flowable.dsl.core

/**
 * DSL marker annotation that prevents implicit receiver leakage across nesting levels.
 * Annotate every builder lambda receiver with @FlowableDsl to ensure that
 * inner DSL scopes cannot accidentally call functions from an outer scope.
 */
@DslMarker
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.TYPE)
annotation class FlowableDsl
