package com.example.browser

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.webkit.WebView
import org.json.JSONObject

data class WebMediaSnapshot(
    val hasMedia: Boolean = false,
    val hasVideo: Boolean = false,
    val isPlaying: Boolean = false,
    val currentTimeSec: Double = 0.0,
    val durationSec: Double = 0.0,
    val title: String = "",
    val artist: String = "",
    val canPrev: Boolean = false,
    val canNext: Boolean = false
)

/**
 * Hardened one-way JavaScript media controller and native Android MediaSession bridge.
 * Never exposes @JavascriptInterface to untrusted web pages; communicates strictly via
 * evaluateJavascript and parses JSON callbacks in Kotlin.
 */
class WebMediaController(
    context: Context,
    private val onPlayPause: () -> Unit,
    private val onSeekBy: (Int) -> Unit,
    private val onPrevious: () -> Unit,
    private val onNext: () -> Unit
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null

    private val mediaSession: MediaSession = MediaSession(context, "DashWebAudioSession").apply {
        setCallback(object : MediaSession.Callback() {
            override fun onPlay() = onPlayPause()
            override fun onPause() = onPlayPause()
            override fun onSkipToNext() = onNext()
            override fun onSkipToPrevious() = onPrevious()
            override fun onFastForward() = onSeekBy(10)
            override fun onRewind() = onSeekBy(-10)
            override fun onStop() = onPlayPause()
        })
    }

    fun syncMediaSession(media: BackgroundMediaState) {
        if (!media.hasMedia) {
            if (mediaSession.isActive) {
                mediaSession.isActive = false
            }
            abandonAudioFocus()
            return
        }

        if (media.isPlaying) {
            requestAudioFocus()
        }

        val stateCode = if (media.isPlaying) {
            PlaybackState.STATE_PLAYING
        } else {
            PlaybackState.STATE_PAUSED
        }

        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_FAST_FORWARD or
            PlaybackState.ACTION_REWIND

        val playbackState = PlaybackState.Builder()
            .setActions(actions)
            .setState(stateCode, (media.currentTimeSec * 1000).toLong(), if (media.isPlaying) 1f else 0f)
            .build()

        val metadata = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, media.title.ifBlank { "Web Audio" })
            .putString(
                MediaMetadata.METADATA_KEY_ARTIST,
                if (media.isAudioOnlyLocked) "${media.sourceHost} · Audio Only" else media.sourceHost
            )
            .putLong(MediaMetadata.METADATA_KEY_DURATION, (media.durationSec * 1000).toLong())
            .build()

        mediaSession.setPlaybackState(playbackState)
        mediaSession.setMetadata(metadata)
        if (!mediaSession.isActive) {
            mediaSession.isActive = true
        }
    }

    fun release() {
        abandonAudioFocus()
        runCatching {
            mediaSession.isActive = false
            mediaSession.release()
        }
    }

    private fun requestAudioFocus() {
        val manager = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (audioFocusRequest == null) {
                audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener { change ->
                        if (change == AudioManager.AUDIOFOCUS_LOSS ||
                            change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                        ) {
                            onPlayPause()
                        }
                    }
                    .build()
            }
            audioFocusRequest?.let { runCatching { manager.requestAudioFocus(it) } }
        }
    }

    private fun abandonAudioFocus() {
        val manager = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { runCatching { manager.abandonAudioFocusRequest(it) } }
        }
    }

    companion object {
        fun applyDrivingVideoShield(webView: WebView, drivingEnabled: Boolean) {
            val script = if (drivingEnabled) {
                DRIVING_SHIELD_ENABLE_JS
            } else {
                DRIVING_SHIELD_DISABLE_JS
            }
            runCatching { webView.evaluateJavascript(script, null) }
        }

        fun queryMediaState(webView: WebView, onResult: (WebMediaSnapshot?) -> Unit) {
            runCatching {
                webView.evaluateJavascript(QUERY_MEDIA_STATE_JS) { raw ->
                    val parsed = parseMediaSnapshot(raw)
                    onResult(parsed)
                }
            }.onFailure {
                onResult(null)
            }
        }

        fun togglePlayPause(webView: WebView) {
            runCatching { webView.evaluateJavascript(TOGGLE_PLAY_PAUSE_JS, null) }
        }

        fun seekBySeconds(webView: WebView, deltaSeconds: Int) {
            val clamped = deltaSeconds.coerceIn(-60, 60)
            val script = SEEK_BY_SECONDS_JS.replace("__DELTA__", clamped.toString())
            runCatching { webView.evaluateJavascript(script, null) }
        }

        fun triggerPrevious(webView: WebView, onHandled: (Boolean) -> Unit) {
            runCatching {
                webView.evaluateJavascript(PREVIOUS_TRACK_JS) { raw ->
                    onHandled(raw?.trim() == "true")
                }
            }.onFailure {
                onHandled(false)
            }
        }

        fun triggerNext(webView: WebView, onHandled: (Boolean) -> Unit) {
            runCatching {
                webView.evaluateJavascript(NEXT_TRACK_JS) { raw ->
                    onHandled(raw?.trim() == "true")
                }
            }.onFailure {
                onHandled(false)
            }
        }

        private fun parseMediaSnapshot(raw: String?): WebMediaSnapshot? {
            if (raw.isNullOrBlank() || raw == "null") return null
            return runCatching {
                // evaluateJavascript returns a JSON-encoded string when JS returns JSON.stringify(...)
                val unwrapped = if (raw.startsWith("\"") && raw.endsWith("\"")) {
                    JSONObject("{\"v\":$raw}").getString("v")
                } else {
                    raw
                }
                val json = JSONObject(unwrapped)
                WebMediaSnapshot(
                    hasMedia = json.optBoolean("hasMedia", false),
                    hasVideo = json.optBoolean("hasVideo", false),
                    isPlaying = json.optBoolean("isPlaying", false),
                    currentTimeSec = json.optDouble("currentTime", 0.0).takeIf { !it.isNaN() } ?: 0.0,
                    durationSec = json.optDouble("duration", 0.0).takeIf { !it.isNaN() && !it.isInfinite() } ?: 0.0,
                    title = json.optString("title", ""),
                    artist = json.optString("artist", ""),
                    canPrev = json.optBoolean("canPrev", false),
                    canNext = json.optBoolean("canNext", false)
                )
            }.getOrNull()
        }

        private val DRIVING_SHIELD_ENABLE_JS = """
            (function() {
              try {
                window.__dashwebDriving = true;
                try {
                  Object.defineProperty(document, 'hidden', { configurable: true, get: function() { return false; } });
                  Object.defineProperty(document, 'visibilityState', { configurable: true, get: function() { return 'visible'; } });
                } catch(e) {}

                var styleId = 'dashweb-driving-video-shield-style';
                if (!document.getElementById(styleId)) {
                  var style = document.createElement('style');
                  style.id = styleId;
                  style.textContent = [
                    'video, .html5-main-video, video.video-stream {',
                    '  opacity: 0 !important;',
                    '  filter: brightness(0) !important;',
                    '  pointer-events: none !important;',
                    '  background: #090D14 !important;',
                    '}',
                    'iframe[src*="youtube"], iframe[src*="youtu.be"], iframe[src*="vimeo"], iframe[src*="dailymotion"], iframe[src*="twitch"], iframe[src*="player"] {',
                    '  opacity: 0 !important;',
                    '  filter: brightness(0) !important;',
                    '  pointer-events: none !important;',
                    '}',
                    '.dashweb-audio-shield-host { position: relative !important; overflow: hidden !important; background: #090D14 !important; }',
                    '.dashweb-audio-shield-curtain {',
                    '  position: absolute !important; inset: 0 !important; z-index: 2147483640 !important;',
                    '  background: linear-gradient(135deg, #090D14 0%, #111827 100%) !important;',
                    '  display: flex !important; flex-direction: column !important; align-items: center !important; justify-content: center !important;',
                    '  color: #F1F5F9 !important; font-family: sans-serif !important; text-align: center !important;',
                    '  padding: 16px !important; box-sizing: border-box !important; pointer-events: auto !important;',
                    '  border: 1px solid rgba(245, 158, 11, 0.45) !important;',
                    '}',
                    '.dashweb-audio-shield-badge {',
                    '  font-size: 11px !important; font-weight: 700 !important; letter-spacing: 0.1em !important;',
                    '  color: #F59E0B !important; margin-bottom: 6px !important; text-transform: uppercase !important;',
                    '}',
                    '.dashweb-audio-shield-msg {',
                    '  font-size: 14px !important; font-weight: 600 !important; color: #E2E8F0 !important; max-width: 300px !important;',
                    '}',
                    '.dashweb-audio-shield-sub {',
                    '  font-size: 12px !important; color: #94A3B8 !important; margin-top: 4px !important;',
                    '}'
                  ].join('\n');
                  (document.head || document.documentElement).appendChild(style);
                }

                if (document.fullscreenElement && document.exitFullscreen) {
                  document.exitFullscreen().catch(function(){});
                }

                function shieldVideoContainers() {
                  if (!window.__dashwebDriving) return;
                  var nodes = document.querySelectorAll('video, iframe[src*="youtube"], iframe[src*="youtu.be"], iframe[src*="vimeo"], iframe[src*="dailymotion"], iframe[src*="twitch"]');
                  nodes.forEach(function(el) {
                    try {
                      if (el.tagName === 'VIDEO') {
                        el.setAttribute('playsinline', 'true');
                        el.setAttribute('webkit-playsinline', 'true');
                        el.controls = false;
                        if (el.webkitExitFullscreen) { try { el.webkitExitFullscreen(); } catch(e) {} }
                      }
                      var host = el.closest('.html5-video-player, #player-container-id, #movie_player, .video-container, .player-container') || el.parentElement;
                      if (host && !host.querySelector(':scope > .dashweb-audio-shield-curtain')) {
                        host.classList.add('dashweb-audio-shield-host');
                        var curtain = document.createElement('div');
                        curtain.className = 'dashweb-audio-shield-curtain';
                        var badge = document.createElement('div');
                        badge.className = 'dashweb-audio-shield-badge';
                        badge.textContent = 'DRIVING MODE \u2022 AUDIO ONLY';
                        var msg = document.createElement('div');
                        msg.className = 'dashweb-audio-shield-msg';
                        msg.textContent = 'Video playback hidden while driving';
                        var sub = document.createElement('div');
                        sub.className = 'dashweb-audio-shield-sub';
                        sub.textContent = 'Use the floating mini-player below for audio controls';
                        curtain.appendChild(badge);
                        curtain.appendChild(msg);
                        curtain.appendChild(sub);
                        host.appendChild(curtain);
                      }
                    } catch(e) {}
                  });
                }

                shieldVideoContainers();
                if (!window.__dashwebObserver && document.documentElement) {
                  window.__dashwebObserver = new MutationObserver(function() {
                    if (window.__dashwebDriving) shieldVideoContainers();
                  });
                  window.__dashwebObserver.observe(document.documentElement, { childList: true, subtree: true });
                }
              } catch(e) {}
            })();
        """.trimIndent()

        private val DRIVING_SHIELD_DISABLE_JS = """
            (function() {
              try {
                window.__dashwebDriving = false;
                var style = document.getElementById('dashweb-driving-video-shield-style');
                if (style && style.parentNode) style.parentNode.removeChild(style);
                document.querySelectorAll('.dashweb-audio-shield-curtain').forEach(function(el) {
                  if (el.parentNode) el.parentNode.removeChild(el);
                });
                document.querySelectorAll('.dashweb-audio-shield-host').forEach(function(el) {
                  el.classList.remove('dashweb-audio-shield-host');
                });
                document.querySelectorAll('video').forEach(function(v) {
                  v.controls = true;
                });
              } catch(e) {}
            })();
        """.trimIndent()

        private val QUERY_MEDIA_STATE_JS = """
            (function() {
              try {
                var mediaList = Array.from(document.querySelectorAll('video, audio'));
                var videos = Array.from(document.querySelectorAll('video'));
                var iframes = document.querySelectorAll('iframe[src*="youtube"], iframe[src*="youtu.be"], iframe[src*="vimeo"], iframe[src*="dailymotion"], iframe[src*="twitch"]');
                var active = mediaList.find(function(m) { return !m.paused && !m.ended; })
                  || mediaList.find(function(m) { return m.readyState > 0 || (m.currentSrc && m.currentSrc.length > 0); })
                  || mediaList[0]
                  || null;

                var hasMedia = active !== null || iframes.length > 0;
                var hasVideo = videos.length > 0 || iframes.length > 0;
                var isPlaying = active ? (!active.paused && !active.ended) : false;
                var currentTime = active ? (active.currentTime || 0) : 0;
                var duration = active && isFinite(active.duration) ? active.duration : 0;

                var metaTitle = '';
                var metaArtist = '';
                if (navigator.mediaSession && navigator.mediaSession.metadata) {
                  metaTitle = navigator.mediaSession.metadata.title || '';
                  metaArtist = navigator.mediaSession.metadata.artist || '';
                }
                var pageTitle = metaTitle || document.title || '';
                var hasPrevBtn = !!document.querySelector('.ytp-prev-button, [aria-label*="Previous" i], [title*="Previous" i], button[class*="prev" i]');
                var hasNextBtn = !!document.querySelector('.ytp-next-button, [aria-label*="Next" i], [title*="Next" i], button[class*="next" i]');

                return JSON.stringify({
                  hasMedia: hasMedia,
                  hasVideo: hasVideo,
                  isPlaying: isPlaying,
                  currentTime: currentTime,
                  duration: duration,
                  title: pageTitle,
                  artist: metaArtist,
                  canPrev: hasPrevBtn || mediaList.length > 1 || currentTime > 3,
                  canNext: hasNextBtn || mediaList.length > 1
                });
              } catch(e) {
                return JSON.stringify({ hasMedia: false });
              }
            })();
        """.trimIndent()

        private val TOGGLE_PLAY_PAUSE_JS = """
            (function() {
              try {
                var list = Array.from(document.querySelectorAll('video, audio'));
                var active = list.find(function(m) { return !m.paused && !m.ended; })
                  || list.find(function(m) { return m.readyState > 0 || (m.currentSrc && m.currentSrc.length > 0); })
                  || list[0];
                if (active) {
                  if (active.paused || active.ended) {
                    active.muted = false;
                    var p = active.play();
                    if (p && p.catch) p.catch(function(){});
                  } else {
                    active.pause();
                  }
                  return true;
                }
                var btn = document.querySelector('.ytp-play-button, [aria-label="Play" i], [aria-label="Pause" i]');
                if (btn) { btn.click(); return true; }
                return false;
              } catch(e) { return false; }
            })();
        """.trimIndent()

        private val SEEK_BY_SECONDS_JS = """
            (function() {
              try {
                var delta = __DELTA__;
                var list = Array.from(document.querySelectorAll('video, audio'));
                var active = list.find(function(m) { return !m.paused && !m.ended; })
                  || list.find(function(m) { return m.readyState > 0 || (m.currentSrc && m.currentSrc.length > 0); })
                  || list[0];
                if (!active) return false;
                var target = (active.currentTime || 0) + delta;
                if (target < 0) target = 0;
                if (isFinite(active.duration) && active.duration > 0 && target > active.duration) {
                  target = active.duration;
                }
                active.currentTime = target;
                return true;
              } catch(e) { return false; }
            })();
        """.trimIndent()

        private val PREVIOUS_TRACK_JS = """
            (function() {
              try {
                var list = Array.from(document.querySelectorAll('video, audio'));
                var activeIndex = list.findIndex(function(m) { return !m.paused && !m.ended; });
                if (activeIndex < 0 && list.length > 0) activeIndex = 0;
                var active = activeIndex >= 0 ? list[activeIndex] : null;
                if (active && active.currentTime > 3.5) {
                  active.currentTime = 0;
                  return true;
                }
                var prevBtn = document.querySelector('.ytp-prev-button:not([aria-disabled="true"]), button[aria-label*="Previous" i]:not([disabled]), a[aria-label*="Previous" i]');
                if (prevBtn) { prevBtn.click(); return true; }
                if (activeIndex > 0) {
                  if (active) active.pause();
                  var prevEl = list[activeIndex - 1];
                  prevEl.currentTime = 0;
                  var p = prevEl.play();
                  if (p && p.catch) p.catch(function(){});
                  return true;
                }
                if (active) {
                  active.currentTime = 0;
                  return true;
                }
                return false;
              } catch(e) { return false; }
            })();
        """.trimIndent()

        private val NEXT_TRACK_JS = """
            (function() {
              try {
                var nextBtn = document.querySelector('.ytp-next-button:not([aria-disabled="true"]), button[aria-label*="Next" i]:not([disabled]), a[aria-label*="Next" i], .player-control-play-pause-icon + button');
                if (nextBtn) { nextBtn.click(); return true; }
                var list = Array.from(document.querySelectorAll('video, audio'));
                var activeIndex = list.findIndex(function(m) { return !m.paused && !m.ended; });
                if (activeIndex < 0 && list.length > 0) activeIndex = 0;
                if (activeIndex >= 0 && activeIndex + 1 < list.length) {
                  list[activeIndex].pause();
                  var nextEl = list[activeIndex + 1];
                  nextEl.currentTime = 0;
                  var p = nextEl.play();
                  if (p && p.catch) p.catch(function(){});
                  return true;
                }
                return false;
              } catch(e) { return false; }
            })();
        """.trimIndent()
    }
}
