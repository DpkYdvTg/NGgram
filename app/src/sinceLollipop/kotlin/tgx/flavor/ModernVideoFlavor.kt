@file:JvmName("Flavor")
@file:JvmMultifileClass

package tgx.flavor

import com.dpkydv.nggram.call.NggramVideoBackend
import com.dpkydv.nggram.call.video.NggramVideoBackendImpl

// NGgram: video calls (WebRTC's camera capturer and renderers come with :tgcalls)

fun createVideoBackend(): NggramVideoBackend? = NggramVideoBackendImpl()

fun isVideoCallsSupported(): Boolean = true

// NGgram: a photo edit with GIFs or animated stickers on it can be sent as a GIF (Media3 Transformer, image input)

fun isAnimatedPhotoEditSupported(): Boolean = true

// NGgram: the GIF is encoded as it shows (a portrait one isn't turned sideways with a rotation tag, which Telegram for
// iOS doesn't play properly)

fun setGifPortraitEncoding(builder: androidx.media3.transformer.Transformer.Builder) {
  builder.setPortraitEncodingEnabled(true)
}
