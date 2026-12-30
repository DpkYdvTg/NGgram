@file:JvmName("Flavor")
@file:JvmMultifileClass

package tgx.flavor

import com.dpkydv.nggram.call.NggramVideoBackend

// NGgram: no calls in the legacy flavor (no WebRTC)

fun createVideoBackend(): NggramVideoBackend? = null

fun isVideoCallsSupported(): Boolean = false

// NGgram: a photo edit with GIFs or animated stickers on it stays a still photo here (Media3 1.2.1)

fun isAnimatedPhotoEditSupported(): Boolean = false

// NGgram: no setPortraitEncodingEnabled in Media3 1.2.1 (and no GIF of an edit here)

fun setGifPortraitEncoding(builder: androidx.media3.transformer.Transformer.Builder) { }
