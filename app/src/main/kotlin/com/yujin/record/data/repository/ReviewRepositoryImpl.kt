package com.yujin.record.data.repository

import android.util.Log
import androidx.room.withTransaction
import com.yujin.record.BuildConfig
import com.yujin.record.data.backup.BackupLock
import com.yujin.record.data.database.AppDatabase
import com.yujin.record.data.database.dao.ImageDao
import com.yujin.record.data.database.dao.ReviewDao
import com.yujin.record.data.database.mapper.toEntity
import com.yujin.record.data.database.mapper.toReview
import com.yujin.record.data.storage.ImageStorage
import com.yujin.record.domain.model.Review
import com.yujin.record.domain.repository.ReviewRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toKotlinTimeZone
import java.time.ZoneId
import javax.inject.Inject

class ReviewRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val reviewDao: ReviewDao,
    private val imageDao: ImageDao,
    private val imageStorage: ImageStorage,
    private val backupLock: BackupLock,
) : ReviewRepository {

    // 리뷰 쓰기는 이미지 폴더를 바꾸므로 백업 작업 중에는 BackupLock이 거절한다.
    override suspend fun insertReview(review: Review): Long =
        backupLock.runReviewWrite { insert(review) }

    override suspend fun updateReview(review: Review): Unit =
        backupLock.runReviewWrite { update(review) }

    override suspend fun deleteReview(reviewId: Long): Unit =
        backupLock.runReviewWrite { delete(reviewId) }

    private suspend fun insert(review: Review): Long {
        val backupFileNames = mutableListOf<String>()

        try {
            return database.withTransaction {
                val reviewId = reviewDao.insert(review.toEntity())

                val imageEntities = review.images.mapIndexed { index, item ->
                    val fileName = imageStorage.backupImage(item.uri)
                        .also(backupFileNames::add)
                    item.toEntity(reviewId, index + 1, fileName)
                }

                imageDao.insertAll(imageEntities)

                reviewId
            }
        } catch (e: Exception) {
            if (backupFileNames.isNotEmpty()) {
                try {
                    imageStorage.deleteImages(backupFileNames)
                } catch (cleanupException: Exception) {
                    Log.e(
                        "ReviewRepositoryImpl",
                        "Failed to delete images - $backupFileNames",
                        cleanupException
                    )
                }
            }

            throw e
        }
    }

    private suspend fun update(review: Review) {
        val backupFileNames = mutableListOf<String>()

        try {
            database.withTransaction {
                reviewDao.update(review.toEntity())

                val oldImages = imageDao.getByReviewId(review.id)

                val imageEntities = review.images.mapIndexed { index, item ->
                    val fileName = imageStorage.storedFileNameOf(item.uri)
                        ?: imageStorage.backupImage(item.uri).also(backupFileNames::add)

                    item.toEntity(review.id, index + 1, fileName)
                }

                val deleteFileNames =
                    oldImages.map { it.fileName }.toSet() -
                            imageEntities.map { it.fileName }.toSet()

                if (oldImages.isNotEmpty()) {
                    imageDao.deleteAll(oldImages)
                }
                imageDao.insertAll(imageEntities)

                if (deleteFileNames.isNotEmpty()) {
                    imageStorage.deleteImages(deleteFileNames.toList())
                }
            }
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.e("ReviewRepositoryImpl", "Failed to update review", e)
            }
            if (backupFileNames.isNotEmpty()) {
                try {
                    imageStorage.deleteImages(backupFileNames)
                } catch (cleanupException: Exception) {
                    Log.e(
                        "ReviewRepositoryImpl",
                        "Failed to delete images - $backupFileNames",
                        cleanupException
                    )
                }
            }

            throw e
        }
    }

    override suspend fun getReviewById(id: Long): Review =
        reviewDao.getById(id)?.toReview(imageStorage::resolveUri)
            ?: throw NoSuchElementException()

    private suspend fun delete(reviewId: Long) {
        database.withTransaction {
            val images = imageDao.getByReviewId(reviewId)
            if (images.isNotEmpty()) {
                imageStorage.deleteImages(images.map { it.fileName })
            }
            reviewDao.deleteById(reviewId)
        }
    }

    override fun observeReviewsByDate(date: LocalDate): Flow<List<Review>> {
        val zoneId = ZoneId.systemDefault()
        val start = date.atStartOfDayIn(zoneId.toKotlinTimeZone())
        val end = date.plus(period = DatePeriod(days = 1)).atStartOfDayIn(zoneId.toKotlinTimeZone())

        return reviewDao.observeByDateRange(start, end)
            .map { reviews -> reviews.map { it.toReview(imageStorage::resolveUri) } }
    }

    override fun observeReviewsByMonth(month: YearMonth): Flow<List<Review>> {
        val zoneId = ZoneId.systemDefault()
        val start = month.firstDay.atStartOfDayIn(zoneId.toKotlinTimeZone())
        val end = month.lastDay.plus(period = DatePeriod(days = 1))
            .atStartOfDayIn(zoneId.toKotlinTimeZone())

        return reviewDao.observeByDateRange(start, end)
            .map { reviews -> reviews.map { it.toReview(imageStorage::resolveUri) } }
    }
}
