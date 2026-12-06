package com.yujin.record.fake

import com.yujin.record.domain.model.Review
import com.yujin.record.domain.repository.ReviewRepository
import com.yujin.record.presentation.calendar.toLocalDate
import com.yujin.record.presentation.calendar.toYearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

class FakeReviewRepository : ReviewRepository {

    private val reviews = MutableStateFlow<Map<Long, Review>>(emptyMap())
    private var nextId = 1L

    var error: Throwable? = null

    val insertCalls = mutableListOf<Review>()
    val updateCalls = mutableListOf<Review>()
    val deleteCalls = mutableListOf<Long>()

    fun setReviews(vararg items: Review) {
        reviews.value = items.associateBy { it.id }
        nextId = (items.maxOfOrNull { it.id } ?: 0L) + 1
    }

    val savedReviews: List<Review> get() = reviews.value.values.toList()

    override suspend fun insertReview(review: Review): Long {
        throwIfNeeded()
        insertCalls += review
        val id = nextId++
        reviews.update { it + (id to review.copy(id = id)) }
        return id
    }

    override suspend fun updateReview(review: Review) {
        throwIfNeeded()
        updateCalls += review
        reviews.update { it + (review.id to review) }
    }

    override suspend fun getReviewById(id: Long): Review {
        throwIfNeeded()
        return reviews.value[id] ?: throw NoSuchElementException("Review $id not found")
    }

    override suspend fun deleteReview(reviewId: Long) {
        throwIfNeeded()
        deleteCalls += reviewId
        reviews.update { it - reviewId }
    }

    override fun observeReviewsByDate(date: LocalDate): Flow<List<Review>> =
        reviews.map { map -> map.values.filter { it.createdAt.toLocalDate() == date } }

    override fun observeReviewsByMonth(month: YearMonth): Flow<List<Review>> =
        reviews.map { map -> map.values.filter { it.createdAt.toYearMonth() == month } }

    private fun throwIfNeeded() {
        error?.let { throw it }
    }
}
