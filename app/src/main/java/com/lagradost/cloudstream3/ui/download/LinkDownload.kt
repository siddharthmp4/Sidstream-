package com.lagradost.cloudstream3.ui.download

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.util.Locale

/** Link downloads use Android's download manager, not the in-app episode queue. */
internal object LinkDownload {
    internal data class Resolved(val url: String, val title: String, val quality: String?)

    internal fun isYoutubeHost(host: String): Boolean {
        val name = host.lowercase(Locale.ROOT).trimEnd('.')
        return name == "youtube.com" || name.endsWith(".youtube.com") ||
            name == "youtu.be" || name == "youtube-nocookie.com" ||
            name.endsWith(".youtube-nocookie.com")
    }

    internal fun resolutionHeight(resolution: String): Int =
        Regex("^(\\d+)").find(resolution)?.groupValues?.get(1)?.toIntOrNull() ?: 0

    /** Select a progressive MP4 containing both video and audio; adaptive streams need muxing. */
    internal fun resolve(input: String): Resolved {
        val uri = Uri.parse(input)
        require(uri.scheme in listOf("http", "https") && !uri.host.isNullOrBlank() && uri.userInfo == null) {
            "Enter a valid HTTP or HTTPS video link."
        }
        if (!isYoutubeHost(uri.host!!)) {
            require(uri.path?.lowercase(Locale.ROOT)?.endsWith(".mp4") == true) {
                "Only direct MP4 links are supported. Playlists and web pages cannot be downloaded here."
            }
            return Resolved(input, uri.lastPathSegment?.removeSuffix(".mp4") ?: "Video", null)
        }
        val info = StreamInfo.getInfo(input)
        val stream = info.videoStreams.orEmpty()
            .filter { it.isUrl && !it.isVideoOnly && it.format == MediaFormat.MPEG_4 && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
            .maxByOrNull { resolutionHeight(it.resolution) }
            ?: throw IllegalStateException("No combined MP4 stream is available for this video.")
        return Resolved(stream.content, info.name ?: "YouTube video", stream.resolution)
    }

    internal fun enqueue(context: Context, resolved: Resolved, referer: String?): Long {
        val name = resolved.title.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), " ")
            .trim().take(100).ifEmpty { "Video" }
        val request = DownloadManager.Request(Uri.parse(resolved.url))
            .setTitle(name)
            .setMimeType("video/mp4")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS,
                "${name}_${System.currentTimeMillis()}.mp4"
            )
        if (!referer.isNullOrBlank()) request.addRequestHeader("Referer", referer)
        @Suppress("DEPRECATION")
        request.allowScanningByMediaScanner()
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        return manager.enqueue(request)
    }
}
