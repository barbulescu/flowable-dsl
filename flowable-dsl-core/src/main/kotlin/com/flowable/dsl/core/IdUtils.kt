package com.flowable.dsl.core

/**
 * Converts a human-readable name to a camelCase element ID.
 * Examples:
 *   "Hello Task"  -> "helloTask"
 *   "Plan Model"  -> "planModel"
 *   "My Plan 1"   -> "myPlan1"
 */
fun String.toElementId(): String =
    trim().split(Regex("\\s+"))
        .mapIndexed { i, word ->
            if (i == 0) word.lowercase()
            else word.lowercase().replaceFirstChar { it.uppercaseChar() }
        }
        .joinToString("")
