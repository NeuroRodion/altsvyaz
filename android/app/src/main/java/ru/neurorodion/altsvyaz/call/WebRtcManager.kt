package ru.neurorodion.altsvyaz.call

import android.content.Context
import android.media.AudioManager
import android.util.Log
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera1Enumerator
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraEnumerator
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.MediaStreamTrack
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RendererCommon
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoCapturer
import org.webrtc.VideoSource
import org.webrtc.VideoTrack

/**
 * Нативный P2P WebRTC-звонок АльтСвязь 2.0.7 (io.getstream:stream-webrtc-android).
 *
 *  • Прямое P2P-соединение голоса и видео через бесплатные STUN-серверы Google.
 *  • Сигнализация (offer / answer / ICE) идёт через наш сервер (REST + WebSocket).
 *  • Никакого WebView и сторонних сайтов: только нативный SurfaceViewRenderer.
 */
class WebRtcManager(
    context: Context,
    private val audioOnly: Boolean,
    private val isCaller: Boolean,
    private val onSignal: (
        type: String,
        sdp: String,
        candidate: String,
        sdpMid: String,
        sdpMLineIndex: Int,
    ) -> Unit,
    private val onRemoteVideoAvailable: (Boolean) -> Unit = {},
    private val onConnected: () -> Unit = {},
    private val onFailed: () -> Unit = {},
) {
    private val appContext: Context = context.applicationContext
    private val eglBase: EglBase = EglBase.create()
    val eglContext: EglBase.Context get() = eglBase.eglBaseContext

    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val prevAudioMode: Int = try {
        audioManager?.mode ?: AudioManager.MODE_NORMAL
    } catch (_: Exception) {
        AudioManager.MODE_NORMAL
    }
    private val prevSpeakerOn: Boolean = try {
        audioManager?.isSpeakerphoneOn ?: false
    } catch (_: Exception) {
        false
    }

    private var factory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null

    private var audioSource: AudioSource? = null
    private var audioTrack: AudioTrack? = null

    private var videoSource: VideoSource? = null
    private var videoTrack: VideoTrack? = null
    private var surfaceHelper: SurfaceTextureHelper? = null
    private var cameraEnumerator: CameraEnumerator? = null
    private var capturer: VideoCapturer? = null
    private var currentCamera: String = ""

    private var localRenderer: SurfaceViewRenderer? = null
    private var remoteRenderer: SurfaceViewRenderer? = null
    private var remoteVideoTrack: VideoTrack? = null
    private var remoteSinkAttached = false

    private var remoteDescriptionSet = false
    private val pendingRemoteIce = mutableListOf<IceCandidate>()

    @Volatile
    private var released = false

    private var micEnabled = true
    private var speakerOn = false

    init {
        setupAudioRouting()
        initFactory()
        createPeerConnection()
        startLocalAudio()
        if (!audioOnly) startLocalVideo()
        if (isCaller) createOffer()
    }

    private fun setupAudioRouting() {
        try {
            audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager?.isSpeakerphoneOn = false
        } catch (_: Exception) { }
    }

    private fun initFactory() {
        synchronized(lock) {
            if (!factoryInitialized) {
                val options = PeerConnectionFactory.InitializationOptions.builder(appContext)
                    .createInitializationOptions()
                PeerConnectionFactory.initialize(options)
                factoryInitialized = true
            }
        }
        val encoder = DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true)
        val decoder = DefaultVideoDecoderFactory(eglBase.eglBaseContext)
        factory = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(encoder)
            .setVideoDecoderFactory(decoder)
            .createPeerConnectionFactory()
    }

    private val peerObserver = object : PeerConnection.Observer {
        override fun onSignalingChange(newState: PeerConnection.SignalingState?) { }

        override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
            when (newState) {
                PeerConnection.IceConnectionState.CONNECTED,
                PeerConnection.IceConnectionState.COMPLETED -> onConnected()
                PeerConnection.IceConnectionState.FAILED -> onFailed()
                else -> { }
            }
        }

        override fun onIceConnectionReceivingChange(receiving: Boolean) { }

        override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) { }

        override fun onIceCandidate(candidate: IceCandidate?) {
            if (candidate == null) return
            onSignal(
                "ice",
                "",
                candidate.sdp ?: "",
                candidate.sdpMid ?: "",
                candidate.sdpMLineIndex,
            )
        }

        override fun onIceCandidatesRemoved(candidates: Array<IceCandidate>?) { }

        override fun onAddStream(stream: MediaStream?) { }

        override fun onRemoveStream(stream: MediaStream?) { }

        override fun onDataChannel(dataChannel: DataChannel?) { }

        override fun onRenegotiationNeeded() { }

        override fun onAddTrack(receiver: RtpReceiver?, streams: Array<MediaStream>?) { }

        override fun onTrack(transceiver: RtpTransceiver?) {
            val track = transceiver?.receiver?.track() ?: return
            if (track is VideoTrack) {
                remoteVideoTrack = track
                attachRemoteVideo()
                onRemoteVideoAvailable(true)
            }
        }
    }

    private fun createPeerConnection() {
        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
        )
        val config = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }
        peerConnection = factory?.createPeerConnection(config, peerObserver)
    }

    private fun startLocalAudio() {
        val f = factory ?: return
        val pc = peerConnection ?: return
        try {
            val source = f.createAudioSource(MediaConstraints())
            audioSource = source
            val track = f.createAudioTrack("altsvyaz_audio0", source)
            audioTrack = track
            track.setEnabled(true)
            pc.addTrack(track, listOf("altsvyaz_stream"))
        } catch (e: Exception) {
            Log.e(TAG, "startLocalAudio failed", e)
        }
    }

    private fun startLocalVideo() {
        val f = factory ?: return
        val pc = peerConnection ?: return
        try {
            val enumerator: CameraEnumerator =
                if (Camera2Enumerator.isSupported(appContext)) Camera2Enumerator(appContext)
                else Camera1Enumerator(false)
            cameraEnumerator = enumerator
            val devices = enumerator.deviceNames
            if (devices.isEmpty()) return
            val device = devices.firstOrNull { enumerator.isFrontFacing(it) } ?: devices.first()
            currentCamera = device
            val source = f.createVideoSource(false)
            videoSource = source
            val helper = SurfaceTextureHelper.create("AltSvyazCapture", eglBase.eglBaseContext)
            surfaceHelper = helper
            val cap = enumerator.createCapturer(device, null) ?: return
            capturer = cap
            cap.initialize(helper, appContext, source.capturerObserver)
            cap.startCapture(1280, 720, 30)
            val track = f.createVideoTrack("altsvyaz_video0", source)
            videoTrack = track
            track.setEnabled(true)
            pc.addTrack(track, listOf("altsvyaz_stream"))
            localRenderer?.let { track.addSink(it) }
        } catch (e: Exception) {
            Log.e(TAG, "startLocalVideo failed", e)
        }
    }

    /** Подключает нативный SurfaceViewRenderer локального превью (маленькое окно). */
    fun attachLocalRenderer(renderer: SurfaceViewRenderer) {
        try {
            renderer.init(eglBase.eglBaseContext, null)
            renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
            renderer.setEnableHardwareScaler(true)
            val front = cameraEnumerator?.let { en ->
                currentCamera.isNotEmpty() && en.isFrontFacing(currentCamera)
            } ?: true
            renderer.setMirror(front)
            localRenderer = renderer
            videoTrack?.addSink(renderer)
        } catch (e: Exception) {
            Log.e(TAG, "attachLocalRenderer failed", e)
        }
    }

    /** Подключает полноэкранный SurfaceViewRenderer видео собеседника. */
    fun attachRemoteRenderer(renderer: SurfaceViewRenderer) {
        try {
            renderer.init(eglBase.eglBaseContext, null)
            renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FIT)
            renderer.setEnableHardwareScaler(true)
            renderer.setMirror(false)
            remoteRenderer = renderer
            attachRemoteVideo()
        } catch (e: Exception) {
            Log.e(TAG, "attachRemoteRenderer failed", e)
        }
    }

    private fun attachRemoteVideo() {
        val renderer = remoteRenderer ?: return
        val track = remoteVideoTrack ?: return
        if (remoteSinkAttached) return
        try {
            track.addSink(renderer)
            remoteSinkAttached = true
        } catch (e: Exception) {
            Log.e(TAG, "attachRemoteVideo failed", e)
        }
    }

    private fun offerConstraints(): MediaConstraints = MediaConstraints().apply {
        mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
        mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", if (audioOnly) "false" else "true"))
    }

    private fun createOffer() {
        val pc = peerConnection ?: return
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                if (desc == null) return
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        onSignal("offer", desc.description ?: "", "", "", 0)
                    }
                }, desc)
            }
        }, offerConstraints())
    }

    /** Входящий offer от вызывающего: setRemoteDescription → createAnswer → setLocalDescription. */
    fun handleOffer(sdp: String) {
        if (sdp.isBlank()) return
        val pc = peerConnection ?: return
        val offer = SessionDescription(SessionDescription.Type.OFFER, sdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                remoteDescriptionSet = true
                drainPendingIce()
                pc.createAnswer(object : SimpleSdpObserver() {
                    override fun onCreateSuccess(desc: SessionDescription?) {
                        if (desc == null) return
                        pc.setLocalDescription(object : SimpleSdpObserver() {
                            override fun onSetSuccess() {
                                onSignal("answer", desc.description ?: "", "", "", 0)
                            }
                        }, desc)
                    }
                }, offerConstraints())
            }
        }, offer)
    }

    /** Входящий answer от вызываемого. */
    fun handleAnswer(sdp: String) {
        if (sdp.isBlank()) return
        val pc = peerConnection ?: return
        val answer = SessionDescription(SessionDescription.Type.ANSWER, sdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                remoteDescriptionSet = true
                drainPendingIce()
            }
        }, answer)
    }

    /** Входящий ICE-кандидат собеседника. */
    fun handleIce(candidateSdp: String, sdpMid: String, sdpMLineIndex: Int) {
        if (candidateSdp.isBlank()) return
        val candidate = IceCandidate(sdpMid, sdpMLineIndex, candidateSdp)
        val pc = peerConnection ?: return
        if (!remoteDescriptionSet) {
            pendingRemoteIce.add(candidate)
            return
        }
        try {
            pc.addIceCandidate(candidate)
        } catch (e: Exception) {
            Log.e(TAG, "addIceCandidate failed", e)
        }
    }

    private fun drainPendingIce() {
        val pc = peerConnection ?: return
        val queued = pendingRemoteIce.toList()
        pendingRemoteIce.clear()
        queued.forEach { c ->
            try {
                pc.addIceCandidate(c)
            } catch (e: Exception) {
                Log.e(TAG, "addIceCandidate(queued) failed", e)
            }
        }
    }

    fun setMicEnabled(enabled: Boolean) {
        micEnabled = enabled
        try { audioTrack?.setEnabled(enabled) } catch (_: Exception) { }
    }

    fun isMicEnabled(): Boolean = micEnabled

    fun setVideoEnabled(enabled: Boolean) {
        try { videoTrack?.setEnabled(enabled) } catch (_: Exception) { }
    }

    fun setSpeakerOn(on: Boolean) {
        speakerOn = on
        try {
            audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager?.isSpeakerphoneOn = on
        } catch (_: Exception) { }
    }

    fun isSpeakerOn(): Boolean = speakerOn

    /** Переключение передней/задней камеры без пересоздания видеотрека. */
    fun switchCamera() {
        if (audioOnly) return
        val enumerator = cameraEnumerator ?: return
        val devices = enumerator.deviceNames
        if (devices.size < 2) return
        val next = devices.firstOrNull { it != currentCamera } ?: return
        try {
            capturer?.stopCapture()
        } catch (_: Exception) { }
        try {
            capturer?.dispose()
        } catch (_: Exception) { }
        val helper = surfaceHelper ?: return
        val source = videoSource ?: return
        try {
            val cap = enumerator.createCapturer(next, null) ?: return
            capturer = cap
            currentCamera = next
            cap.initialize(helper, appContext, source.capturerObserver)
            cap.startCapture(1280, 720, 30)
            localRenderer?.setMirror(enumerator.isFrontFacing(next))
        } catch (e: Exception) {
            Log.e(TAG, "switchCamera failed", e)
        }
    }

    fun release() {
        if (released) return
        released = true
        try { capturer?.stopCapture() } catch (_: Exception) { }
        try { capturer?.dispose() } catch (_: Exception) { }
        try { videoTrack?.removeSink(localRenderer) } catch (_: Exception) { }
        try { videoTrack?.removeSink(remoteRenderer) } catch (_: Exception) { }
        try { remoteVideoTrack?.removeSink(remoteRenderer) } catch (_: Exception) { }
        try { videoSource?.dispose() } catch (_: Exception) { }
        try { audioTrack?.dispose() } catch (_: Exception) { }
        try { audioSource?.dispose() } catch (_: Exception) { }
        try { videoTrack?.dispose() } catch (_: Exception) { }
        try { surfaceHelper?.dispose() } catch (_: Exception) { }
        try { peerConnection?.close() } catch (_: Exception) { }
        try { peerConnection?.dispose() } catch (_: Exception) { }
        try { localRenderer?.release() } catch (_: Exception) { }
        try { remoteRenderer?.release() } catch (_: Exception) { }
        try { factory?.dispose() } catch (_: Exception) { }
        try { eglBase.release() } catch (_: Exception) { }
        try {
            audioManager?.mode = prevAudioMode
            audioManager?.isSpeakerphoneOn = prevSpeakerOn
        } catch (_: Exception) { }
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) { }
        override fun onSetSuccess() { }
        override fun onCreateFailure(error: String?) {
            Log.e(TAG, "SDP create failure: $error")
        }
        override fun onSetFailure(error: String?) {
            Log.e(TAG, "SDP set failure: $error")
        }
    }

    companion object {
        private const val TAG = "AltSvyaz.WebRtc"
        private val lock = Any()

        @Volatile
        private var factoryInitialized = false

        /** Совместимость: тип трека для проверок. */
        fun isVideoTrack(track: MediaStreamTrack?): Boolean = track is VideoTrack
    }
}
