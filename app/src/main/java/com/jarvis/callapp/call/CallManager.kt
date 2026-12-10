package com.jarvis.callapp.call

import android.content.Context
import android.media.AudioManager
import android.util.Log
import org.webrtc.*
import java.util.concurrent.Executors
import kotlinx.coroutines.*

class CallManager(
    private val context: Context,
    private val signalingClient: SignalingClient,
    private val listener: CallListener
) : SignalingClient.SignalingListener {

    private val factory: PeerConnectionFactory by lazy {
        PeerConnectionFactory.builder()
            .setOptions(PeerConnectionFactory.Options().apply {
                networkIgnoreMask = 0
            })
            .createPeerConnectionFactory()
    }

    private var peerConnection: PeerConnection? = null
    private var localStream: MediaStream? = null
    private var currentCallId: String? = null
    private var isIncomingCall = false
    private val audioManager: AudioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val executor = Executors.newSingleThreadExecutor()
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    interface CallListener {
        fun onCallStateChanged(state: CallState)
        fun onIncomingCall(callId: String, from: String)
        fun onCallConnected()
        fun onCallEnded()
        fun onError(message: String)
    }

    enum class CallState {
        IDLE, CONNECTING, RINGING, CONNECTED, ENDING, ENDED
    }

    private var currentState = CallState.IDLE
        private set(value) {
            field = value
            listener.onCallStateChanged(value)
        }

    init {
        signalingClient.listener = this
    }

    fun initialize() {
        createAudioSource()
        signalingClient.connect()
    }

    private fun createAudioSource() {
        val audioSource = factory.createAudioSource(AudioSourceOptions())
        val audioTrack = factory.createAudioTrack("audio_track", audioSource)
        localStream = factory.createLocalMediaStream("local_stream")
        localStream?.addTrack(audioTrack)
    }

    fun startCall(targetUserId: String) {
        if (currentState != CallState.IDLE) return
        currentCallId = "call_${System.currentTimeMillis()}"
        isIncomingCall = false
        currentState = CallState.CONNECTING
        createPeerConnection()
        localStream?.let { peerConnection?.addStream(it) }
        createOffer()
    }

    private fun createOffer() {
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
        }
        peerConnection?.createOffer(object : SdpObserver {
            override fun onCreateSuccess(sessionDescription: SessionDescription) {
                peerConnection?.setLocalDescription(object : SdpObserver {
                    override fun onSetSuccess() {
                        signalingClient.sendOffer(currentCallId!!, sessionDescription)
                    }
                    override fun onSetFailure(error: String) {
                        scope.launch { listener.onError("Set local failed: $error") }
                    }
                    override fun onCreateSuccess(sessionDescription: SessionDescription?) {}
                    override fun onCreateFailure(error: String?) {}
                }, sessionDescription)
            }
            override fun onCreateFailure(error: String) {
                scope.launch { listener.onError("Create offer failed: $error") }
            }
            override fun onSetSuccess() {}
            override fun onSetFailure(error: String) {}
        }, constraints)
    }

    fun acceptCall() {
        if (currentState != CallState.RINGING || currentCallId == null) return
        currentState = CallState.CONNECTING
        createPeerConnection()
        localStream?.let { peerConnection?.addStream(it) }
        createAnswer()
    }

    private fun createAnswer() {
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
        }
        peerConnection?.createAnswer(object : SdpObserver {
            override fun onCreateSuccess(sessionDescription: SessionDescription) {
                peerConnection?.setLocalDescription(object : SdpObserver {
                    override fun onSetSuccess() {
                        signalingClient.sendAnswer(currentCallId!!, sessionDescription)
                        signalingClient.acceptCall(currentCallId!!)
                    }
                    override fun onSetFailure(error: String) {
                        scope.launch { listener.onError("Set local answer failed: $error") }
                    }
                    override fun onCreateSuccess(sessionDescription: SessionDescription?) {}
                    override fun onCreateFailure(error: String?) {}
                }, sessionDescription)
            }
            override fun onCreateFailure(error: String) {
                scope.launch { listener.onError("Create answer failed: $error") }
            }
            override fun onSetSuccess() {}
            override fun onSetFailure(error: String) {}
        }, constraints)
    }

    fun rejectCall() {
        currentCallId?.let { signalingClient.rejectCall(it) }
        cleanup()
        currentState = CallState.ENDED
    }

    fun endCall() {
        currentCallId?.let { signalingClient.endCall(it) }
        cleanup()
        currentState = CallState.ENDED
    }

    private fun createPeerConnection() {
        val iceServers = mutableListOf<PeerConnection.IceServer>()
        iceServers.add(PeerConnection.IceServer("stun:stun.l.google.com:19302"))
        iceServers.add(PeerConnection.IceServer("stun:stun1.l.google.com:19302"))
        iceServers.add(PeerConnection.IceServer("stun:stun2.l.google.com:19302"))

        val rtcConfig = PeerConnection.RTCConfiguration(iceServers)
        rtcConfig.tcpCandidatePolicy = PeerConnection.TcpCandidatePolicy.DISABLED
        rtcConfig.bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
        rtcConfig.rtcpMuxPolicy = PeerConnection.RtcpMuxPolicy.REQUIRE
        rtcConfig.continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        rtcConfig.keyType = PeerConnection.KeyType.ECDSA

        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("DtlsSrtpKeyAgreement", "true"))
        }

        peerConnection = factory.createPeerConnection(rtcConfig, constraints, object : PeerConnection.Observer {
            override fun onIceCandidate(candidate: IceCandidate) {
                currentCallId?.let { signalingClient.sendIceCandidate(it, candidate) }
            }
            override fun onAddStream(stream: MediaStream) {
                scope.launch {
                    audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
                    audioManager.isSpeakerphoneOn = true
                    listener.onCallConnected()
                    currentState = CallState.CONNECTED
                }
            }
            override fun onRemoveStream(stream: MediaStream) {}
            override fun onDataChannel(dataChannel: DataChannel) {}
            override fun onRenegotiationNeeded() {}
            override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState) {
                when (newState) {
                    PeerConnection.IceConnectionState.CONNECTED,
                    PeerConnection.IceConnectionState.COMPLETED -> {
                        if (currentState == CallState.CONNECTING || currentState == CallState.RINGING) {
                            scope.launch { listener.onCallConnected() }
                            currentState = CallState.CONNECTED
                        }
                    }
                    PeerConnection.IceConnectionState.DISCONNECTED,
                    PeerConnection.IceConnectionState.FAILED,
                    PeerConnection.IceConnectionState.CLOSED -> {
                        if (currentState != CallState.ENDED && currentState != CallState.ENDING) {
                            scope.launch { listener.onCallEnded() }
                            cleanup()
                            currentState = CallState.ENDED
                        }
                    }
                    else -> {}
                }
            }
            override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState) {}
            override fun onSignalingChange(newState: PeerConnection.SignalingState) {}
            override fun onAddTrack(rtpReceiver: RtpReceiver, mediaStreams: Array<MediaStream>) {
                scope.launch {
                    audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
                    audioManager.isSpeakerphoneOn = true
                    listener.onCallConnected()
                    currentState = CallState.CONNECTED
                }
            }
        })
    }

    override fun onConnected() { Log.d("CallManager", "Signaling connected") }
    override fun onDisconnected() { Log.d("CallManager", "Signaling disconnected") }
    override fun onOffer(offer: SessionDescription) {
        if (currentState != CallState.IDLE) return
        isIncomingCall = true
        currentState = CallState.RINGING
        scope.launch { listener.onIncomingCall(currentCallId!!, "") }
    }
    override fun onAnswer(answer: SessionDescription) {
        peerConnection?.setRemoteDescription(object : SdpObserver {
            override fun onSetSuccess() {}
            override fun onSetFailure(error: String) {
                scope.launch { listener.onError("Set remote answer failed: $error") }
            }
            override fun onCreateSuccess(sessionDescription: SessionDescription?) {}
            override fun onCreateFailure(error: String?) {}
        }, answer)
    }
    override fun onIceCandidate(candidate: IceCandidate) {
        peerConnection?.addIceCandidate(candidate)
    }
    override fun onCallInitiated(callId: String, from: String) {
        currentCallId = callId
        isIncomingCall = true
        currentState = CallState.RINGING
        scope.launch { listener.onIncomingCall(callId, from) }
    }
    override fun onCallAccepted(callId: String) {
        currentState = CallState.CONNECTED
        scope.launch { listener.onCallConnected() }
    }
    override fun onCallEnded(callId: String) {
        if (currentState != CallState.ENDED && currentState != CallState.ENDING) {
            cleanup()
            currentState = CallState.ENDED
            scope.launch { listener.onCallEnded() }
        }
    }
    override fun onCallRejected(callId: String) {
        cleanup()
        currentState = CallState.ENDED
        scope.launch { listener.onCallEnded() }
    }
    override fun onError(message: String) {
        scope.launch { listener.onError(message) }
    }

    fun setSpeakerphoneOn(on: Boolean) { audioManager.isSpeakerphoneOn = on }
    fun isSpeakerphoneOn(): Boolean = audioManager.isSpeakerphoneOn
    fun toggleMute(mute: Boolean) { localStream?.audioTracks?.firstOrNull()?.setEnabled(!mute) }
    fun isMuted(): Boolean = localStream?.audioTracks?.firstOrNull()?.isEnabled() == false

    private fun cleanup() {
        peerConnection?.close()
        peerConnection = null
        audioManager.mode = AudioManager.MODE_NORMAL
        audioManager.isSpeakerphoneOn = false
        currentCallId = null
        isIncomingCall = false
    }

    fun getState(): CallState = currentState
    fun destroy() {
        cleanup()
        signalingClient.disconnect()
        scope.cancel()
        executor.shutdown()
    }
}