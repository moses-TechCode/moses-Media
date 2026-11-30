package com.example.media.discovery

import com.example.core.model.AudioTrack
import com.example.core.model.VideoItem

interface MediaDiscoveryContract {
  suspend fun queryLocalAudio(): List<AudioTrack>

  suspend fun queryLocalVideos(): List<VideoItem>
}
