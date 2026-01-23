package com.prio.domain.models

/**
 * Tag data class
 */
data class Tag(
    val id: String,
    val name: String,
    val createdAt: Long // Unix timestamp
)
