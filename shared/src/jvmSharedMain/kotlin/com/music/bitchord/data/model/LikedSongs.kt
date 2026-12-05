package com.music.bitchord.data.model

/**
 * The tracks rated [LikeStatus.LIKE], in the order they came.
 *
 * A rating is per video id and anything unrated is not liked, which is exactly
 * what the Library artist page's "Liked only" filter wants: it starts from
 * everything saved and keeps only what the account actually liked.
 */
fun List<Song>.likedOnly(likeStatuses: Map<String, LikeStatus>): List<Song> =
    filter { likeStatuses[it.videoId] == LikeStatus.LIKE }
